import 'dart:ffi';
import 'dart:io';

// why: `dart:io` does not report the number of hard links, so the system is
// asked. Where it cannot be asked the file is taken to have one name.
int linkCount(String path) {
  try {
    if (Platform.isWindows) return _windowsLinkCount(path);
    if (Platform.isMacOS || Platform.isIOS) return _darwinLinkCount(path);
    if (Platform.isLinux || Platform.isAndroid) return _linuxLinkCount(path);
    return 1;
  } on ArgumentError {
    return 1; // the symbol is missing on this system
  }
}

typedef _AllocNative = Pointer<Uint8> Function(IntPtr, Uint32, IntPtr);
typedef _Alloc = Pointer<Uint8> Function(int, int, int);

int _windowsLinkCount(String path) {
  final k = DynamicLibrary.open('kernel32.dll');
  final heap = k.lookupFunction<IntPtr Function(), int Function()>('GetProcessHeap')();
  final alloc = k.lookupFunction<_AllocNative, _Alloc>('HeapAlloc');
  final free = k.lookupFunction<Int32 Function(IntPtr, Uint32, Pointer<Uint8>), int Function(int, int, Pointer<Uint8>)>(
      'HeapFree');
  final create = k.lookupFunction<
      IntPtr Function(Pointer<Uint16>, Uint32, Uint32, Pointer<Void>, Uint32, Uint32, IntPtr),
      int Function(Pointer<Uint16>, int, int, Pointer<Void>, int, int, int)>('CreateFileW');
  final info = k.lookupFunction<Int32 Function(IntPtr, Pointer<Uint32>), int Function(int, Pointer<Uint32>)>(
      'GetFileInformationByHandle');
  final close = k.lookupFunction<Int32 Function(IntPtr), int Function(int)>('CloseHandle');

  final units = File(path).absolute.path.codeUnits;
  const zeroed = 0x08;
  final name = alloc(heap, zeroed, (units.length + 1) * 2).cast<Uint16>();
  final data = alloc(heap, zeroed, 64).cast<Uint32>();
  try {
    name.asTypedList(units.length).setAll(0, units);
    // Attributes only: share everything, open an existing file.
    final handle = create(name, 0, 7, nullptr, 3, 0x02000000, 0);
    if (handle == -1) return 2;
    final ok = info(handle, data);
    close(handle);
    // BY_HANDLE_FILE_INFORMATION.nNumberOfLinks is its eleventh DWORD.
    return ok == 0 ? 2 : data[10];
  } finally {
    free(heap, 0, name.cast());
    free(heap, 0, data.cast());
  }
}

/// A zeroed block holding the C string [path], followed by [extra] bytes.
T _withPath<T>(String path, int extra, T Function(Pointer<Uint8> name, Pointer<Uint8> out) body) {
  final libc = DynamicLibrary.process();
  final calloc =
      libc.lookupFunction<Pointer<Uint8> Function(IntPtr, IntPtr), Pointer<Uint8> Function(int, int)>('calloc');
  final free = libc.lookupFunction<Void Function(Pointer<Uint8>), void Function(Pointer<Uint8>)>('free');
  final bytes = systemEncoding.encode(path);
  final name = calloc(bytes.length + 1, 1);
  final out = calloc(extra, 1);
  try {
    name.asTypedList(bytes.length).setAll(0, bytes);
    return body(name, out);
  } finally {
    free(name);
    free(out);
  }
}

int _linuxLinkCount(String path) => _withPath(path, 256, (name, out) {
      // `statx` has one layout on every architecture: stx_nlink is at byte 16.
      final statx = DynamicLibrary.process().lookupFunction<
          Int32 Function(Int32, Pointer<Uint8>, Int32, Uint32, Pointer<Uint8>),
          int Function(int, Pointer<Uint8>, int, int, Pointer<Uint8>)>('statx');
      const cwd = -100, noFollow = 0x100, wantLinks = 0x4;
      if (statx(cwd, name, noFollow, wantLinks, out) != 0) return 2;
      return (out + 16).cast<Uint32>().value;
    });

int _darwinLinkCount(String path) => _withPath(path, 512, (name, out) {
      final libc = DynamicLibrary.process();
      // The 64-bit `struct stat`: st_nlink is the 16 bits at byte 6.
      final symbol = libc.providesSymbol(r'lstat$INODE64') ? r'lstat$INODE64' : 'lstat';
      final lstat = libc.lookupFunction<Int32 Function(Pointer<Uint8>, Pointer<Uint8>),
          int Function(Pointer<Uint8>, Pointer<Uint8>)>(symbol);
      if (lstat(name, out) != 0) return 2;
      return (out + 6).cast<Uint16>().value;
    });
