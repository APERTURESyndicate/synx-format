#include "fs_links.hpp"

#if defined(_WIN32)
#  ifndef WIN32_LEAN_AND_MEAN
#    define WIN32_LEAN_AND_MEAN
#  endif
#  ifndef NOMINMAX
#    define NOMINMAX
#  endif
#  include <windows.h>
#  include <string>
#else
#  include <sys/stat.h>
#  include <cerrno>
#  include <system_error>
#endif

namespace synx {
namespace detail {

#if defined(_WIN32)

std::optional<std::filesystem::path> real_path(const std::filesystem::path& p) {
    // safety: a junction or symlink in any component led a path that looked to
    // be inside the base directory anywhere on the disk.
    HANDLE h = CreateFileW(p.c_str(), 0, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, nullptr, OPEN_EXISTING,
                           FILE_FLAG_BACKUP_SEMANTICS, nullptr);
    if (h == INVALID_HANDLE_VALUE) return std::nullopt;
    std::wstring buf(MAX_PATH, L'\0');
    DWORD n = GetFinalPathNameByHandleW(h, &buf[0], static_cast<DWORD>(buf.size()), FILE_NAME_NORMALIZED | VOLUME_NAME_DOS);
    if (n >= buf.size()) {
        buf.resize(n + 1);
        n = GetFinalPathNameByHandleW(h, &buf[0], static_cast<DWORD>(buf.size()), FILE_NAME_NORMALIZED | VOLUME_NAME_DOS);
    }
    CloseHandle(h);
    if (n == 0 || n >= buf.size()) return std::nullopt;
    buf.resize(n);
    if (buf.compare(0, 8, L"\\\\?\\UNC\\") == 0) buf.replace(0, 8, L"\\\\");
    else if (buf.compare(0, 4, L"\\\\?\\") == 0) buf.erase(0, 4);
    return std::filesystem::path(buf);
}

bool lock_is_own_file(const std::filesystem::path& p) {
    // why: the reparse point itself is opened, not what it names.
    HANDLE h = CreateFileW(p.c_str(), FILE_READ_ATTRIBUTES, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE,
                           nullptr, OPEN_EXISTING, FILE_FLAG_OPEN_REPARSE_POINT | FILE_FLAG_BACKUP_SEMANTICS, nullptr);
    if (h == INVALID_HANDLE_VALUE) {
        const DWORD e = GetLastError();
        return e == ERROR_FILE_NOT_FOUND || e == ERROR_PATH_NOT_FOUND;
    }
    BY_HANDLE_FILE_INFORMATION info;
    bool own = GetFileInformationByHandle(h, &info) != 0 && !(info.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY)
            && info.nNumberOfLinks == 1;
    if (own && (info.dwFileAttributes & FILE_ATTRIBUTE_REPARSE_POINT)) {
        // why: a cloud placeholder is a reparse point and no link; a symlink or
        // a junction is a name surrogate.
        FILE_ATTRIBUTE_TAG_INFO tag;
        own = GetFileInformationByHandleEx(h, FileAttributeTagInfo, &tag, sizeof(tag)) != 0
           && !(tag.ReparseTag & 0x20000000u);
    }
    CloseHandle(h);
    return own;
}

#else

std::optional<std::filesystem::path> real_path(const std::filesystem::path& p) {
    std::error_code ec;
    std::filesystem::path out = std::filesystem::canonical(p, ec);
    if (ec) return std::nullopt;
    return out;
}

bool lock_is_own_file(const std::filesystem::path& p) {
    struct stat st;
    if (lstat(p.c_str(), &st) != 0) return errno == ENOENT;
    return S_ISREG(st.st_mode) && st.st_nlink == 1;
}

#endif

} // namespace detail
} // namespace synx
