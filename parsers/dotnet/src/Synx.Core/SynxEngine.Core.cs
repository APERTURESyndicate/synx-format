using System.Globalization;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;

namespace Synx;

/// <summary><c>!active</c> resolver — behavioral parity target: <c>synx-core::engine::resolve</c>.</summary>
public static partial class SynxEngine
{
    private const int MaxCalcExprLen = 4096;
    private const int MaxCalcResolvedLen = 64 * 1024;
    private const long MaxFileSize = 10 * 1024 * 1024;
    private const int DefaultMaxIncludeDepth = 16;
    private const int MaxResolveDepth = 512;
    /// <summary>Upper bound for one scratch string built from hostile templates, in UTF-8 bytes.</summary>
    private const int MaxEngineScratchString = 4 * 1024 * 1024;
    private const int MaxConstraintPatternBytes = 256;

    private static readonly object SpamLock = new();
    private static readonly Dictionary<string, List<DateTime>> SpamBuckets = new(StringComparer.Ordinal);

    [ThreadStatic]
    private static ulong _rngState;

    private static ulong NextU64()
    {
        if (_rngState == 0)
            _rngState = (ulong)DateTime.UtcNow.Ticks ^ (ulong)Environment.TickCount64;
        var x = _rngState;
        x ^= x << 13;
        x ^= x >> 7;
        x ^= x << 17;
        if (x == 0) x = 0xcafe_dead_beef_1234UL;
        _rngState = x;
        return x;
    }

    private static int RandomInt(int bound) => bound <= 0 ? 0 : (int)(NextU64() % (ulong)bound);

    private static double RandomF64_01() => (NextU64() % 10_000) / 10_000.0;

    private static string GenerateUuid()
    {
        var hi = NextU64();
        var lo = NextU64();
        var timeHi = ((hi >> 16) & 0x0FFF) | 0x4000;
        var clkSeq = ((lo >> 48) & 0x3FFF) | 0x8000;
        return string.Format(CultureInfo.InvariantCulture, "{0:x8}-{1:x4}-{2:x4}-{3:x4}-{4:x12}",
            (uint)(hi >> 32), (ushort)(hi >> 16), (ushort)timeHi, (ushort)clkSeq, lo & 0x0000_FFFF_FFFF_FFFFUL);
    }

    /// <summary>Everything one resolution reads besides the object it is in.</summary>
    private sealed class Ctx
    {
        public required SynxValue Root { get; init; }
        public required SynxOptions Options { get; init; }
        public required Dictionary<string, Dictionary<string, SynxMeta>> Metadata { get; init; }
        public required Dictionary<string, SynxValue> Includes { get; init; }
        /// <summary>Root `:include` keys the pre-pass already resolved: key → (path, root).</summary>
        public required Dictionary<string, (string Path, SynxValue Root)> Preresolved { get; init; }
        public required List<string> RootSpecial { get; init; }
        public readonly Dictionary<Dictionary<string, SynxValue>, CalcKeys> CalcKeys = new(ReferenceEqualityComparer.Instance);
        /// <summary>One key buffer per depth: an object's keys are fixed during its pass.</summary>
        public readonly List<string[]> KeyBuffers = [];
        /// <summary>
        /// What the keys under <c>:secret</c> held before the pre-pass masked them, by object
        /// path and key (see <see cref="MaskSecretLiterals"/>).
        /// </summary>
        public required Dictionary<string, Dictionary<string, SynxValue>> SecretOriginals { get; init; }
    }

    /// <summary>Most included documents one top-level resolve may read and resolve.</summary>
    private const int MaxIncludeReads = 1024;

    /// <summary>Files whose resolution is in progress, outermost first.</summary>
    [ThreadStatic]
    private static List<string>? t_openIncludes;

    /// <summary>Included documents the current top-level resolve has read.</summary>
    [ThreadStatic]
    private static int t_includeReads;

    /// <summary>
    /// Most bytes one top-level resolve may read from disk through <c>:include</c>,
    /// <c>!include</c>, <c>!use</c> and <c>:watch</c>.
    /// safety: every file is capped at <see cref="MaxFileSize"/>, but a document may name
    /// the same file from a thousand keys; each read is parsed and kept.
    /// </summary>
    private const long MaxResolveReadBytes = 64 * 1024 * 1024;

    /// <summary>Bytes the current top-level resolve has read.</summary>
    [ThreadStatic]
    private static long t_readBytes;

    /// <summary>
    /// Opens <paramref name="full"/> for resolution, or throws: the file is already being
    /// resolved (a cycle), or the document has read its budget. A successful call is paired
    /// with <see cref="IncludeLeave"/>.
    /// safety: the depth cap alone let <c>a:include self.synx</c> / <c>b:include self.synx</c>
    /// resolve 2^16 times — minutes for a three-line file, and a third key made it hang. A
    /// cycle now stops at its first repeat, and the budget bounds an acyclic fan-out.
    /// </summary>
    private static void IncludeEnter(string full, string shown)
    {
        var open = t_openIncludes ??= [];
        var cmp = OperatingSystem.IsWindows() ? StringComparison.OrdinalIgnoreCase : StringComparison.Ordinal;
        foreach (var path in open)
        {
            if (string.Equals(path, full, cmp))
                throw new InvalidOperationException($"circular include: '{shown}'");
        }
        if (t_includeReads >= MaxIncludeReads)
            throw new InvalidOperationException($"include budget ({MaxIncludeReads} files) exceeded");
        t_includeReads++;
        open.Add(full);
    }

    private static void IncludeLeave()
    {
        if (t_openIncludes is { Count: > 0 } open) open.RemoveAt(open.Count - 1);
    }

    public static void Resolve(SynxParseResult result, SynxOptions options) => ResolveScoped(result, options, false);

    /// <param name="inSecret">The document is included under <c>:secret</c>: every value in it is one.</param>
    private static void ResolveScoped(SynxParseResult result, SynxOptions options, bool inSecret)
    {
        if (result.Mode != SynxMode.Active)
            return;
        var isTop = options.IncludeDepth == 0 && t_openIncludes is not { Count: > 0 };
        if (isTop)
        {
            t_includeReads = 0;
            t_readBytes = 0;
            t_expansion = 0;
            CloseLocks();
        }
        try { ResolveDocument(result, options, inSecret); }
        finally
        {
            if (isTop) CloseLocks();
        }
    }

    private static void ResolveDocument(SynxParseResult result, SynxOptions options, bool inSecret)
    {
        var metadata = result.Metadata;
        var useDirectives = result.Uses;

        // ── Load !use packages (before includes, so packages are available) ──
        var ownedWasm = options.WasmRuntime is null && useDirectives.Count > 0
            ? new SynxWasmRuntime()
            : null;
        var wasm = options.WasmRuntime ?? ownedWasm;
        var packagesMap = LoadPackages(useDirectives, options, wasm, inSecret);

        if (ownedWasm != null && ownedWasm.MarkerNames.Count > 0)
        {
            options = CloneOptions(options);
            options.WasmRuntime = ownedWasm;
        }

        var includesMap = LoadIncludes(result.Includes, options, inSecret);

        // ── `:include` / `:import` root keys double as aliases, so `{leaf:key}` works ──
        // The marker of the same key takes this result instead of resolving the file
        // again (each level of an include chain resolved it twice: 2^depth). It is kept
        // apart from the aliases, so `{x:include}` still sees only the real includes.
        var preresolved = new Dictionary<string, (string Path, SynxValue Root)>(StringComparer.Ordinal);
        if (result.Root is SynxValue.Obj rootForAliases && metadata.TryGetValue("", out var rootMetaForAliases)
            && options.IncludeDepth < (options.MaxIncludeDepth ?? DefaultMaxIncludeDepth))
        {
            foreach (var (key, value) in rootForAliases.Map)
            {
                if (!rootMetaForAliases.TryGetValue(key, out var meta)) continue;
                if (!meta.Markers.Contains("include") && !meta.Markers.Contains("import")) continue;
                if (value is not SynxValue.Str pathVal) continue;
                try
                {
                    var full = JailPath(options.BasePath ?? ".", pathVal.Value, pathVal.Value);
                    CheckFileSize(full);
                    var secret = inSecret || meta.IsSecret;
                    var included = ReadAndResolve(full, pathVal.Value, options, secret);
                    preresolved[key] = (pathVal.Value, included.Root);
                    // safety: the tree is also what `{leaf:key}` reads. Under `:secret` that
                    // scope gets the masked tree, or `x {password:db}` printed what
                    // `db:secret:include` hid.
                    includesMap.TryAdd(key, secret
                        ? MaskSecretValue(CloneValue(included.Root))
                        : included.Root);
                }
                catch
                {
                    // Same as Rust: an unreadable include is no alias.
                }
            }
        }

        // ── Merge packages into root before resolution ──
        if (result.Root is SynxValue.Obj rootObj)
        {
            foreach (var (alias, pkgValue) in packagesMap)
                rootObj.Map.TryAdd(alias, pkgValue);
        }

        // ── Type and constraint registries ──
        // spec: built from the document as it stands, before inheritance: each object's
        // own declarations, then its children in document order. A declaration whose
        // object was later overwritten no longer counts.
        var typeRegistry = new Dictionary<string, string>(StringComparer.Ordinal);
        var constraintRegistry = new Dictionary<string, SynxConstraints>(StringComparer.Ordinal);
        CollectRegistries(result.Root, metadata, "", typeRegistry, constraintRegistry, 0);

        ApplyInheritance(result.Root, metadata);
        if (result.Root is SynxValue.Obj privateRoot)
        {
            List<string>? rm = null;
            foreach (var k in privateRoot.Map.Keys)
                if (k.StartsWith('_')) (rm ??= []).Add(k);
            if (rm != null)
                foreach (var k in rm) privateRoot.Map.Remove(k);
        }

        // safety: every value under `:secret` is masked before any resolution, so no field
        // that names it — `{that_key}`, `:alias`, `:map` — can read the plain text, wherever
        // in the document it stands. The value comes back for the key's own turn (its
        // subtree and its marker chain), and what that produces is masked again.
        var secretOriginals = new Dictionary<string, Dictionary<string, SynxValue>>(StringComparer.Ordinal);
        SpreadItemSecrets(result.Root, metadata);
        MaskSecretLiterals(result.Root, metadata, "", secretOriginals);

        if (result.Root is SynxValue.Obj resolveRoot)
        {
            // Root keys a token lookup cannot find; resolution never adds or removes keys.
            var rootSpecial = new List<string>();
            foreach (var k in resolveRoot.Map.Keys)
                if (IsCalcSpecialKey(k)) rootSpecial.Add(k);
            var ctx = new Ctx
            {
                Root = result.Root,
                Options = options,
                Metadata = metadata,
                Includes = includesMap,
                Preresolved = preresolved,
                RootSpecial = rootSpecial,
                SecretOriginals = secretOriginals,
            };
            ResolveValue(ctx, resolveRoot.Map, metadata.Count > 0 ? "" : null, 0, inSecret);
        }

        // ── Validate field constraints, then types (global, by field name) ──
        ValidateFields(result.Root, constraintRegistry, typeRegistry, inSecret);
    }

    /// <summary>
    /// One pass in document order: each key's subtree, then the key's own markers, then
    /// the next key — so a marker sees every key before it fully resolved, at any depth.
    /// After all keys, the <c>{…}</c> interpolation pass. <paramref name="path"/> is null
    /// when the document has no metadata at all.
    /// </summary>
    /// <param name="inSecret">
    /// The object lies in a group under <c>:secret</c>: every value in it is one, masked when
    /// the group's own turn comes.
    /// </param>
    private static void ResolveValue(Ctx ctx, Dictionary<string, SynxValue> map, string? path, int depth, bool inSecret)
    {
        if (depth >= MaxResolveDepth)
        {
            var all = map.Keys.ToList();
            foreach (var k in all)
                map[k] = new SynxValue.Str("NESTING_ERR: maximum object nesting depth exceeded");
            return;
        }

        var count = map.Count;
        if (count == 0) return;
        while (ctx.KeyBuffers.Count <= depth) ctx.KeyBuffers.Add([]);
        var keys = ctx.KeyBuffers[depth];
        if (keys.Length < count)
        {
            keys = new string[Math.Max(count, keys.Length * 2)];
            ctx.KeyBuffers[depth] = keys;
        }
        map.Keys.CopyTo(keys, 0);

        Dictionary<string, SynxMeta>? mm = null;
        if (path != null) ctx.Metadata.TryGetValue(path, out mm);
        // What this object's `:secret` keys held before the pre-pass.
        Dictionary<string, SynxValue>? originals = null;
        if (path != null && ctx.SecretOriginals.Count > 0 && ctx.SecretOriginals.Remove(path, out var originalsHere))
            originals = originalsHere;

        var hasBrace = false;
        for (var i = 0; i < count; i++)
        {
            var key = keys[i];
            var childInSecret = inSecret;
            if (originals != null && originals.Remove(key, out var original))
            {
                childInSecret = true;
                map[key] = original;
                // Secrets nested in it stay masked until their own turn.
                if (original is SynxValue.Obj or SynxValue.Arr)
                    MaskSecretSubtree(original, ctx.Metadata, ChildPath(path, key)!, ctx.SecretOriginals);
            }
            var child = map[key];
            switch (child)
            {
                case SynxValue.Obj o:
                    ResolveValue(ctx, o.Map, ChildPath(path, key), depth + 1, childInSecret);
                    break;
                case SynxValue.Arr a:
                    var listPath = ChildPath(path, key);
                    for (var idx = 0; idx < a.Items.Count; idx++)
                    {
                        if (a.Items[idx] is SynxValue.Obj io)
                            ResolveValue(ctx, io.Map, listPath == null ? null : ItemPath(listPath, idx), depth + 1, childInSecret);
                    }
                    break;
            }
            if (mm != null && mm.TryGetValue(key, out var meta))
            {
                ApplyMarkers(ctx, map, key, meta, path!, depth, inSecret);
            }
            if (!hasBrace && map[key] is SynxValue.Str s && s.Value.Contains('{'))
                hasBrace = true;
        }

        // Auto-{} interpolation on all string values.
        if (!hasBrace) return;
        for (var i = 0; i < count; i++)
        {
            var key = keys[i];
            if (map[key] is SynxValue.Str s && s.Value.Contains('{'))
            {
                // safety: the text may grow by what is left of the budget and no
                // further — one 4 MiB value named from 600 keys was 2.4 GiB.
                var length = SynxNum.Utf8Len(s.Value);
                var res = ResolveInterpolation(s.Value, ctx.Root, map, ctx.Includes, length + Room);
                if (res == null)
                {
                    Spend();
                    map[key] = new SynxValue.Str(LimitErr);
                }
                else if (res != s.Value)
                {
                    Charge(Math.Max(0, SynxNum.Utf8Len(res) - length));
                    map[key] = new SynxValue.Str(res);
                }
            }
        }
    }

    private static string? ChildPath(string? path, string key)
    {
        if (path == null) return null;
        var seg = SynxParserCore.KeySegment(key);
        return path.Length == 0 ? seg : string.Concat(path, ".", seg);
    }

    private static string ItemPath(string listPath, int idx) =>
        string.Concat(listPath, ".#", idx.ToString(CultureInfo.InvariantCulture));

    // ── Files ──

    private static bool IsSubPath(string rootDir, string candidate)
    {
        var r = Path.GetFullPath(rootDir).TrimEnd(Path.DirectorySeparatorChar, Path.AltDirectorySeparatorChar);
        var c = Path.GetFullPath(candidate);
        var cmp = OperatingSystem.IsWindows() ? StringComparison.OrdinalIgnoreCase : StringComparison.Ordinal;
        if (string.Equals(r, c, cmp)) return true;
        return c.StartsWith(r + Path.DirectorySeparatorChar, cmp);
    }

    /// <summary>
    /// <paramref name="path"/> with every link in it followed (Rust <c>canonicalize</c>).
    /// safety: <c>Path.GetFullPath</c> works on the text and never asks the disk, so a
    /// symlink or junction inside the base that leads out of it passed the jail:
    /// <c>x:include link/secret.synx</c> read the file outside.
    /// </summary>
    private static string RealPath(string path) => SynxLinks.Resolve(Path.GetFullPath(path), static at =>
    {
        FileSystemInfo info = Directory.Exists(at) ? new DirectoryInfo(at) : new FileInfo(at);
        return info.LinkTarget;
    });

    /// <summary>Whether a component of <paramref name="filePath"/> is a DOS device name, with or without an extension.</summary>
    internal static bool HasDeviceName(string filePath)
    {
        foreach (var part in filePath.Split('/', '\\'))
        {
            // The name ends at an extension or a stream: `con.txt`, `nul:x`.
            var dot = part.IndexOfAny(['.', ':']);
            var stem = (dot < 0 ? part : part[..dot]).TrimEnd(' ').ToUpperInvariant();
            if (stem is "CON" or "PRN" or "AUX" or "NUL" or "CONIN$" or "CONOUT$") return true;
            if (stem.Length == 4 && (stem.StartsWith("COM", StringComparison.Ordinal) || stem.StartsWith("LPT", StringComparison.Ordinal))
                && (char.IsAsciiDigit(stem[3]) || stem[3] is '\u00b9' or '\u00b2' or '\u00b3'))
                return true;
        }
        return false;
    }

    /// <summary>Resolve <paramref name="filePath"/> inside <paramref name="baseDir"/> or throw (Rust <c>jail_path</c>).</summary>
    private static string JailPath(string baseDir, string filePath, string shown)
    {
        if (filePath.Length > 0 && filePath[0] is '/' or '\\')
            throw new InvalidOperationException($"SECURITY: rooted paths are not allowed: '{shown}'");
        if (Path.IsPathFullyQualified(filePath))
            throw new InvalidOperationException($"SECURITY: absolute paths are not allowed: '{shown}'");
        // safety: `NUL`, `con.txt` or `COM1` in any directory opens a device on Windows;
        // synx-core reaches the disk through a verbatim path, where these are missing files.
        if (OperatingSystem.IsWindows() && HasDeviceName(filePath))
            throw new InvalidOperationException($"file not found: {shown}");
        if (baseDir.Length == 0) baseDir = ".";
        // A base that cannot be resolved refuses instead of jailing nothing.
        if (!Directory.Exists(baseDir))
            throw new InvalidOperationException($"SECURITY: base directory not found: '{baseDir}'");
        var baseCanon = RealPath(baseDir);
        var joined = Path.Combine(baseCanon, filePath);
        if (File.Exists(joined) || Directory.Exists(joined))
        {
            var full = RealPath(joined);
            if (!IsSubPath(baseCanon, full))
                throw new InvalidOperationException($"SECURITY: path escapes base directory: '{shown}'");
            return full;
        }
        // The file may not exist yet — at least verify no `..` escapes. Judged by the path
        // as the document wrote it, segment by segment: a base directory named `a..b`
        // is no traversal.
        if (Array.IndexOf(filePath.Split('/', '\\'), "..") >= 0)
            throw new InvalidOperationException($"SECURITY: path traversal detected: '{shown}'");
        if (!IsSubPath(baseCanon, joined))
            throw new InvalidOperationException($"SECURITY: path escapes base directory: '{shown}'");
        return joined;
    }

    /// <summary>
    /// A file's path as an error may quote it.
    /// safety: under <c>:secret</c> the value is hidden whatever it is used for. Most often it
    /// is a path only by mistake — <c>password:secret:include hunter2</c>.
    /// </summary>
    private static string PathToShow(string path, bool secret) => secret ? "[SECRET]" : path;

    /// <summary>
    /// The text of a failed file read. Only the engine's own messages are passed on: the
    /// system's quote the absolute path, secret or not.
    /// </summary>
    private static string FileError(Exception e, string shown) =>
        e is InvalidOperationException ? e.Message : "cannot read file: " + shown;

    /// <summary>
    /// The error <c>:calc</c> leaves. What it quotes is a piece of the expression, which under
    /// <c>:secret</c> is the value.
    /// </summary>
    private static string CalcError(string? message, bool secret)
    {
        var text = message ?? "";
        var open = text.IndexOf('\'');
        var close = text.LastIndexOf('\'');
        return secret && open >= 0 && open < close
            ? "CALC_ERR: " + text[..(open + 1)] + "[SECRET]" + text[close..]
            : "CALC_ERR: " + text;
    }

    private static void CheckFileSize(string path)
    {
        var fi = new FileInfo(path);
        if (fi.Exists && fi.Length > MaxFileSize)
            throw new InvalidOperationException($"SECURITY: file too large ({fi.Length} bytes, max {MaxFileSize})");
    }

    private static readonly UTF8Encoding s_strictUtf8 = new(false, true);

    /// <summary>
    /// Read a file for <c>:include</c>, <c>!include</c>, <c>!use</c> or <c>:watch</c>, counting
    /// its size against <see cref="MaxResolveReadBytes"/>. <paramref name="shownPath"/> is the
    /// path as the document wrote it, for the error text.
    /// spec: the text never carries the operating system's wording or the absolute path, so
    /// the same document resolves to the same string on every machine (synx-core
    /// <c>read_budgeted</c> / <c>fmt_io_err</c>).
    /// </summary>
    private static string ReadText(string full, string shownPath)
    {
        long size = 0;
        try
        {
            var info = new FileInfo(full);
            if (info.Exists) size = info.Length;
        }
        catch (Exception e) when (e is IOException or ArgumentException or NotSupportedException or UnauthorizedAccessException)
        {
            size = 0;
        }
        if (t_readBytes + size > MaxResolveReadBytes)
            throw new InvalidOperationException($"read budget ({MaxResolveReadBytes} bytes) exceeded");
        // A directory reads as "permission denied" on Windows and "is a directory"
        // elsewhere; it is neither.
        if (Directory.Exists(full))
            throw new InvalidOperationException($"not a file: {shownPath}");
        byte[] bytes;
        try
        {
            bytes = File.ReadAllBytes(full);
        }
        catch (UnauthorizedAccessException)
        {
            throw new InvalidOperationException($"permission denied: {shownPath}");
        }
        catch (Exception e) when (e is FileNotFoundException or DirectoryNotFoundException or PathTooLongException
                                      or ArgumentException or NotSupportedException)
        {
            // A name the platform cannot hold at all is a file that is not there.
            throw new InvalidOperationException($"file not found: {shownPath}");
        }
        catch (IOException e)
        {
            // ERROR_INVALID_NAME (123), ERROR_FILENAME_EXCED_RANGE (206): the same.
            var code = e.HResult & 0xFFFF;
            throw new InvalidOperationException(OperatingSystem.IsWindows() && code is 123 or 206
                ? $"file not found: {shownPath}"
                : $"cannot read file: {shownPath}");
        }
        string text;
        try
        {
            text = s_strictUtf8.GetString(bytes);
        }
        catch (DecoderFallbackException)
        {
            throw new InvalidOperationException($"file is not valid UTF-8: {shownPath}");
        }
        t_readBytes += bytes.Length;
        // As File.ReadAllText did: a leading byte order mark is not part of the text.
        return text.Length > 0 && text[0] == (char)0xFEFF ? text[1..] : text;
    }

    /// <summary>Reads an included document and resolves it, refusing a cycle (<see cref="IncludeEnter"/>).</summary>
    private static SynxParseResult ReadAndResolve(string full, string shownPath, SynxOptions options, bool inSecret)
    {
        IncludeEnter(full, shownPath);
        try
        {
            var parsed = SynxParserCore.Parse(ReadText(full, shownPath));
            if (parsed.Mode == SynxMode.Active)
            {
                var child = CloneOptions(options);
                child.IncludeDepth = options.IncludeDepth + 1;
                child.BasePath = Path.GetDirectoryName(full) ?? ".";
                ResolveScoped(parsed, child, inSecret);
            }
            return parsed;
        }
        finally
        {
            IncludeLeave();
        }
    }

    private static Dictionary<string, SynxValue> LoadIncludes(List<SynxIncludeDirective> directives, SynxOptions options, bool inSecret)
    {
        var map = new Dictionary<string, SynxValue>(StringComparer.Ordinal);
        var baseDir = options.BasePath ?? ".";
        var maxDepth = options.MaxIncludeDepth ?? DefaultMaxIncludeDepth;
        if (options.IncludeDepth >= maxDepth) return map;

        foreach (var inc in directives)
        {
            try
            {
                var full = JailPath(baseDir, inc.Path, inc.Path);
                CheckFileSize(full);
                map[inc.Alias] = ReadAndResolve(full, inc.Path, options, inSecret).Root;
            }
            catch
            {
                /* same as Rust: skip failed includes */
            }
        }
        return map;
    }

    private static SynxOptions CloneOptions(SynxOptions o) => new()
    {
        Env = o.Env != null ? new Dictionary<string, string>(o.Env, StringComparer.Ordinal) : null,
        Region = o.Region,
        Lang = o.Lang,
        BasePath = o.BasePath,
        MaxIncludeDepth = o.MaxIncludeDepth,
        IncludeDepth = o.IncludeDepth,
        PackagesPath = o.PackagesPath,
        WasmRuntime = o.WasmRuntime,
    };

    /// <summary>
    /// Load <c>!use</c> packages. WASM marker packages are loaded into the runtime;
    /// SYNX config packages are returned as values to merge into root.
    /// </summary>
    private static Dictionary<string, SynxValue> LoadPackages(
        List<SynxUseDirective> directives,
        SynxOptions options,
        SynxWasmRuntime? wasm,
        bool inSecret)
    {
        var map = new Dictionary<string, SynxValue>(StringComparer.Ordinal);
        var pkgBase = options.PackagesPath ?? "./synx_packages";
        var baseDir = options.BasePath ?? ".";
        var pkgRoot = Path.Combine(baseDir, pkgBase);
        // safety: a package may `!use` another. The depth was counted but never checked,
        // and nothing noticed a package reaching itself: packages using one another
        // overflowed the stack — which ends a .NET process outright.
        if (directives.Count == 0 || options.IncludeDepth >= (options.MaxIncludeDepth ?? DefaultMaxIncludeDepth))
            return map;

        foreach (var ud in directives)
        {
            // safety: a package name or manifest entry must stay inside the packages
            // directory (`@x/../../etc` would read any file). A bad name skips the
            // package; a bad manifest path counts as absent (Rust `is_contained_relative`).
            if (!IsSafeRelative(ud.Package)) continue;
            var pkgDir = Path.Combine(pkgRoot, ud.Package);
            if (!Directory.Exists(pkgDir)) continue;
            if (PackageFile(Path.Combine(pkgDir, "synx-pkg.synx"), options) is not { } manifest) continue;

            if (wasm != null && IsMarkerPackage(manifest))
            {
                var wasmPath = PackageFile(ReadManifestWasm(manifest, pkgDir)
                    ?? Path.Combine(pkgDir, "src", "main.wasm"), options);
                var caps = ReadManifestCapabilities(manifest);

                if (wasmPath != null && File.Exists(wasmPath))
                {
                    try
                    {
                        wasm.LoadModule(File.ReadAllBytes(wasmPath), caps);
                    }
                    catch (Exception e)
                    {
                        map[ud.Alias] = new SynxValue.Str($"WASM_ERR: {e.Message}");
                    }
                }
                continue;
            }

            var entry = ReadManifestMain(manifest, pkgDir)
                ?? Path.Combine(pkgDir, "src", "main.synx");

            if (!File.Exists(entry) || PackageFile(entry, options) is not { } opened) continue;
            var isOpen = false;
            try
            {
                CheckFileSize(opened);
                IncludeEnter(RealPath(opened), ud.Package);
                isOpen = true;
                var parsed = SynxParserCore.Parse(ReadText(opened, ud.Package));
                if (parsed.Mode == SynxMode.Active)
                {
                    var child = CloneOptions(options);
                    child.IncludeDepth = options.IncludeDepth + 1;
                    child.BasePath = Path.GetDirectoryName(entry) ?? pkgDir;
                    ResolveScoped(parsed, child, inSecret);
                }
                map[ud.Alias] = parsed.Root;
            }
            catch
            {
                /* skip failed packages */
            }
            finally
            {
                if (isOpen) IncludeLeave();
            }
        }
        return map;
    }

    /// <summary>
    /// The path to open for a package file, or null when it exists and really lies outside the
    /// base directory.
    /// safety: a link or junction put in <c>synx_packages</c> would have any file of the user's
    /// read as a package. What is opened is the path that was checked, not the one with the
    /// links still in it. A host that names a packages path vouches for it.
    /// </summary>
    private static string? PackageFile(string file, SynxOptions options)
    {
        if (options.PackagesPath != null) return file;
        try
        {
            var baseDir = string.IsNullOrEmpty(options.BasePath) ? "." : options.BasePath;
            var real = RealPath(file);
            if (!File.Exists(real)) return real;
            return IsSubPath(RealPath(baseDir), real) ? real : null;
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException or ArgumentException
                                      or InvalidOperationException)
        {
            return null;
        }
    }

    /// <summary>
    /// A relative path that stays inside its base: no leading <c>/</c> or <c>\</c>, no <c>:</c>
    /// anywhere, no <c>..</c> segment. Judged by text only (Rust <c>is_contained_relative</c>).
    /// </summary>
    private static bool IsSafeRelative(string p) =>
        p.Length > 0 && p[0] is not ('/' or '\\') && !p.Contains(':') && !Path.IsPathRooted(p)
        && Array.IndexOf(p.Split('/', '\\'), "..") < 0;

    private static bool IsMarkerPackage(string manifest)
    {
        if (!File.Exists(manifest)) return false;
        foreach (var line in File.ReadLines(manifest))
        {
            var trimmed = line.Trim();
            if (trimmed == "type markers") return true;
            if (trimmed.StartsWith("main ", StringComparison.Ordinal) &&
                trimmed["main ".Length..].Trim().EndsWith(".wasm", StringComparison.Ordinal))
                return true;
        }
        return false;
    }

    private static string? ReadManifestMain(string manifest, string pkgDir)
    {
        if (!File.Exists(manifest)) return null;
        foreach (var line in File.ReadLines(manifest))
        {
            var trimmed = line.Trim();
            if (trimmed.StartsWith("main ", StringComparison.Ordinal))
            {
                var entry = trimmed["main ".Length..].Trim();
                if (IsSafeRelative(entry)) return Path.Combine(pkgDir, entry);
            }
            if (trimmed.StartsWith("entry ", StringComparison.Ordinal))
            {
                var entry = trimmed["entry ".Length..].Trim();
                if (IsSafeRelative(entry)) return Path.Combine(pkgDir, entry);
            }
        }
        return null;
    }

    private static string? ReadManifestWasm(string manifest, string pkgDir)
    {
        if (!File.Exists(manifest)) return null;
        foreach (var line in File.ReadLines(manifest))
        {
            var trimmed = line.Trim();
            if (trimmed.StartsWith("wasm ", StringComparison.Ordinal))
            {
                var path = trimmed["wasm ".Length..].Trim();
                if (IsSafeRelative(path)) return Path.Combine(pkgDir, path);
            }
            if (trimmed.StartsWith("main ", StringComparison.Ordinal))
            {
                var path = trimmed["main ".Length..].Trim();
                if (path.EndsWith(".wasm", StringComparison.Ordinal) && IsSafeRelative(path))
                    return Path.Combine(pkgDir, path);
            }
        }
        return null;
    }

    private static SynxWasmCapabilities ReadManifestCapabilities(string manifest)
    {
        if (!File.Exists(manifest)) return new SynxWasmCapabilities();
        foreach (var line in File.ReadLines(manifest))
        {
            var trimmed = line.Trim();
            if (trimmed.StartsWith("permissions ", StringComparison.Ordinal))
                return SynxWasmCapabilities.FromManifestLine(trimmed["permissions ".Length..]);
        }
        return new SynxWasmCapabilities();
    }

    // ── :inherit ──

    private static void ApplyInheritance(SynxValue root, Dictionary<string, Dictionary<string, SynxMeta>> metadata)
    {
        if (!metadata.TryGetValue("", out var rootMeta) || root is not SynxValue.Obj rootObj)
            return;

        // Two surface syntaxes: `child:inherit:a:b` (parents in the chain) and
        // `child:inherit a` (the parser moves the value into the args).
        var inherits = new List<(string Child, List<string> Parents)>();
        foreach (var (key, meta) in rootMeta)
        {
            var idx = meta.Markers.IndexOf("inherit");
            if (idx < 0) continue;
            var parents = meta.Markers.Skip(idx + 1).ToList();
            if (parents.Count == 0 && meta.Args.Count > 0)
                parents = [.. meta.Args];
            if (parents.Count > 0)
                inherits.Add((key, parents));
        }

        if (inherits.Count == 0) return;
        // Root groups marked `:secret`: what is inherited from them stays secret.
        var secretGroups = new HashSet<string>(StringComparer.Ordinal);
        foreach (var (key, meta) in rootMeta)
            if (meta.IsSecret) secretGroups.Add(key);
        // perf: the declarations nested under each `object.field`, found once; every
        // inherited field used to walk the whole metadata table for them.
        var nestedIndex = new Dictionary<string, List<string>>(StringComparer.Ordinal);
        void Index(string path)
        {
            if (TwoSegmentHead(path) is not { } head) return;
            if (!nestedIndex.TryGetValue(head, out var paths))
                nestedIndex[head] = paths = [];
            paths.Add(path);
        }
        foreach (var path in metadata.Keys) Index(path);

        var map = rootObj.Map;
        foreach (var (childKey, parents) in inherits)
        {
            // spec: only an object inherits; a list or a scalar child is left as written.
            if (!map.TryGetValue(childKey, out var childVal) || childVal is not SynxValue.Obj childObj)
                continue;

            // Parents merge left to right, the child overrides all. `source` remembers the
            // object each field came from (null = the child itself).
            var merged = new Dictionary<string, SynxValue>(StringComparer.Ordinal);
            var source = new Dictionary<string, string?>(StringComparer.Ordinal);
            var withinBudget = true;
            foreach (var parentName in parents)
            {
                if (!map.TryGetValue(parentName, out var pv) || pv is not SynxValue.Obj po) continue;
                foreach (var (k, v) in po.Map)
                {
                    // Every inherited field is a copy, charged to the budget.
                    if (TryValueCost(v, Room, out var cost, out _))
                        withinBudget = Charge(cost + SynxNum.Utf8Len(k));
                    else
                    {
                        Spend();
                        withinBudget = false;
                    }
                    if (!withinBudget) break;
                    merged[k] = CloneValue(v);
                    source[k] = parentName;
                }
                if (!withinBudget) break;
            }
            if (!withinBudget)
            {
                map[childKey] = new SynxValue.Str(LimitErr);
                continue;
            }
            foreach (var (k, v) in childObj.Map)
            {
                merged[k] = CloneValue(v);
                source[k] = null;
            }

            // spec: a field keeps the declarations of the object its value came from; the
            // inherited subtree is a copy, and its nested declarations move with it.
            var top = new Dictionary<string, SynxMeta>(StringComparer.Ordinal);
            var nested = new List<(string Path, Dictionary<string, SynxMeta> Meta)>();
            var childSeg = SynxParserCore.KeySegment(childKey);
            foreach (var (k, src) in source)
            {
                var from = src ?? childKey;
                // safety: declarations are copied as well, and nothing copies outside the budget.
                if (metadata.TryGetValue(SynxParserCore.KeySegment(from), out var fromMeta) && fromMeta.TryGetValue(k, out var m))
                {
                    // safety: with its `:split` the text becomes many values in every child.
                    if (src != null && !Charge(MetaCost(k, m) + SplitCost(merged.GetValueOrDefault(k), m)))
                    {
                        withinBudget = false;
                        break;
                    }
                    top[k] = CloneMeta(m);
                }
                if (src == null) continue;
                // safety: a copy of a field of a `:secret` group is that field. The copies
                // were taken before the group was masked and carried no mark of their own,
                // so the child printed all the parent hid.
                if (secretGroups.Contains(src))
                {
                    top.TryGetValue(k, out var declared);
                    if (declared is not { IsSecret: true })
                    {
                        if (!Charge(2 * ValueCost + SynxNum.Utf8Len(k)))
                        {
                            withinBudget = false;
                            break;
                        }
                        declared ??= new SynxMeta();
                        declared.Markers.Insert(0, "secret");
                        top[k] = declared;
                    }
                }
                var prefix = SynxParserCore.KeySegment(src) + "." + SynxParserCore.KeySegment(k);
                if (!nestedIndex.TryGetValue(prefix, out var paths)) continue;
                foreach (var path in paths)
                {
                    if (!metadata.TryGetValue(path, out var mm)) continue;
                    long split = 0;
                    if (ValueBelow(merged.GetValueOrDefault(k), path[prefix.Length..].TrimStart('.')) is SynxValue.Obj group)
                        foreach (var (key, meta) in mm)
                            split += SplitCost(group.Map.GetValueOrDefault(key), meta);
                    if (!Charge(MetaMapCost(mm) + SynxNum.Utf8Len(path) + split))
                    {
                        withinBudget = false;
                        break;
                    }
                    nested.Add((childSeg + "." + SynxParserCore.KeySegment(k) + path[prefix.Length..], CloneMetaMap(mm)));
                }
                if (!withinBudget) break;
            }
            if (!withinBudget)
            {
                map[childKey] = new SynxValue.Str(LimitErr);
                continue;
            }
            map[childKey] = new SynxValue.Obj(merged);
            if (top.Count == 0)
                metadata.Remove(childSeg);
            else
                metadata[childSeg] = top;
            foreach (var (path, mm) in nested)
            {
                // A later child may inherit from this one: its copies are indexed too.
                if (!metadata.ContainsKey(path)) Index(path);
                metadata[path] = mm;
            }
        }
    }

    /// <summary>The <c>object.field</c> a nested metadata path starts with; null for a shorter path.</summary>
    private static string? TwoSegmentHead(string path)
    {
        var dots = 0;
        for (var i = 0; i < path.Length; i++)
        {
            if (path[i] == '\\') i++;
            else if (path[i] == '.' && ++dots == 2) return path[..i];
        }
        return dots == 1 ? path : null;
    }

    private static SynxMeta CloneMeta(SynxMeta m) => new()
    {
        Markers = [.. m.Markers],
        Args = [.. m.Args],
        TypeHint = m.TypeHint,
        Constraints = m.Constraints is { } c ? CloneConstraint(c) : null,
    };

    private static Dictionary<string, SynxMeta> CloneMetaMap(Dictionary<string, SynxMeta> mm)
    {
        var copy = new Dictionary<string, SynxMeta>(mm.Count, StringComparer.Ordinal);
        foreach (var (k, m) in mm) copy[k] = CloneMeta(m);
        return copy;
    }

    internal static SynxValue CloneValue(SynxValue v)
    {
        switch (v)
        {
            case SynxValue.Obj o:
                var map = new Dictionary<string, SynxValue>(o.Map.Count, StringComparer.Ordinal);
                foreach (var (k, x) in o.Map) map[k] = CloneValue(x);
                return new SynxValue.Obj(map);
            case SynxValue.Arr a:
                var items = new List<SynxValue>(a.Items.Count);
                foreach (var x in a.Items) items.Add(CloneValue(x));
                return new SynxValue.Arr(items);
            default:
                return v;
        }
    }

    // ── Registries and validation ──

    /// <summary>Fill the type and constraint registries from one object: its own declarations first, then each child in document order.</summary>
    private static void CollectRegistries(
        SynxValue value,
        Dictionary<string, Dictionary<string, SynxMeta>> metadata,
        string path,
        Dictionary<string, string> types,
        Dictionary<string, SynxConstraints> constraints,
        int depth)
    {
        if (depth > MaxResolveDepth || value is not SynxValue.Obj o || metadata.Count == 0) return;
        if (metadata.TryGetValue(path, out var mm))
        {
            foreach (var (key, meta) in mm)
            {
                if (meta.TypeHint is { } hint)
                    types.TryAdd(key, hint);
                if (meta.Constraints is { } c)
                {
                    if (constraints.TryGetValue(key, out var existing))
                        MergeConstraints(existing, c);
                    else
                        constraints[key] = CloneConstraint(c);
                }
            }
        }
        foreach (var (key, child) in o.Map)
        {
            switch (child)
            {
                case SynxValue.Obj:
                    CollectRegistries(child, metadata, ChildPath(path, key)!, types, constraints, depth + 1);
                    break;
                case SynxValue.Arr a:
                    var listPath = ChildPath(path, key)!;
                    for (var idx = 0; idx < a.Items.Count; idx++)
                    {
                        if (a.Items[idx] is SynxValue.Obj)
                            CollectRegistries(a.Items[idx], metadata, ItemPath(listPath, idx), types, constraints, depth + 1);
                    }
                    break;
            }
        }
    }

    private static SynxConstraints CloneConstraint(SynxConstraints c) => new()
    {
        Min = c.Min,
        Max = c.Max,
        TypeName = c.TypeName,
        Required = c.Required,
        Readonly = c.Readonly,
        Pattern = c.Pattern,
        EnumValues = c.EnumValues?.ToList(),
    };

    /// <summary>Rust <c>f64::max</c> / <c>f64::min</c>: a NaN operand yields the other.</summary>
    private static double RustMax(double a, double b) => double.IsNaN(a) ? b : double.IsNaN(b) ? a : Math.Max(a, b);
    private static double RustMin(double a, double b) => double.IsNaN(a) ? b : double.IsNaN(b) ? a : Math.Min(a, b);

    /// <summary>The same field declared twice: the stricter bounds win, the first type/pattern/enum stays.</summary>
    private static void MergeConstraints(SynxConstraints baseC, SynxConstraints incoming)
    {
        if (incoming.Required) baseC.Required = true;
        if (incoming.Readonly) baseC.Readonly = true;
        if (incoming.Min is { } imn)
            baseC.Min = baseC.Min is { } bmn ? RustMax(bmn, imn) : imn;
        if (incoming.Max is { } imx)
            baseC.Max = baseC.Max is { } bmx ? RustMin(bmx, imx) : imx;
        baseC.TypeName ??= incoming.TypeName;
        baseC.Pattern ??= incoming.Pattern;
        baseC.EnumValues ??= incoming.EnumValues?.ToList();
    }

    /// <summary>
    /// Constraints then type for every field of the tree, in one walk. A value the per-key
    /// pass already turned into an error is not measured against constraints again.
    /// </summary>
    private static void ValidateFields(SynxValue value, Dictionary<string, SynxConstraints> constraints, Dictionary<string, string> types, bool inSecret)
    {
        if (constraints.Count == 0 && types.Count == 0) return;
        if (value is not SynxValue.Obj o) return;
        var keys = o.Map.Keys.ToArray();
        foreach (var key in keys)
        {
            var val = o.Map[key];
            if (constraints.TryGetValue(key, out var c)
                && !(val is SynxValue.Str es
                     && (es.Value.StartsWith("CONSTRAINT_ERR:", StringComparison.Ordinal)
                         || es.Value.StartsWith("TYPE_ERR:", StringComparison.Ordinal)))
                && ConstraintViolation(key, val, c, inSecret) is { } err)
            {
                val = new SynxValue.Str(err);
                o.Map[key] = val;
            }
            if (types.TryGetValue(key, out var expected) && !ValueMatchesType(val, expected))
            {
                val = new SynxValue.Str($"TYPE_ERR: '{key}' expected {expected} but got {ValueTypeName(val)}");
                o.Map[key] = val;
            }
            switch (val)
            {
                case SynxValue.Obj:
                    ValidateFields(val, constraints, types, inSecret);
                    break;
                case SynxValue.Arr arr:
                    foreach (var item in arr.Items)
                        if (item is SynxValue.Obj) ValidateFields(item, constraints, types, inSecret);
                    break;
            }
        }
    }

    private static bool ValueMatchesType(SynxValue v, string expected) => expected switch
    {
        "int" => v is SynxValue.Int,
        "float" => v is SynxValue.Float or SynxValue.Int,
        "bool" => v is SynxValue.Bool,
        "string" => v is SynxValue.Str or SynxValue.Secret,
        "array" => v is SynxValue.Arr,
        "object" => v is SynxValue.Obj,
        _ => true,
    };

    private static string ValueTypeName(SynxValue v) => v switch
    {
        SynxValue.Int => "int",
        SynxValue.Float => "float",
        SynxValue.Bool => "bool",
        SynxValue.Str => "string",
        SynxValue.Secret => "secret",
        SynxValue.Arr => "array",
        SynxValue.Obj => "object",
        _ => "null",
    };

    private static void ValidateConstraints(Dictionary<string, SynxValue> map, string key, SynxConstraints c, bool inSecret)
    {
        if (map.TryGetValue(key, out var v))
        {
            if (ConstraintViolation(key, v, c, inSecret) is { } err)
                map[key] = new SynxValue.Str(err);
        }
        else if (c.Required)
        {
            map[key] = new SynxValue.Str($"CONSTRAINT_ERR: '{key}' is required");
        }
    }

    /// <summary>The error a value earns against its constraints, or null when it passes.</summary>
    private static string? ConstraintViolation(string key, SynxValue val, SynxConstraints c, bool inSecret)
    {
        // A key written without a value parses as an empty group; for `[required]` that is
        // the missing value, not a present object.
        var isMissing = val is SynxValue.Null
            || (val is SynxValue.Str s0 && s0.Value.Length == 0)
            || (val is SynxValue.Obj o0 && o0.Map.Count == 0);
        if (c.Required && isMissing)
            return $"CONSTRAINT_ERR: '{key}' is required";

        // spec: an absent value (null) is checked against `enum` only, read as an empty
        // string; type, range and pattern apply to values that exist.
        if (val is SynxValue.Null)
        {
            if (c.EnumValues is { } nev && !nev.Contains(""))
                return $"CONSTRAINT_ERR: '{key}' must be one of [{string.Join("|", nev)}]";
            return null;
        }

        if (c.TypeName is { } tn)
        {
            var ok = tn switch
            {
                "int" => val is SynxValue.Int,
                "float" => val is SynxValue.Float or SynxValue.Int,
                "bool" => val is SynxValue.Bool,
                // A `:secret` is a masked string: `[type:string]:secret:env` must accept it.
                "string" => val is SynxValue.Str or SynxValue.Secret,
                _ => true,
            };
            if (!ok)
                return $"CONSTRAINT_ERR: '{key}' expected type '{tn}'";
        }

        if (c.EnumValues is { } ev)
        {
            var valStr = val switch
            {
                SynxValue.Str s => s.Value,
                SynxValue.Int n => n.Value.ToString(CultureInfo.InvariantCulture),
                SynxValue.Float f => SynxNum.Display(f.Value),
                SynxValue.Bool b => b.Value ? "true" : "false",
                _ => "",
            };
            if (!ev.Contains(valStr))
                return $"CONSTRAINT_ERR: '{key}' must be one of [{string.Join("|", ev)}]";
        }

        // min / max: numbers by value, strings by their count of Unicode scalar values.
        double? num = val switch
        {
            SynxValue.Int n => n.Value,
            SynxValue.Float f => f.Value,
            SynxValue.Str s when c.Min.HasValue || c.Max.HasValue => ScalarCount(s.Value),
            _ => null,
        };
        if (num is { } nn)
        {
            // A number in a `:secret` group is not masked yet, and is not quoted; of a text
            // only the length is ever told.
            var shown = inSecret && val is SynxValue.Int or SynxValue.Float ? "[SECRET]" : SynxNum.Display(nn);
            if (c.Min is { } mn && nn < mn)
                return $"CONSTRAINT_ERR: '{key}' value {shown} is below min {SynxNum.Display(mn)}";
            if (c.Max is { } mx && nn > mx)
                return $"CONSTRAINT_ERR: '{key}' value {shown} exceeds max {SynxNum.Display(mx)}";
        }

        // Longer, invalid and backtracking-prone patterns are skipped silently.
        if (c.Pattern is { } pat && val is SynxValue.Str ps
            && SynxNum.Utf8Len(pat) <= MaxConstraintPatternBytes
            && PatternRejects(pat, ps.Value))
            return $"CONSTRAINT_ERR: '{key}' does not match pattern /{pat}/";

        return null;
    }

    private static int ScalarCount(string s)
    {
        var n = s.Length;
        foreach (var c in s)
            if (char.IsLowSurrogate(c)) n--;
        return n;
    }

    /// <summary>
    /// Whether <paramref name="value"/> fails <c>[pattern:…]</c> (unanchored, like Rust <c>is_match</c>).
    /// Invalid and refused (ReDoS-shaped) patterns never reject, and neither does a pattern the
    /// <c>regex</c> crate would not compile.
    /// spec: the dialect and the size limit are that crate's (<see cref="SynxPattern"/>).
    /// </summary>
    internal static bool PatternRejects(string pattern, string value) =>
        !HasNestedQuantifier(pattern) && SynxPattern.Cached(pattern) is { } re && !re.IsMatch(value);

    /// <summary>
    /// Does the pattern repeat something that already repeats — the <c>(a+)+</c> shape behind
    /// exponential backtracking? Port of Rust <c>has_nested_quantifier</c>.
    /// </summary>
    internal static bool HasNestedQuantifier(string pattern)
    {
        var chars = new List<int>();
        foreach (var r in pattern.EnumerateRunes()) chars.Add(r.Value);
        var opens = new Stack<int>();
        var i = 0;
        while (i < chars.Count)
        {
            switch (chars[i])
            {
                case '\\':
                    i++;
                    break;
                case '[':
                    // A character class is skipped wholesale; quantifiers in it are literal.
                    while (i < chars.Count && chars[i] != ']')
                    {
                        if (chars[i] == '\\') i++;
                        i++;
                    }
                    break;
                case '(':
                    opens.Push(i);
                    break;
                case ')':
                    if (opens.Count > 0)
                    {
                        var start = opens.Pop();
                        var next = i + 1 < chars.Count ? chars[i + 1] : 0;
                        if (next is '*' or '+' or '{')
                        {
                            var body = new List<int>();
                            var j = start + 1;
                            while (j < i)
                            {
                                if (chars[j] == '\\') { j += 2; continue; }
                                body.Add(chars[j]);
                                j++;
                            }
                            for (var k = 0; k < body.Count; k++)
                            {
                                var b = body[k];
                                if (b is '*' or '+' || (b == '{' && k + 1 < body.Count && body[k + 1] is >= '0' and <= '9'))
                                    return true;
                            }
                        }
                    }
                    break;
            }
            i++;
        }
        return false;
    }

    // ── :secret pre-pass ──

    /// <summary>The prefixes of the strings the engine leaves in place of a value it could not produce.</summary>
    private static readonly string[] s_runtimeErrorPrefixes =
    [
        "INCLUDE_ERR:", "WATCH_ERR:", "CALC_ERR:", "SPAM_ERR:", "CONSTRAINT_ERR:",
        "ALIAS_ERR:", "NESTING_ERR:", "LIMIT_ERR:", "TYPE_ERR:", "WASM_ERR:",
    ];

    /// <summary>Whether <paramref name="s"/> is an error the engine left in place of a value.</summary>
    private static bool IsEngineError(string s)
    {
        if (s.Length == 0 || !char.IsAsciiLetterUpper(s[0])) return false;
        foreach (var prefix in s_runtimeErrorPrefixes)
            if (s.StartsWith(prefix, StringComparison.Ordinal)) return true;
        return false;
    }

    /// <summary>
    /// Make a resolved value a secret. A scalar becomes the secret of its text; a list or a
    /// group keeps its shape and every scalar in it is masked (in place). An absent value
    /// (null) stays null — wrapping it made the secret the text "null", which
    /// <c>[required]</c> read as a present value — an existing secret is kept, and an engine
    /// error stays readable: <c>:secret:watch missing.txt</c> is a failure to report, not a
    /// value to hide.
    /// </summary>
    private static SynxValue MaskSecretValue(SynxValue v)
    {
        switch (v)
        {
            case SynxValue.Secret or SynxValue.Null:
                return v;
            case SynxValue.Arr a:
                for (var i = 0; i < a.Items.Count; i++) a.Items[i] = MaskSecretValue(a.Items[i]);
                return v;
            case SynxValue.Obj o:
                foreach (var k in o.Map.Keys.ToArray()) o.Map[k] = MaskSecretValue(o.Map[k]);
                return v;
            case SynxValue.Str s when IsEngineError(s.Value):
                return v;
            default:
                return new SynxValue.Secret(ValueToString(v));
        }
    }

    /// <summary>
    /// Hide what an item <c>- db:secret</c> holds.
    /// safety: every line under the dash belongs to the item, so in <c>- db:secret</c> /
    /// <c>pass hunter2</c> the marker had nothing to hide — <c>db</c> is an empty group — and
    /// <c>pass</c>, written as if it were in it, was printed. Each key of such an item is given
    /// the marker itself, first in its chain.
    /// </summary>
    private static void SpreadItemSecrets(SynxValue root, Dictionary<string, Dictionary<string, SynxMeta>> metadata)
    {
        foreach (var (path, mm) in metadata)
        {
            if (!path.Contains(".#", StringComparison.Ordinal) || !mm.Values.Any(m => m.IsOnlySecret)) continue;
            if (ObjectAt(root, path) is not { Count: > 0 } item) continue;
            var (head, value) = item.First();
            if (!mm.TryGetValue(head, out var opens) || !opens.IsOnlySecret) continue;
            // A head without a value is an empty group, or with a type what that type makes
            // of an empty text: `- db(object):secret` is "".
            var empty = value is SynxValue.Obj { Map.Count: 0 } or SynxValue.Str { Value.Length: 0 }
                || opens.TypeHint is { } hint && value.Equals(SynxParserCore.CastTyped("", hint));
            if (!empty) continue;
            foreach (var key in item.Keys.Skip(1))
            {
                if (!mm.TryGetValue(key, out var declared))
                    mm[key] = declared = new SynxMeta();
                if (!declared.IsSecret)
                    declared.Markers.Insert(0, "secret");
            }
        }
    }

    /// <summary>The object a metadata path names, or null when the document has none there.</summary>
    private static Dictionary<string, SynxValue>? ObjectAt(SynxValue root, string path)
    {
        var current = root;
        foreach (var segment in SynxParserCore.MetaPathSegments(path))
        {
            if (current is SynxValue.Obj o && o.Map.TryGetValue(segment, out var next))
                current = next;
            else if (current is SynxValue.Arr a && segment.StartsWith('#')
                     && int.TryParse(segment.AsSpan(1), NumberStyles.None, CultureInfo.InvariantCulture, out var index)
                     && index < a.Items.Count)
                current = a.Items[index];
            else
                return null;
        }
        return (current as SynxValue.Obj)?.Map;
    }

    /// <summary>
    /// The <c>:secret</c> pre-pass: every value under <c>:secret</c> is masked before any
    /// resolution, and what the key held is kept in <paramref name="originals"/> for the
    /// key's own turn.
    /// safety: a literal next to <c>:default</c>, <c>:replace</c>, <c>:format</c>,
    /// <c>:split</c>, … was left in the clear until its own turn, and the fields of a group
    /// under <c>:secret</c> were never masked here: <c>leak:alias password</c> above
    /// <c>password:secret:default:x hunter2</c> read <c>hunter2</c>.
    /// </summary>
    private static void MaskSecretLiterals(
        SynxValue value,
        Dictionary<string, Dictionary<string, SynxMeta>> metadata,
        string path,
        Dictionary<string, Dictionary<string, SynxValue>> originals)
    {
        if (value is not SynxValue.Obj o || metadata.Count == 0) return;
        if (metadata.TryGetValue(path, out var mm))
        {
            foreach (var (key, meta) in mm)
            {
                if (!meta.IsSecret) continue;
                if (!o.Map.TryGetValue(key, out var v) || v is SynxValue.Secret or SynxValue.Null) continue;
                o.Map[key] = MaskSecretValue(CloneValue(v));
                if (!originals.TryGetValue(path, out var here))
                {
                    here = new Dictionary<string, SynxValue>(StringComparer.Ordinal);
                    originals[path] = here;
                }
                here[key] = v;
            }
        }
        foreach (var (key, child) in o.Map)
        {
            if (child is SynxValue.Obj or SynxValue.Arr)
                MaskSecretSubtree(child, metadata, ChildPath(path, key)!, originals);
        }
    }

    /// <summary><see cref="MaskSecretLiterals"/> for the object or list at <paramref name="path"/>.</summary>
    private static void MaskSecretSubtree(
        SynxValue child,
        Dictionary<string, Dictionary<string, SynxMeta>> metadata,
        string path,
        Dictionary<string, Dictionary<string, SynxValue>> originals)
    {
        switch (child)
        {
            case SynxValue.Obj:
                MaskSecretLiterals(child, metadata, path, originals);
                break;
            case SynxValue.Arr arr:
                for (var idx = 0; idx < arr.Items.Count; idx++)
                {
                    if (arr.Items[idx] is SynxValue.Obj)
                        MaskSecretLiterals(arr.Items[idx], metadata, ItemPath(path, idx), originals);
                    // `- token:secret hunter2` with nothing under it is a text and has no
                    // turn of its own: it stays masked.
                    else if (arr.Items[idx] is SynxValue.Str
                             && metadata.TryGetValue(ItemPath(path, idx), out var declared)
                             && declared.Values.Any(m => m.IsSecret))
                        arr.Items[idx] = MaskSecretValue(arr.Items[idx]);
                }
                break;
        }
    }

    // ── Values as text and numbers ──

    /// <summary>The value at <paramref name="pathStr"/> (direct root key first, then a dot path), not copied.</summary>
    private static SynxValue? DeepGet(SynxValue root, string pathStr)
    {
        if (root is SynxValue.Obj om && om.Map.TryGetValue(pathStr, out var direct))
            return direct;
        var current = root;
        var start = 0;
        while (true)
        {
            var dot = pathStr.IndexOf('.', start);
            var part = dot < 0 ? pathStr[start..] : pathStr[start..dot];
            if (current is not SynxValue.Obj mo || !mo.Map.TryGetValue(part, out var next))
                return null;
            current = next;
            if (dot < 0) return current;
            start = dot + 1;
        }
    }

    private static double? ValueAsNumber(SynxValue v) => v switch
    {
        SynxValue.Int n => n.Value,
        SynxValue.Float f => f.Value,
        _ => null,
    };

    /// <summary>Value as text (interpolation, :join, :calc operands, enum checks, :prompt): synx-core <c>value_to_string</c>.</summary>
    private static string ValueToString(SynxValue v) => v switch
    {
        SynxValue.Str s => s.Value,
        // safety: a `:secret` value must never reach a string sink as plaintext.
        SynxValue.Secret => "[SECRET]",
        SynxValue.Int n => n.Value.ToString(CultureInfo.InvariantCulture),
        SynxValue.Float f => SynxNum.FormatNumber(f.Value),
        SynxValue.Bool b => b.Value ? "true" : "false",
        SynxValue.Null => "null",
        _ => "",
    };

    /// <summary>Text from outside the document (<c>:env</c>, <c>:default</c>, <c>:split</c>) as a value: Rust <c>cast_primitive</c>.</summary>
    private static SynxValue CastPrimitive(string val)
    {
        if (val.Length >= 2)
        {
            var a = val[0];
            var b = val[^1];
            if ((a == '"' && b == '"') || (a == '\'' && b == '\''))
                return new SynxValue.Str(val[1..^1]);
        }
        switch (val)
        {
            case "true": return new SynxValue.Bool(true);
            case "false": return new SynxValue.Bool(false);
            case "null": return new SynxValue.Null();
        }
        if (SynxNum.TryParseI64(val, out var i)) return new SynxValue.Int(i);
        // spec: `inf`, `NaN` and `1e400` are text. Read as floats they became `null` in
        // JSON: a host named `inf` lost its value.
        if (SynxNum.TryParseF64(val, out var d) && double.IsFinite(d)) return new SynxValue.Float(d);
        return new SynxValue.Str(val);
    }

    /// <summary><c>(string)</c> or <c>[type:string]</c> keeps env/default text as text instead of casting it.</summary>
    private static bool WantsString(SynxMeta meta) =>
        meta.TypeHint == "string" || meta.Constraints?.TypeName == "string";

    /// <summary>A whole result below 2^63 is an int, anything else a float.</summary>
    private static SynxValue NumberValue(double d) =>
        d % 1 == 0 && Math.Abs(d) < long.MaxValue ? new SynxValue.Int((long)d) : new SynxValue.Float(d);

    // ── :format ──

    private static string ApplyFormatPattern(string pattern, SynxValue value)
    {
        switch (value)
        {
            case SynxValue.Int n:
                if (pattern.Contains('d') || pattern.Contains('i'))
                    return FormatIntPattern(pattern, n.Value);
                if (pattern.Contains('f') || pattern.Contains('e'))
                    return FormatFloatPattern(pattern, n.Value);
                return n.Value.ToString(CultureInfo.InvariantCulture);
            case SynxValue.Float f:
                if (pattern.Contains('f') || pattern.Contains('e'))
                    return FormatFloatPattern(pattern, f.Value);
                // spec: a whole float takes an integer pattern — `12.0` under `%05d` is `00012`.
                if ((pattern.Contains('d') || pattern.Contains('i')) && f.Value % 1 == 0 && Math.Abs(f.Value) < 9.0e15)
                    return FormatIntPattern(pattern, (long)f.Value);
                return SynxNum.FormatNumber(f.Value);
            case SynxValue.Str s:
                return s.Value;
            default:
                return ValueToString(value);
        }
    }

    private static string FormatIntPattern(string pattern, long n)
    {
        // Guardrail: a user-controlled width can be enormous.
        const ulong maxWidth = 4096;
        var text = n.ToString(CultureInfo.InvariantCulture);
        if (pattern.StartsWith('%'))
        {
            var s = pattern.AsSpan(1);
            if (s.Length > 0 && s[^1] is 'd' or 'i')
            {
                var inner = s[..^1];
                if (inner.Length > 0 && inner[0] == '0' && SynxNum.TryParseU64(inner[1..], ulong.MaxValue, out var w))
                    return text.PadLeft((int)Math.Min(w, maxWidth), '0');
                if (SynxNum.TryParseU64(inner, ulong.MaxValue, out var w2))
                    return text.PadLeft((int)Math.Min(w2, maxWidth));
            }
        }
        return text;
    }

    private static string FormatFloatPattern(string pattern, double f)
    {
        const ulong maxPrec = 1024;
        if (pattern.StartsWith('%'))
        {
            var s = pattern.AsSpan(1);
            // %e — exponent form in the JavaScript `toExponential()` shape: 1.23456789e+5.
            if (s.SequenceEqual("e"))
            {
                if (f == 0) return "0e+0";
                var raw = SynxNum.LowerExpShortest(f);
                var epos = raw.LastIndexOf('e');
                if (epos >= 0)
                {
                    var mantissa = raw[..epos];
                    var expPart = raw[(epos + 1)..];
                    var sign = '+';
                    if (expPart.StartsWith('-')) { sign = '-'; expPart = expPart[1..]; }
                    else if (expPart.StartsWith('+')) expPart = expPart[1..];
                    if (mantissa.EndsWith(".0", StringComparison.Ordinal)) mantissa = mantissa[..^2];
                    return $"{mantissa}e{sign}{expPart}";
                }
                return raw;
            }
            if (s.Length > 0 && s[^1] is 'f' or 'e')
            {
                var inner = s[..^1];
                if (inner.Length > 0 && inner[0] == '.' && SynxNum.TryParseU64(inner[1..], ulong.MaxValue, out var prec))
                {
                    var p = (int)Math.Min(prec, maxPrec);
                    return s[^1] == 'e' ? SynxNum.ExpFixed(f, p) : SynxNum.Fixed(f, p);
                }
            }
        }
        return SynxNum.Display(f);
    }

    private static string DelimiterFromKeyword(string kw) => kw switch
    {
        "space" => " ",
        "pipe" => "|",
        "dash" => "-",
        "dot" => ".",
        "semi" => ";",
        "tab" => "\t",
        "slash" => "/",
        _ => kw,
    };

    private static bool AllowSpam(string bucketKey, ulong maxCalls, ulong windowSec)
    {
        // safety: `TimeSpan.FromSeconds` throws OverflowException past about 29 000 years —
        // `key:spam:1:18446744073709551615` threw it out of ParseActive.
        var window = windowSec >= (ulong)TimeSpan.MaxValue.TotalSeconds
            ? TimeSpan.MaxValue
            : TimeSpan.FromSeconds(Math.Max(1, (double)windowSec));
        lock (SpamLock)
        {
            if (!SpamBuckets.TryGetValue(bucketKey, out var calls))
            {
                calls = [];
                SpamBuckets[bucketKey] = calls;
            }
            var now = DateTime.UtcNow;
            calls.RemoveAll(ts => now - ts > window);
            if ((ulong)calls.Count >= maxCalls) return false;
            calls.Add(now);
            return true;
        }
    }

    /// <summary>The integer at the start of <paramref name="s"/> (after whitespace, optional sign), or 0 — JavaScript's <c>parseInt(s, 10) || 0</c>.</summary>
    private static long LeadingInt(string s)
    {
        var t = s.AsSpan().TrimStart();
        var i = 0;
        var neg = false;
        if (t.Length > 0 && t[0] is '-' or '+')
        {
            neg = t[0] == '-';
            i = 1;
        }
        long n = 0;
        for (; i < t.Length && char.IsAsciiDigit(t[i]); i++)
        {
            var d = t[i] - '0';
            n = n > (long.MaxValue - d) / 10 ? long.MaxValue : n * 10 + d;
        }
        return neg ? -n : n;
    }

    /// <summary>Compare two versions: each dot-separated part is its leading integer, positions never shift.</summary>
    private static bool CompareVersions(string current, string op, string required)
    {
        var cv = current.Split('.').Select(LeadingInt).ToList();
        var rv = required.Split('.').Select(LeadingInt).ToList();
        var len = Math.Max(cv.Count, rv.Count);
        var ord = 0;
        for (var i = 0; i < len; i++)
        {
            var a = i < cv.Count ? cv[i] : 0;
            var b = i < rv.Count ? rv[i] : 0;
            if (a == b) continue;
            ord = a.CompareTo(b);
            break;
        }
        return op switch
        {
            ">=" => ord >= 0,
            "<=" => ord <= 0,
            ">" => ord > 0,
            "<" => ord < 0,
            "==" or "=" => ord == 0,
            "!=" => ord != 0,
            _ => false,
        };
    }

    /// <summary>Rust <c>str::lines</c>: split at <c>\n</c>, drop one trailing <c>\r</c> per line, no final empty line.</summary>
    private static List<string> RustLines(string content)
    {
        var lines = new List<string>();
        var start = 0;
        while (start < content.Length)
        {
            var nl = content.IndexOf('\n', start);
            var end = nl < 0 ? content.Length : nl;
            var line = content[start..end];
            if (line.EndsWith('\r')) line = line[..^1];
            lines.Add(line);
            if (nl < 0) break;
            start = nl + 1;
        }
        return lines;
    }

    /// <summary>The lock files <c>:once</c> has touched in this top-level resolve.</summary>
    [ThreadStatic]
    private static Dictionary<string, SynxLockFile>? t_locks;

    private static void CloseLocks()
    {
        if (t_locks == null) return;
        foreach (var held in t_locks.Values) held.Dispose();
        t_locks = null;
    }

    /// <summary>The value <c>:once</c> gives <paramref name="key"/>: the one the lock file holds, else a new one.</summary>
    private static string OnceValue(string lockPath, string key, string kind)
    {
        var locks = t_locks ??= new(StringComparer.Ordinal);
        if (!locks.TryGetValue(lockPath, out var held))
            locks[lockPath] = held = SynxLockFile.Open(lockPath);
        return held.Value(key) ?? held.Record(key, GenerateOnce(kind));
    }

    private static string GenerateOnce(string kind) => kind switch
    {
        "timestamp" => DateTimeOffset.UtcNow.ToUnixTimeSeconds().ToString(CultureInfo.InvariantCulture),
        "random" => (NextU64() % uint.MaxValue).ToString(CultureInfo.InvariantCulture),
        _ => GenerateUuid(),
    };

    /// <summary>A value from file content by key path: JSON dot path, or a SYNX document's key path.</summary>
    private static SynxValue? ExtractFromContent(string content, string keyPath, string ext)
    {
        var parts = keyPath.Split('.');
        if (ext == "json")
        {
            try
            {
                using var doc = JsonDocument.Parse(content);
                var current = doc.RootElement;
                foreach (var part in parts)
                {
                    if (current.ValueKind != JsonValueKind.Object || !current.TryGetProperty(part, out var next))
                        return null;
                    current = next;
                }
                return SynxFormat.JsonElementToSynxValue(current);
            }
            catch (JsonException)
            {
                return null;
            }
        }
        SynxValue cur = SynxParserCore.Parse(content).Root;
        foreach (var part in parts)
        {
            if (cur is not SynxValue.Obj o || !o.Map.TryGetValue(part, out var next))
                return null;
            cur = next;
        }
        return cur;
    }

    /// <summary>A value as SYNX text for <c>:prompt</c>.</summary>
    private static string StringifyValue(SynxValue value, int indent)
    {
        var sp = new string(' ', indent);
        switch (value)
        {
            case SynxValue.Obj o:
            {
                var keys = o.Map.Keys.ToList();
                keys.Sort(CodePointComparer.Instance);
                var sb = new StringBuilder();
                foreach (var key in keys)
                {
                    var val = o.Map[key];
                    switch (val)
                    {
                        case SynxValue.Obj:
                            sb.Append(sp).Append(key).Append('\n');
                            sb.Append(StringifyValue(val, indent + 2));
                            break;
                        case SynxValue.Arr arr:
                            sb.Append(sp).Append(key).Append('\n');
                            foreach (var item in arr.Items)
                                sb.Append(sp).Append("  - ").Append(ValueToString(item)).Append('\n');
                            break;
                        default:
                            sb.Append(sp).Append(key).Append(' ').Append(ValueToString(val)).Append('\n');
                            break;
                    }
                }
                return sb.ToString();
            }
            case SynxValue.Arr a:
            {
                // A list prompts as its items, as a list inside an object does.
                var sb = new StringBuilder();
                foreach (var item in a.Items)
                    sb.Append(sp).Append("  - ").Append(ValueToString(item)).Append('\n');
                return sb.ToString();
            }
            default:
                return sp + ValueToString(value) + "\n";
        }
    }

    // ── Interpolation ──

    /// <summary>Rust <c>char::is_alphanumeric</c> on whole scalars, or <c>_</c> / <c>.</c>.</summary>
    private static bool IsRefName(string s)
    {
        foreach (var r in s.EnumerateRunes())
        {
            if (r.Value is '_' or '.') continue;
            var cat = Rune.GetUnicodeCategory(r);
            if (Rune.IsLetterOrDigit(r) || cat is UnicodeCategory.LetterNumber or UnicodeCategory.OtherNumber)
                continue;
            return false;
        }
        return true;
    }

    /// <summary>Append at most <paramref name="room"/> UTF-8 bytes of <paramref name="s"/>, cut at a character boundary.</summary>
    private static void AppendCapped(StringBuilder sb, ref int bytes, string s, int room)
    {
        if (room <= 0) return;
        var i = 0;
        var used = 0;
        while (i < s.Length)
        {
            var pair = char.IsHighSurrogate(s[i]) && i + 1 < s.Length && char.IsLowSurrogate(s[i + 1]);
            var b = pair ? 4 : SynxNum.Utf8Len(s[i]);
            if (used + b > room) break;
            used += b;
            i += pair ? 2 : 1;
        }
        sb.Append(s, 0, i);
        bytes += used;
    }

    /// <summary>
    /// Resolve <c>{key}</c>, <c>{key.nested}</c>, <c>{key:alias}</c>, <c>{key:include}</c> in a
    /// string; null when the text would pass <paramref name="cap"/> UTF-8 bytes.
    /// </summary>
    private static string? ResolveInterpolation(string tpl, SynxValue root,
        Dictionary<string, SynxValue> localMap, Dictionary<string, SynxValue> includes, long cap)
    {
        var sb = new StringBuilder(tpl.Length);
        var bytes = 0;
        var i = 0;
        while (i < tpl.Length)
        {
            if (bytes >= MaxEngineScratchString) break;
            if (tpl[i] == '{')
            {
                var close = tpl.IndexOf('}', i + 1);
                if (close > i)
                {
                    var inner = tpl.Substring(i + 1, close - i - 1);
                    var colon = inner.IndexOf(':');
                    string? refName = null;
                    SynxValue? resolved = null;
                    if (colon >= 0)
                    {
                        var name = inner[..colon];
                        if (IsRefName(name))
                        {
                            refName = name;
                            var scope = inner[(colon + 1)..];
                            if (scope == "include")
                            {
                                if (includes.Count == 1)
                                    resolved = DeepGet(includes.Values.First(), name);
                            }
                            else if (includes.TryGetValue(scope, out var inc))
                                resolved = DeepGet(inc, name);
                        }
                    }
                    else if (IsRefName(inner))
                    {
                        refName = inner;
                        resolved = DeepGet(root, inner) ?? (localMap.TryGetValue(inner, out var lv) ? lv : null);
                    }
                    if (refName != null)
                    {
                        if (resolved != null)
                        {
                            var text = ValueToString(resolved);
                            var room = MaxEngineScratchString - bytes;
                            // Refused before the copy is made, not after.
                            var whole = SynxNum.Utf8Len(text);
                            if (whole <= room && bytes + whole > cap) return null;
                            AppendCapped(sb, ref bytes, text, room);
                        }
                        else
                        {
                            sb.Append('{');
                            bytes++;
                            AppendCapped(sb, ref bytes, inner, MaxEngineScratchString - (bytes + 1));
                            if (bytes < MaxEngineScratchString)
                            {
                                sb.Append('}');
                                bytes++;
                            }
                        }
                        if (bytes > cap) return null;
                        i = close + 1;
                        continue;
                    }
                }
            }
            // One whole character of literal text.
            if (char.IsHighSurrogate(tpl[i]) && i + 1 < tpl.Length && char.IsLowSurrogate(tpl[i + 1]))
            {
                sb.Append(tpl, i, 2);
                bytes += 4;
                i += 2;
            }
            else
            {
                sb.Append(tpl[i]);
                bytes += SynxNum.Utf8Len(tpl[i]);
                i++;
            }
        }
        return bytes > cap ? null : sb.ToString();
    }

    private static string PluralCategory(string lang, long n)
    {
        var absN = n == long.MinValue ? (ulong)long.MaxValue + 1 : (ulong)Math.Abs(n);
        var n10 = absN % 10;
        var n100 = absN % 100;
        return lang switch
        {
            "ru" or "uk" or "be" or "pl" => n10 == 1 && n100 != 11 ? "one"
                : n10 is >= 2 and <= 4 && n100 is not (>= 12 and <= 14) ? "few"
                : "many",
            "cs" or "sk" => absN == 1 ? "one" : absN is >= 2 and <= 4 ? "few" : "other",
            "ar" => absN == 0 ? "zero" : absN == 1 ? "one" : absN == 2 ? "two"
                : n100 is >= 3 and <= 10 ? "few" : n100 is >= 11 and <= 99 ? "many" : "other",
            "fr" or "pt" => absN <= 1 ? "one" : "other",
            "ja" or "zh" or "ko" or "vi" or "th" => "other",
            _ => absN == 1 ? "one" : "other",
        };
    }

    private static SynxValue WeightedPick(List<SynxValue> items, List<double> weights)
    {
        var w = new List<double>(weights);
        if (w.Count < items.Count)
        {
            var assigned = w.Sum();
            // Room left under 100 is shared equally; past 100, unassigned items get the
            // average assigned weight so they stay visible.
            var perItem = assigned < 100.0
                ? (100.0 - assigned) / (items.Count - w.Count)
                : assigned / w.Count;
            while (w.Count < items.Count) w.Add(perItem);
        }
        var total = w.Sum();
        if (total <= 0) return CloneValue(items[RandomInt(items.Count)]);
        var rv = RandomF64_01();
        double cum = 0;
        for (var i = 0; i < items.Count; i++)
        {
            cum += w[i] / total;
            if (rv <= cum) return CloneValue(items[i]);
        }
        return items.Count > 0 ? CloneValue(items[^1]) : new SynxValue.Null();
    }

    // ── :calc ──

    private static bool IsWordChar(char c) => char.IsAsciiLetterOrDigit(c) || c == '_';

    /// <summary>
    /// A key whole-word substitution can reach in ways a token lookup cannot: one with a
    /// non-word character (<c>max-hp</c>, <c>a.b</c>, <c>цена</c>), or one a substituted number
    /// can itself spell (<c>2</c>, <c>NaN</c>, <c>inf</c>).
    /// </summary>
    private static bool IsCalcSpecialKey(string k)
    {
        var allWord = true;
        var allDigit = true;
        foreach (var c in k)
        {
            if (!IsWordChar(c)) allWord = false;
            if (!char.IsAsciiDigit(c)) allDigit = false;
        }
        return !allWord || allDigit || k == "NaN" || k == "inf";
    }

    /// <summary>
    /// Substitute numeric names into a <c>:calc</c> expression: a key of the current object
    /// first (it shadows the root), then a root key. Null when the result grows past
    /// <see cref="MaxCalcResolvedLen"/>. perf: one pass over the words with a lookup each;
    /// the sequential form survives only when a special key with a numeric value is in play.
    /// </summary>
    private static string? SubstituteCalcVars(string expr, Dictionary<string, SynxValue> local, string selfKey,
        Dictionary<string, SynxValue>? root, List<string> rootSpecial,
        Dictionary<Dictionary<string, SynxValue>, CalcKeys> cache)
    {
        var localIsRoot = ReferenceEquals(root, local);
        var outer = localIsRoot ? null : root;

        // perf: every special key is looked at for every expression below, which thousands of
        // keys like `a-1` next to thousands of `:calc` lines made quadratic. When the
        // expression has fewer places for a key than there are keys, the places are looked at.
        var localKeys = CalcKeys.Of(cache, local);
        var count = localKeys.Special.Count + (outer == null ? 0 : rootSpecial.Count);
        if (count > 64)
        {
            var outerKeys = outer == null ? null : CalcKeys.Of(cache, outer);
            var lengths = Math.Min(Math.Max(localKeys.Lengths.Length, outerKeys?.Lengths.Length ?? 0), expr.Length);
            if ((long)expr.Length * (lengths + 1) * Math.Min(expr.Length / 2 + 1, 16) < count)
                return SubstituteByPlace(expr, local, localKeys, selfKey, outer, outerKeys);
        }

        var special = false;
        if (root != null)
        {
            foreach (var k in rootSpecial)
            {
                if (root.TryGetValue(k, out var v) && ValueAsNumber(v) != null) { special = true; break; }
            }
        }
        if (!special && !localIsRoot)
        {
            foreach (var k in localKeys.Special)
            {
                if (k != selfKey && local.TryGetValue(k, out var v) && ValueAsNumber(v) != null) { special = true; break; }
            }
        }

        if (special)
        {
            // Exact sequential whole-word replacement, object before root.
            var resolved = expr;
            var maps = localIsRoot || root == null ? new[] { local } : new[] { local, root };
            foreach (var m in maps)
            {
                foreach (var (rk, rv) in m)
                {
                    if (ReferenceEquals(m, local) && rk == selfKey) continue;
                    if (ValueAsNumber(rv) is not { } n) continue;
                    // An empty name matches everywhere: the expression only grows past the cap.
                    if (rk.Length == 0) return null;
                    // perf: nearly no special key stands in a given expression.
                    if (!resolved.Contains(rk, StringComparison.Ordinal)) continue;
                    resolved = ReplaceWord(resolved, rk, SynxNum.FormatNumber(n));
                    if (SynxNum.Utf8Len(resolved) > MaxCalcResolvedLen) return null;
                }
            }
            return resolved;
        }

        var sb = new StringBuilder(expr.Length + 16);
        var bytes = 0;
        var i = 0;
        while (i < expr.Length)
        {
            if (IsWordChar(expr[i]))
            {
                var start = i;
                while (i < expr.Length && IsWordChar(expr[i])) i++;
                var token = expr[start..i];
                double? n = null;
                if (token != selfKey && local.TryGetValue(token, out var lv)) n = ValueAsNumber(lv);
                if (n == null && root != null && root.TryGetValue(token, out var rv)) n = ValueAsNumber(rv);
                var text = n is { } num ? SynxNum.FormatNumber(num) : token;
                sb.Append(text);
                bytes += text.Length;
            }
            else
            {
                if (char.IsHighSurrogate(expr[i]) && i + 1 < expr.Length && char.IsLowSurrogate(expr[i + 1]))
                {
                    sb.Append(expr, i, 2);
                    bytes += 4;
                    i += 2;
                }
                else
                {
                    sb.Append(expr[i]);
                    bytes += SynxNum.Utf8Len(expr[i]);
                    i++;
                }
            }
            if (bytes > MaxCalcResolvedLen) return null;
        }
        return sb.ToString();
    }

    /// <summary>Replace whole-word occurrences of <paramref name="word"/> (word = ASCII alphanumerics and <c>_</c>).</summary>
    private static string ReplaceWord(string haystack, string word, string replacement)
    {
        if (word.Length > haystack.Length) return haystack;
        var sb = new StringBuilder(haystack.Length);
        var i = 0;
        var last = haystack.Length - word.Length;
        while (i <= last)
        {
            if (string.CompareOrdinal(haystack, i, word, 0, word.Length) == 0)
            {
                var beforeOk = i == 0 || !IsWordChar(haystack[i - 1]);
                var afterOk = i + word.Length >= haystack.Length || !IsWordChar(haystack[i + word.Length]);
                if (beforeOk && afterOk)
                {
                    sb.Append(replacement);
                    i += word.Length;
                    continue;
                }
            }
            sb.Append(haystack[i]);
            i++;
        }
        if (i < haystack.Length) sb.Append(haystack, i, haystack.Length - i);
        return sb.ToString();
    }

    /// <summary>Substitute dot-path references (<c>base.hp</c>, <c>server.port</c>) with root values. Null when too long.</summary>
    private static string? ResolveCalcDots(string resolved, SynxValue root)
    {
        var sb = new StringBuilder(resolved.Length);
        var bytes = 0;
        var i = 0;
        var len = resolved.Length;
        while (i < len)
        {
            if (IsWordChar(resolved[i]))
            {
                var start = i;
                var hasDot = false;
                while (i < len && (IsWordChar(resolved[i]) || resolved[i] == '.'))
                {
                    if (resolved[i] == '.') hasDot = true;
                    i++;
                }
                var token = resolved[start..i];
                var text = token;
                if (hasDot && DeepGet(root, token) is { } dv && ValueAsNumber(dv) is { } n)
                    text = SynxNum.FormatNumber(n);
                sb.Append(text);
                bytes += text.Length;
            }
            else if (char.IsHighSurrogate(resolved[i]) && i + 1 < len && char.IsLowSurrogate(resolved[i + 1]))
            {
                sb.Append(resolved, i, 2);
                bytes += 4;
                i += 2;
            }
            else
            {
                sb.Append(resolved[i]);
                bytes += SynxNum.Utf8Len(resolved[i]);
                i++;
            }
            if (bytes > MaxCalcResolvedLen) return null;
        }
        return sb.ToString();
    }
}
