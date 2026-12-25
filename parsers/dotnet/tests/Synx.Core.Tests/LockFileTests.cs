using Synx;
using Xunit;

namespace Synx.Tests;

public class LockFileTests
{
    private static void InDir(Action<string, string> test)
    {
        var dir = Directory.CreateTempSubdirectory("synx-lock-").FullName;
        try { test(dir, Path.Combine(dir, ".synx.lock")); }
        finally { Directory.Delete(dir, true); }
    }

    // Another process reads and writes the same file; none may undo another.
    [Fact]
    public void Once_appends_and_leaves_what_is_there() => InDir((dir, path) =>
    {
        const string before = "a 1\r\n# a note\r\nb 2";
        File.WriteAllText(path, before);
        var m = SynxFormat.ParseActive("!active\na:once\nc:once\n", new SynxOptions { BasePath = dir });
        Assert.Equal("1", m["a"].AsString());
        Assert.Equal(before + "\nc " + m["c"].AsString() + "\n", File.ReadAllText(path));
    });

    [Fact]
    public void The_first_line_for_a_key_is_its_value_for_everyone() => InDir((_, path) =>
    {
        using var first = SynxLockFile.Open(path);
        using var second = SynxLockFile.Open(path);
        Assert.Equal("x", first.Record("k", "x"));
        Assert.Equal("x", second.Record("k", "y"));
        Assert.Equal("z", second.Record("j", "z"));
        first.Dispose();
        second.Dispose();
        Assert.Equal("k x\nj z\n", File.ReadAllText(path));
    });

    // "Absent" is not a permission: what stands at the path is judged at the opening that writes.
    [Fact]
    public void A_link_put_where_the_lock_was_absent_is_not_written() => InDir((dir, path) =>
    {
        var victim = Path.Combine(dir, "victim");
        File.WriteAllText(victim, "token stolen\n");
        using var held = SynxLockFile.Open(path);
        Assert.Null(held.Value("token"));
        Assert.True(HardLink(victim, path));
        Assert.Equal("mine", held.Record("token", "mine"));
        Assert.Equal("mine", held.Value("token"));
        Assert.Equal("token stolen\n", File.ReadAllText(victim));
    });

    // A lock that may not be used keeps its values for the resolve, and only for it.
    [Fact]
    public void A_lock_that_may_not_be_used_keeps_its_values_in_memory() => InDir((_, path) =>
    {
        Directory.CreateDirectory(path);
        using var held = SynxLockFile.Open(path);
        Assert.Equal("x", held.Record("k", "x"));
        Assert.Equal("x", held.Record("k", "y"));
        Assert.Equal("x", held.Value("k"));
    });

    private static bool HardLink(string target, string link)
    {
        var info = OperatingSystem.IsWindows()
            ? new System.Diagnostics.ProcessStartInfo("cmd", ["/c", "mklink", "/H", link, target])
            : new System.Diagnostics.ProcessStartInfo("ln", [target, link]);
        info.RedirectStandardOutput = true;
        using var run = System.Diagnostics.Process.Start(info)!;
        run.WaitForExit();
        return run.ExitCode == 0;
    }
}
