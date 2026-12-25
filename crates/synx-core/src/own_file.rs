//! Whether an open file is a plain file that its path alone names.

use std::fs::{File, Metadata, OpenOptions};
use std::io::{ErrorKind, Result};
use std::path::Path;

/// How often a file that appears or goes between the look and the opening is
/// looked at again.
const ATTEMPTS: usize = 4;

/// Open `path` with `options`; `None` when it is not a plain file, is a link,
/// or has another name elsewhere (a hard link). With `create` a missing file
/// is made.
///
/// safety: judged before the opening and again after it. Before, because an
/// opening has effects of its own: `create` on a link that leads nowhere made
/// the file it names, and a FIFO holds whoever opens it. After, because a path
/// that was a plain file a moment ago may be a link by the time it is opened.
pub(crate) fn open(path: &Path, options: &OpenOptions, create: bool) -> Result<Option<File>> {
    let mut attempt = 1;
    loop {
        let opened = match std::fs::symlink_metadata(path) {
            Ok(named) if !named.file_type().is_file() => return Ok(None),
            Ok(_) => options.open(path),
            // `create_new` never follows a link, not even one made just now.
            Err(e) if create && e.kind() == ErrorKind::NotFound => options.clone().create_new(true).open(path),
            Err(e) => return Err(e),
        };
        return match opened {
            Ok(file) => is_own(path, &file).map(|own| own.then_some(file)),
            Err(e)
                if create
                    && attempt < ATTEMPTS
                    && matches!(e.kind(), ErrorKind::AlreadyExists | ErrorKind::NotFound) =>
            {
                attempt += 1;
                continue;
            }
            Err(e) => Err(e),
        };
    }
}

/// Whether `file`, opened by `path`, is a plain file with that one name.
fn is_own(path: &Path, file: &File) -> Result<bool> {
    let opened = file.metadata()?;
    let named = std::fs::symlink_metadata(path)?;
    Ok(named.file_type().is_file() && is_same(&named, &opened) && names_of(file, &opened)? <= 1)
}

/// Whether what `path` names now is what was opened a moment ago.
#[cfg(unix)]
fn is_same(named: &Metadata, opened: &Metadata) -> bool {
    use std::os::unix::fs::MetadataExt;
    (named.dev(), named.ino()) == (opened.dev(), opened.ino())
}

/// Stable std tells two files apart by nothing better than their type here.
#[cfg(not(unix))]
fn is_same(_named: &Metadata, opened: &Metadata) -> bool {
    opened.file_type().is_file()
}

/// How many directory entries name the file.
#[cfg(unix)]
fn names_of(_file: &File, meta: &Metadata) -> Result<u64> {
    use std::os::unix::fs::MetadataExt;
    Ok(meta.nlink())
}

/// How many directory entries name the file.
///
/// std has the number (`MetadataExt::number_of_links`) but not on the stable
/// toolchain, so the one kernel32 call behind it is made here.
#[cfg(windows)]
#[allow(unsafe_code)]
fn names_of(file: &File, _meta: &Metadata) -> Result<u64> {
    use std::os::windows::io::{AsRawHandle, RawHandle};

    /// `BY_HANDLE_FILE_INFORMATION`: thirteen `DWORD`s, the `FILETIME`s being
    /// two each.
    #[repr(C)]
    #[derive(Default)]
    struct ByHandleFileInformation {
        file_attributes: u32,
        creation_time: [u32; 2],
        last_access_time: [u32; 2],
        last_write_time: [u32; 2],
        volume_serial_number: u32,
        file_size_high: u32,
        file_size_low: u32,
        number_of_links: u32,
        file_index_high: u32,
        file_index_low: u32,
    }

    #[link(name = "kernel32")]
    extern "system" {
        fn GetFileInformationByHandle(file: RawHandle, information: *mut ByHandleFileInformation) -> i32;
    }

    let mut information = ByHandleFileInformation::default();
    // SAFETY: `file` is borrowed for the whole call, so its handle is open.
    // `information` is a live, writable, properly aligned value with the
    // layout the call fills in, and any bytes are valid for its `u32` fields.
    let ok = unsafe { GetFileInformationByHandle(file.as_raw_handle(), &mut information) };
    if ok == 0 {
        return Err(std::io::Error::last_os_error());
    }
    Ok(u64::from(information.number_of_links))
}

/// No way to ask on this target.
#[cfg(not(any(unix, windows)))]
fn names_of(_file: &File, _meta: &Metadata) -> Result<u64> {
    Ok(1)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn dir(name: &str) -> std::path::PathBuf {
        let d = std::env::temp_dir().join(format!("{}_{}", name, std::process::id()));
        let _ = std::fs::remove_dir_all(&d);
        std::fs::create_dir_all(&d).unwrap();
        d
    }

    fn opens(path: &Path) -> bool {
        matches!(open(path, OpenOptions::new().read(true), false), Ok(Some(_)))
    }

    #[test]
    fn a_file_with_one_name_opens_and_one_with_two_does_not() {
        let d = dir("synx_own_file");
        let (first, second) = (d.join("first"), d.join("second"));
        std::fs::write(&first, "x").unwrap();
        assert!(opens(&first));
        std::fs::hard_link(&first, &second).unwrap();
        assert!(!opens(&first));
        assert!(!opens(&second));
        // The count is asked of the file, not remembered.
        std::fs::remove_file(&second).unwrap();
        assert!(opens(&first));

        assert!(!opens(&d));
        assert!(!opens(&d.join("missing")));
        std::fs::remove_dir_all(&d).unwrap();
    }

    #[test]
    fn a_link_does_not_open() {
        let d = dir("synx_own_file_link");
        let (target, link) = (d.join("target"), d.join("link"));
        std::fs::write(&target, "x").unwrap();
        #[cfg(windows)]
        let made = std::os::windows::fs::symlink_file(&target, &link);
        #[cfg(unix)]
        let made = std::os::unix::fs::symlink(&target, &link);
        if made.is_ok() {
            assert!(!opens(&link));
            assert!(matches!(open(&link, OpenOptions::new().read(true).append(true), true), Ok(None)));
            // One that leads nowhere does not make the file it names.
            std::fs::remove_file(&target).unwrap();
            assert!(matches!(open(&link, OpenOptions::new().read(true).append(true), true), Ok(None)));
            assert!(!target.exists());
        }
        std::fs::remove_dir_all(&d).unwrap();
    }

    #[test]
    fn a_missing_file_is_made_once_by_whoever_comes_first() {
        use std::io::Write;
        let d = dir("synx_own_file_new");
        let path = d.join("new");
        assert!(open(&path, OpenOptions::new().read(true).append(true), false).is_err());
        assert!(!path.exists());
        std::thread::scope(|threads| {
            for _ in 0..8 {
                threads.spawn(|| {
                    let mut file = open(&path, OpenOptions::new().read(true).append(true), true).unwrap().unwrap();
                    file.write_all(b"line\n").unwrap();
                });
            }
        });
        assert_eq!(std::fs::read_to_string(&path).unwrap(), "line\n".repeat(8));
        std::fs::remove_dir_all(&d).unwrap();
    }

    // Opening a FIFO waits for whoever has the other end.
    #[cfg(unix)]
    #[test]
    fn a_fifo_is_not_waited_for() {
        let d = dir("synx_own_file_fifo");
        let path = d.join("fifo");
        if std::process::Command::new("mkfifo").arg(&path).status().is_ok_and(|s| s.success()) {
            assert!(!opens(&path));
        }
        std::fs::remove_dir_all(&d).unwrap();
    }
}
