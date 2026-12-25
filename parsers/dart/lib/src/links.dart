import 'dart:io';

// why: `dart:ffi` does not compile for the web, even where nothing calls it.
import 'link_count_none.dart' if (dart.library.io) 'link_count_native.dart';

/// Whether `.synx.lock` may be read and written: it is absent, or an ordinary
/// file with one name.
///
/// safety: a cloned repository can ship the lock as a link to any file of the
/// user's. `:once` then appended lines whose key the document chooses to that
/// file, and read that file's lines back as config values.
bool lockUsable(String path) {
  switch (FileSystemEntity.typeSync(path, followLinks: false)) {
    case FileSystemEntityType.notFound:
      return true;
    case FileSystemEntityType.file:
      return linkCount(path) <= 1;
    default:
      return false;
  }
}
