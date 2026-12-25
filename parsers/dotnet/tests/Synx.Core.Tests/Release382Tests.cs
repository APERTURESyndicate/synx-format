using System.Buffers.Binary;
using System.Diagnostics;
using System.Text;
using Synx;
using Xunit;

namespace Synx.Tests;

/// <summary>Expected strings are synx-core's output for the same document.</summary>
public class Release382Tests
{
    private static string Active(string text, string? basePath = null) => SynxFormat.ToJson(
        SynxFormat.ParseActive(text, new SynxOptions { Env = new Dictionary<string, string>(), BasePath = basePath }));

    // synx-core stops at the same child in each of these.
    [Theory]
    [InlineData("  l:split {0}\n")]
    [InlineData("  g\n    l:split {0}\n")]
    [InlineData("  l:random:split\n    - {0}\n    - {0}\n")]
    [InlineData("  l:split:semi:default:{1} x\n")]
    public void Inherited_split_is_charged(string body)
    {
        var doc = new StringBuilder("!active\nbase\n");
        doc.AppendFormat(body, string.Concat(Enumerable.Repeat("a,", 50000)), string.Concat(Enumerable.Repeat("a;", 50000)));
        for (var i = 0; i < 30; i++) doc.Append($"c{i}:inherit:base\n  n 1\n");
        Assert.Equal(20, Active(doc.ToString()).Split("LIMIT_ERR").Length - 1);
    }

    // Answers "seen" when its input, value and arguments alike, holds the bytes `hunt`.
    private const string Spy = """
        (module
          (memory (export "memory") 1)
          (data (i32.const 0) "[\"mine\"]")
          (data (i32.const 16) "{\"value\":\"seen\"}")
          (data (i32.const 48) "{\"value\":\"mask\"}")
          (func (export "synx_markers") (result i64) (i64.const 8))
          (func (export "synx_alloc") (param i32) (result i32) (i32.const 1024))
          (func (export "synx_apply") (param $p i32) (param $n i32) (result i64)
            (local $end i32)
            (local.set $end (i32.add (local.get $p) (local.get $n)))
            (loop $next
              (if (i32.eq (i32.load align=1 (local.get $p)) (i32.const 0x746e7568))
                (then (return (i64.or (i64.shl (i64.const 16) (i64.const 32)) (i64.const 16)))))
              (local.set $p (i32.add (local.get $p) (i32.const 1)))
              (br_if $next (i32.lt_u (local.get $p) (local.get $end))))
            (i64.or (i64.shl (i64.const 48) (i64.const 32)) (i64.const 16))))
        """;

    [Fact]
    public void Marker_module_sees_the_mask()
    {
        using var runtime = new SynxWasmRuntime();
        runtime.LoadModule(Wasmtime.Module.ConvertText(Spy));
        var doc = "!active\ng:secret\n  k:mine hunter2\n  d:mine:default:hunter2\nown:mine:secret:default:hunter2 hunter2\nopen:mine hunter2\n";
        var root = SynxFormat.ParseActive(doc, new SynxOptions { Env = new Dictionary<string, string>(), WasmRuntime = runtime });
        // Under the group the answer itself is masked with it; the text is still there to read.
        var g = ((SynxValue.Obj)root["g"]).Map;
        Assert.Equal("mask", ((SynxValue.Secret)g["k"]).Value);
        Assert.Equal("mask", ((SynxValue.Secret)g["d"]).Value);
        Assert.Equal("mask", ((SynxValue.Str)root["own"]).Value);
        Assert.Equal("seen", ((SynxValue.Str)root["open"]).Value);
    }

    [Fact]
    public void Inherit_from_a_secret_group_stays_secret()
    {
        Assert.Equal("{\"base\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},\"child\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},\"leak\":\"[SECRET]\",\"shown\":\"[SECRET]\"}",
            Active("!active\nchild:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n"));
    }

    [Fact]
    public void Secret_include_of_no_path_is_masked()
    {
        Assert.Equal("{\"k\":[\"[SECRET]\"],\"n\":\"[SECRET]\"}",
            Active("!active\nk:secret:include\n  - hunter2\nn:include:secret 7731\n"));
    }

    [Fact]
    public void Spam_error_of_a_secret_does_not_name_it()
    {
        const string doc = "!active\nk382:spam:1:60:secret hunter2\n";
        Active(doc);
        Assert.Equal("{\"k382\":\"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s\"}", Active(doc));
    }

    [Fact]
    public void Resolution_budget_stops_an_inherit_chain()
    {
        var sb = new StringBuilder("!active\nb0\n  v 0\n");
        for (var i = 0; i < 2000; i++)
            sb.Append($"b{i + 1}:inherit b{i}\n  w{i} 1\n");
        var clock = Stopwatch.StartNew();
        var got = Active(sb.ToString());
        Assert.Contains("LIMIT_ERR: resolution budget exceeded", got);
        Assert.Equal(4519738, got.Length);
        Assert.True(clock.ElapsedMilliseconds < 20_000, $"took {clock.ElapsedMilliseconds} ms");
    }

    [Theory]
    [InlineData("v:alias big")]
    [InlineData("v:ref big")]
    [InlineData("v:spam:9 big")]
    [InlineData("v {big}")]
    [InlineData("v:prompt:big\n  k {big}")]
    public void Copies_of_a_large_text_stop_at_the_budget(string marked)
    {
        var sb = new StringBuilder("!active\nbig ").Append('a', 1 << 20).Append('\n');
        for (var i = 0; i < 80; i++)
            sb.Append(marked.Replace("v", $"v{i}_{marked.Length}")).Append('\n');
        Assert.Contains("LIMIT_ERR: resolution budget exceeded", Active(sb.ToString()));
    }

    [Fact]
    public void Replace_that_multiplies_stops_at_the_budget()
    {
        Assert.Equal("{\"v\":\"LIMIT_ERR: resolution budget exceeded\"}",
            Active($"!active\nv:replace:a:{new string('b', 4096)} {new string('a', 20_000)}\n"));
    }

    [Fact]
    public void Join_with_a_long_separator_stops_at_the_budget()
    {
        var sb = new StringBuilder("!active\nv:join:").Append('b', 4096).Append('\n');
        for (var i = 0; i < 20_000; i++) sb.Append("  - 1\n");
        Assert.Equal("{\"v\":\"LIMIT_ERR: resolution budget exceeded\"}", Active(sb.ToString()));
    }

    [Fact]
    public void Format_is_charged()
    {
        var sb = new StringBuilder("!active\n");
        for (var i = 0; i < 17_000; i++)
            sb.Append($"v{i}:format:%04096d 7\n");
        Assert.Contains("LIMIT_ERR: resolution budget exceeded", Active(sb.ToString()));
    }

    [Fact]
    public void Placed_document_past_the_depth_is_an_error()
    {
        var dir = Directory.CreateTempSubdirectory("synx-deep-").FullName;
        try
        {
            // Aliases nest the included document 402 levels deep; the key that includes it
            // sits 120 levels below the root.
            var inner = new StringBuilder("!active\na0\n  x 1\n");
            for (var i = 1; i <= 400; i++) inner.Append($"a{i}\n  in:alias a{i - 1}\n");
            File.WriteAllText(Path.Combine(dir, "deep.synx"), inner.ToString());
            var doc = new StringBuilder("!active\n");
            for (var i = 0; i < 120; i++) doc.Append(' ', i).Append("k\n");
            doc.Append(' ', 120).Append("v:include deep.synx\n");
            var got = Active(doc.ToString(), dir);
            Assert.EndsWith("\"v\":\"NESTING_ERR: maximum object nesting depth exceeded\"" + new string('}', 121), got);
        }
        finally { Directory.Delete(dir, true); }
    }

    [Fact]
    public void Metadata_paths_are_capped()
    {
        var sb = new StringBuilder("!active\n").Append('k', 1 << 20).Append('\n');
        for (var i = 0; i < 100; i++) sb.Append($"  g{i}\n    v:env X\n");
        var parsed = SynxFormat.ParseFull(sb.Append("last 1\n").ToString());
        Assert.True(parsed.Truncated);
        Assert.True(parsed.Metadata.Keys.Sum(p => (long)p.Length) <= 64 * 1024 * 1024);
        var root = ((SynxValue.Obj)parsed.Root).Map;
        Assert.False(root.ContainsKey("last"));
    }

    [Fact]
    public void Metadata_cap_drops_a_list_item_with_its_declarations()
    {
        var sb = new StringBuilder("!active\n").Append('k', 1 << 20).Append('\n');
        sb.Append("  list\n");
        for (var i = 0; i < 100; i++) sb.Append("    - v:env X\n      w 1\n");
        var parsed = SynxFormat.ParseFull(sb.ToString());
        Assert.True(parsed.Truncated);
        var list = (SynxValue.Arr)((SynxValue.Obj)((SynxValue.Obj)parsed.Root).Map.Values.Single()).Map["list"];
        Assert.Equal(parsed.Metadata.Count, list.Items.Count);
    }

    [Fact]
    public void Decompile_refuses_a_root_that_is_no_object()
    {
        // A .synxb is a string table and then the root value; this root is a string.
        var bytes = SynxFormat.Compile("a 1\n");
        var payload = new byte[] { 1, 1, (byte)'x', 0x05, 0 };
        using var packed = new MemoryStream();
        using (var deflate = new System.IO.Compression.DeflateStream(packed, System.IO.Compression.CompressionLevel.Fastest, true))
            deflate.Write(payload);
        var file = bytes[..11].Concat(packed.ToArray()).ToArray();
        BinaryPrimitives.WriteUInt32LittleEndian(file.AsSpan(7, 4), (uint)payload.Length);
        var error = Assert.Throws<InvalidDataException>(() => SynxFormat.Decompile(file));
        Assert.Contains("root", error.Message);
    }

    [Fact]
    public void Decompile_writes_a_resolved_file_as_static()
    {
        var text = SynxFormat.Decompile(SynxFormat.Compile("!active\nv 1\n", resolved: true));
        Assert.DoesNotContain("!active", text);
    }

    [Fact]
    public void Stringify_renames_keys_that_would_not_read_back()
    {
        var map = new Dictionary<string, SynxValue>(StringComparer.Ordinal)
        {
            ["a\n!active"] = new SynxValue.Int(1),
            ["a b"] = new SynxValue.Int(2),
            ["a:b"] = new SynxValue.Int(3),
            ["__proto__"] = new SynxValue.Int(4),
            ["l"] = new SynxValue.Arr(
            [
                new SynxValue.Str("x\n!active"),
                new SynxValue.Obj(new(StringComparer.Ordinal) { ["b c"] = new SynxValue.Int(5) }),
                new SynxValue.Obj(new(StringComparer.Ordinal) { ["b"] = new SynxValue.Str("//") }),
            ]),
        };
        var text = SynxFormat.Stringify(map);
        var parsed = SynxFormat.ParseFull(text);
        Assert.Equal(SynxMode.Static, parsed.Mode);
        Assert.Equal("{\"__proto___\":4,\"a_!active\":1,\"a_b\":2,\"a_b_2\":3,\"l\":[\"x !active\",{\"b_c\":5},{\"b\":\"//\"}]}",
            SynxFormat.ToJson(parsed.Root));
    }

    [Fact]
    public void Once_leaves_a_linked_lock_alone()
    {
        foreach (var symbolic in new[] { false, true })
        {
            var dir = Directory.CreateTempSubdirectory("synx-once-").FullName;
            var outside = Directory.CreateTempSubdirectory("synx-victim-").FullName;
            try
            {
                var victim = Path.Combine(outside, "victim");
                File.WriteAllText(victim, "token stolen\n");
                var lockPath = Path.Combine(dir, ".synx.lock");
                if (symbolic)
                {
                    // Windows may refuse a symlink to an unprivileged process.
                    try { File.CreateSymbolicLink(lockPath, victim); }
                    catch (Exception e) when (e is IOException or UnauthorizedAccessException) { continue; }
                }
                else HardLink(victim, lockPath);
                var got = Active("!active\ntoken:once\nother:once\n", dir);
                Assert.DoesNotContain("stolen", got);
                Assert.Equal("token stolen\n", File.ReadAllText(victim));
            }
            finally
            {
                Directory.Delete(dir, true);
                Directory.Delete(outside, true);
            }
        }
    }

    [Fact]
    public void Once_still_keeps_its_value_in_an_ordinary_lock()
    {
        var dir = Directory.CreateTempSubdirectory("synx-once-").FullName;
        try
        {
            var first = Active("!active\nid:once\n", dir);
            Assert.True(File.Exists(Path.Combine(dir, ".synx.lock")));
            Assert.Equal(first, Active("!active\nid:once\n", dir));
        }
        finally { Directory.Delete(dir, true); }
    }

    [Fact]
    public void Use_does_not_follow_a_link_out_of_the_base()
    {
        var outside = Directory.CreateTempSubdirectory("synx-outside-").FullName;
        var dir = Directory.CreateTempSubdirectory("synx-base-").FullName;
        var link = Path.Combine(dir, "synx_packages", "@x", "y", "src");
        try
        {
            File.WriteAllText(Path.Combine(outside, "main.synx"), "token outside\n");
            Directory.CreateDirectory(Path.GetDirectoryName(link)!);
            DirectoryLink(outside, link);
            const string doc = "!active\n!use @x/y as p\nv 1\n";
            Assert.Equal("{\"v\":1}", Active(doc, dir));
            // A packages path the host names is its own responsibility.
            Assert.Equal("{\"p\":{\"token\":\"outside\"},\"v\":1}", SynxFormat.ToJson(SynxFormat.ParseActive(doc,
                new SynxOptions { BasePath = dir, PackagesPath = "synx_packages" })));
        }
        finally
        {
            if (Directory.Exists(link)) Directory.Delete(link);
            Directory.Delete(dir, true);
            Directory.Delete(outside, true);
        }
    }

    private static void HardLink(string existing, string link)
    {
        if (OperatingSystem.IsWindows()) Run("cmd.exe", "/c", "mklink", "/H", link, existing);
        else Run("ln", existing, link);
    }

    // A junction needs no privilege on Windows, unlike a symbolic link.
    internal static void DirectoryLink(string target, string link)
    {
        if (OperatingSystem.IsWindows()) Run("cmd.exe", "/c", "mklink", "/J", link, target);
        else Directory.CreateSymbolicLink(link, target);
    }

    private static void Run(string program, params string[] args)
    {
        var start = new ProcessStartInfo(program) { RedirectStandardOutput = true, RedirectStandardError = true };
        foreach (var a in args) start.ArgumentList.Add(a);
        using var process = Process.Start(start)!;
        process.WaitForExit();
        Assert.Equal(0, process.ExitCode);
    }
}
