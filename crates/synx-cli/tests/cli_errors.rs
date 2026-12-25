//! What a user sees when the input is wrong.

use std::path::PathBuf;
use std::process::{Command, Output};

fn folder(name: &str) -> PathBuf {
    let dir = std::env::temp_dir().join(format!("synx-cli-errors-{name}-{}", std::process::id()));
    std::fs::create_dir_all(&dir).unwrap();
    dir
}

fn synx(dir: &PathBuf, args: &[&str]) -> Output {
    Command::new(env!("CARGO_BIN_EXE_synx")).current_dir(dir).args(args).output().unwrap()
}

fn stderr(out: &Output) -> String {
    String::from_utf8_lossy(&out.stderr).into_owned()
}

#[test]
fn errors_name_the_file_line_and_column() {
    let dir = folder("place");
    std::fs::write(dir.join("bytes.synx"), b"a 1\nb \xc3\xa9\xff\n").unwrap();
    std::fs::write(dir.join("tab.synx"), "a\n \tb 1\n").unwrap();
    std::fs::create_dir_all(dir.join("sub")).unwrap();

    let out = synx(&dir, &["validate", "bytes.synx"]);
    assert_eq!(out.status.code(), Some(1));
    assert!(stderr(&out).contains("bytes.synx: not UTF-8 at line 2, column 4"), "{}", stderr(&out));

    let out = synx(&dir, &["validate", "tab.synx"]);
    assert!(stderr(&out).contains("tab.synx: line 2, column 2: tab"), "{}", stderr(&out));

    let out = synx(&dir, &["query", "a", "sub"]);
    assert!(stderr(&out).contains("sub: it is a directory"), "{}", stderr(&out));
    std::fs::remove_dir_all(dir).ok();
}

#[test]
fn format_check_reports_and_writes_nothing() {
    let dir = folder("check");
    std::fs::write(dir.join("loose.synx"), "b 2\na 1\n").unwrap();

    let out = synx(&dir, &["format", "--check", "loose.synx"]);
    assert_eq!(out.status.code(), Some(1), "{}", stderr(&out));
    assert_eq!(std::fs::read_to_string(dir.join("loose.synx")).unwrap(), "b 2\na 1\n");

    assert_eq!(synx(&dir, &["format", "--write", "loose.synx"]).status.code(), Some(0));
    assert_eq!(synx(&dir, &["format", "--check", "loose.synx"]).status.code(), Some(0));

    let text = std::fs::read_to_string(dir.join("loose.synx")).unwrap();
    std::fs::write(dir.join("loose.synx"), text.replace('\n', "\r\n")).unwrap();
    assert_eq!(synx(&dir, &["format", "--check", "loose.synx"]).status.code(), Some(0));
    std::fs::remove_dir_all(dir).ok();
}
