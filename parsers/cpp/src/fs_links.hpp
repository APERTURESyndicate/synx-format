// What the file system says about links, where `std::filesystem` does not: the
// mingw library resolves no junction or symlink and counts no names.
#pragma once

#include <filesystem>
#include <optional>

namespace synx {
namespace detail {

/// The path of an existing file or directory with every link in every component
/// resolved (Rust `fs::canonicalize`), or nullopt.
std::optional<std::filesystem::path> real_path(const std::filesystem::path& p);

/// May `.synx.lock` be read and written: it is absent, or a plain file with one
/// name. False as well when that cannot be told.
bool lock_is_own_file(const std::filesystem::path& p);

} // namespace detail
} // namespace synx
