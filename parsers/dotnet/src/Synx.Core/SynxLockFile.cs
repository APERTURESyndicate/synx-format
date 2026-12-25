using System.Runtime.InteropServices;
using System.Text;
using Microsoft.Win32.SafeHandles;

namespace Synx;

/// <summary>
/// A <c>.synx.lock</c> as one resolve has seen it — synx-core <c>LockFile</c>. A line is only
/// ever appended, in one write, and the first line for a key is its value for everyone.
/// safety: a cloned repository can ship the lock as a link to any file of the user's.
/// <c>:once</c> then appended lines whose key the document chooses to that file, and read that
/// file's lines back as config values. A lock that is not an ordinary file with one name, or
/// of which that cannot be told, is neither read nor written: the values of the resolve are
/// then kept in memory only.
/// </summary>
internal sealed class SynxLockFile : IDisposable
{
    private const int MaxBytes = 16 * 1024 * 1024;
    private const int Attempts = 4;

    private readonly string _path;
    private readonly Dictionary<string, string> _values = new(StringComparer.Ordinal);
    private long _seen;
    private bool _openLine;
    private bool _foreign;
    private SafeFileHandle? _writer;

    private SynxLockFile(string path) => _path = path;

    /// <summary>Look at the lock once, right before it is opened, and take in what it holds.</summary>
    public static SynxLockFile Open(string path)
    {
        var held = new SynxLockFile(path);
        try
        {
            if (Look(path) is not { } present) held._foreign = true;
            else if (present)
            {
                using var file = File.OpenHandle(path, FileMode.Open, FileAccess.Read,
                    FileShare.ReadWrite | FileShare.Delete);
                // Judged after the opening too: the path may be a link by now.
                if (IsOwn(path, file)) held.ReadFrom(file);
                else held._foreign = true;
            }
        }
        catch (Exception e) when (IsFileFault(e))
        {
            // Held by someone for now; Record opens it again.
        }
        return held;
    }

    public string? Value(string key) => _values.GetValueOrDefault(key);

    /// <summary>Record <c>key value</c> and return the value the file gives the key.</summary>
    public string Record(string key, string value)
    {
        try
        {
            if (!_foreign && (_writer ??= OpenForAppend()) is { } file)
            {
                // What others appended since the last read comes first.
                ReadFrom(file);
                if (_values.TryGetValue(key, out var theirs)) return theirs;
                // One write: lines of two processes never interleave.
                Append(file, Encoding.UTF8.GetBytes((_openLine ? "\n" : "") + key + " " + value + "\n"));
                ReadFrom(file);
            }
        }
        catch (Exception e) when (IsFileFault(e))
        {
            // As Rust: a lock that cannot be written is not an error.
        }
        _values.TryAdd(key, value);
        return _values[key];
    }

    public void Dispose() => _writer?.Dispose();

    private static bool IsFileFault(Exception e) =>
        e is IOException or UnauthorizedAccessException or ArgumentException or NotSupportedException;

    private void ReadFrom(SafeFileHandle file)
    {
        var length = Math.Min(RandomAccess.GetLength(file), MaxBytes);
        if (length <= _seen) return;
        var bytes = new byte[length - _seen];
        var read = 0;
        while (read < bytes.Length)
        {
            var n = RandomAccess.Read(file, bytes.AsSpan(read), _seen + read);
            if (n == 0) break;
            read += n;
        }
        if (read == 0) return;
        _seen += read;
        _openLine = bytes[read - 1] != (byte)'\n';
        foreach (var raw in Encoding.UTF8.GetString(bytes, 0, read).Split('\n'))
        {
            var line = raw.EndsWith('\r') ? raw[..^1] : raw;
            var space = line.IndexOf(' ');
            if (space >= 0) _values.TryAdd(line[..space], line[(space + 1)..].TrimStart());
        }
    }

    /// <summary>
    /// The opening that writes, judged again. Null, with the lock given up, when the path is
    /// not the resolve's to write.
    /// </summary>
    private SafeFileHandle? OpenForAppend()
    {
        for (var attempt = 1; ; attempt++)
        {
            if (Look(_path) is not { } present) break;
            try
            {
                // CreateNew never follows a link, not even one made just now.
                if (!present)
                    File.OpenHandle(_path, FileMode.CreateNew, FileAccess.Write, FileShare.ReadWrite | FileShare.Delete)
                        .Dispose();
                var file = AppendHandle(_path);
                if (file.IsInvalid)
                {
                    file.Dispose();
                    throw new IOException("cannot open " + _path);
                }
                if (IsOwn(_path, file)) return file;
                file.Dispose();
                break;
            }
            catch (IOException) when (attempt < Attempts)
            {
                // The file appeared or went between the look and the opening.
            }
        }
        _foreign = true;
        return null;
    }

    // ── What a path and an open file are ──

    private readonly record struct Facts(bool Regular, ulong Links, ulong Device, ulong Node);

    /// <summary>Whether the lock is there: null when what is there may not be used.</summary>
    private static bool? Look(string path)
    {
        var info = new FileInfo(path);
        if (info.LinkTarget != null || Directory.Exists(path)) return null;
        if (!info.Exists) return false;
        if (OperatingSystem.IsWindows())
        {
            using var handle = File.OpenHandle(path, FileMode.Open, FileAccess.Read,
                FileShare.ReadWrite | FileShare.Delete);
            return OfHandle(handle) is { Regular: true, Links: <= 1 } ? true : null;
        }
        return OfName(path) is { Regular: true, Links: <= 1 } ? true : null;
    }

    private static bool IsOwn(string path, SafeFileHandle file)
    {
        if (new FileInfo(path).LinkTarget != null || OfHandle(file) is not { Regular: true, Links: <= 1 } opened)
            return false;
        // Windows has the type of the name to go by; elsewhere the name must still be this file.
        return OperatingSystem.IsWindows()
               || OfName(path) is { Regular: true } named && (named.Device, named.Node) == (opened.Device, opened.Node);
    }

    /// <summary><see cref="FileInfo"/> carries no link count, so the system is asked. Null where it cannot be told.</summary>
    private static Facts? OfHandle(SafeFileHandle file)
    {
        if (OperatingSystem.IsWindows())
            return GetFileInformationByHandle(file, out var info)
                ? new Facts((info.FileAttributes & 0x10) == 0, info.NumberOfLinks, info.VolumeSerialNumber,
                    (ulong)info.FileIndexHigh << 32 | info.FileIndexLow)
                : null;
        var buffer = new byte[512];
        var fd = (int)file.DangerousGetHandle();
        if (OperatingSystem.IsMacOS())
            return Export<FStat>("fstat$INODE64", "fstat") is { } fstat && fstat(fd, buffer) == 0 ? Mac(buffer) : null;
        const int atEmptyPath = 0x1000;
        return Export<StatX>("statx") is { } statx && statx(fd, [0], atEmptyPath, StatxMask, buffer) == 0
            ? Linux(buffer) : null;
    }

    /// <summary>The same of a name, a link not followed (Unix).</summary>
    private static Facts? OfName(string path)
    {
        var name = Encoding.UTF8.GetBytes(path + "\0");
        var buffer = new byte[512];
        if (OperatingSystem.IsMacOS())
            return Export<LStat>("lstat$INODE64", "lstat") is { } lstat && lstat(name, buffer) == 0 ? Mac(buffer) : null;
        const int atFdCwd = -100, atSymlinkNoFollow = 0x100;
        return Export<StatX>("statx") is { } statx && statx(atFdCwd, name, atSymlinkNoFollow, StatxMask, buffer) == 0
            ? Linux(buffer) : null;
    }

    private const uint StatxMask = 0x1 | 0x4 | 0x100;

    // `struct stat` with 64-bit inodes: st_dev at 0, st_mode at 4, st_nlink at 6, st_ino at 8.
    // x86-64 keeps the old layout under the plain name, so the other one is asked for first.
    private static Facts Mac(byte[] b) => new(IsRegular(BitConverter.ToUInt16(b, 4)), BitConverter.ToUInt16(b, 6),
        BitConverter.ToUInt32(b, 0), BitConverter.ToUInt64(b, 8));

    // `statx` has one layout on every Linux architecture: stx_nlink at 16, stx_mode at 28,
    // stx_ino at 32, stx_dev_major and _minor at 136 and 140.
    private static Facts Linux(byte[] b) => new(IsRegular(BitConverter.ToUInt16(b, 28)), BitConverter.ToUInt32(b, 16),
        (ulong)BitConverter.ToUInt32(b, 136) << 32 | BitConverter.ToUInt32(b, 140), BitConverter.ToUInt64(b, 32));

    private static bool IsRegular(ushort mode) => (mode & 0xF000) == 0x8000;

    private static T? Export<T>(params string[] names) where T : Delegate
    {
        var self = NativeLibrary.GetMainProgramHandle();
        foreach (var name in names)
            if (NativeLibrary.TryGetExport(self, name, out var address))
                return Marshal.GetDelegateForFunctionPointer<T>(address);
        return null;
    }

    // ── Appending ──

    /// <summary>A handle for reading that writes at the end of the file, whatever offset is asked.</summary>
    private static SafeFileHandle AppendHandle(string path)
    {
        if (OperatingSystem.IsWindows())
        {
            const uint genericRead = 0x80000000, appendData = 0x4, shareAll = 7, openExisting = 3, normal = 0x80;
            return CreateFileW(path, genericRead | appendData, shareAll, 0, openExisting, normal, 0);
        }
        const int readWrite = 2;
        var append = OperatingSystem.IsMacOS() ? 0x8 : 0x400;
        // No O_CREAT, so no third, variadic, argument.
        var fd = Export<OpenFile>("open") is { } open ? open(Encoding.UTF8.GetBytes(path + "\0"), readWrite | append) : -1;
        return new SafeFileHandle(fd, ownsHandle: true);
    }

    private static void Append(SafeFileHandle file, byte[] line)
    {
        if (OperatingSystem.IsWindows())
            RandomAccess.Write(file, line, 0);
        // `pwrite` puts the bytes at its offset on macOS even with O_APPEND.
        else if (Export<Write>("write") is not { } write || write((int)file.DangerousGetHandle(), line, line.Length) != line.Length)
            throw new IOException("cannot append to the lock file");
    }

    [UnmanagedFunctionPointer(CallingConvention.Cdecl)]
    private delegate int LStat(byte[] path, byte[] buffer);

    [UnmanagedFunctionPointer(CallingConvention.Cdecl)]
    private delegate int FStat(int fd, byte[] buffer);

    [UnmanagedFunctionPointer(CallingConvention.Cdecl)]
    private delegate int StatX(int dirFd, byte[] path, int flags, uint mask, byte[] buffer);

    [UnmanagedFunctionPointer(CallingConvention.Cdecl)]
    private delegate int OpenFile(byte[] path, int flags);

    [UnmanagedFunctionPointer(CallingConvention.Cdecl)]
    private delegate nint Write(int fd, byte[] buffer, nint count);

    // Pack = 4: a FILETIME is two DWORDs, not an aligned 64-bit number.
    [StructLayout(LayoutKind.Sequential, Pack = 4)]
    private struct Info
    {
        public uint FileAttributes;
        public long CreationTime, LastAccessTime, LastWriteTime;
        public uint VolumeSerialNumber, FileSizeHigh, FileSizeLow, NumberOfLinks, FileIndexHigh, FileIndexLow;
    }

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool GetFileInformationByHandle(SafeFileHandle handle, out Info info);

    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern SafeFileHandle CreateFileW(
        string name, uint access, uint share, nint security, uint disposition, uint flags, nint template);
}
