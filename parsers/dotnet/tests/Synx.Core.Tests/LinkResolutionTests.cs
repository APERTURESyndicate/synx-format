using System.Diagnostics;
using Synx;
using Xunit;

namespace Synx.Tests;

/// <summary>A link whose target runs through another link: the jail must see where it really ends.</summary>
public class LinkResolutionTests
{
    [Theory]
    [InlineData("!active\nk:include a/secret.synx\n")]
    [InlineData("!active\nk:watch a/secret.synx\n")]
    [InlineData("!active\n!use @x/y as k\n")]
    public void A_link_through_a_link_does_not_leave_the_base(string doc)
    {
        var outside = Directory.CreateTempSubdirectory("synx-outside-").FullName;
        var dir = Directory.CreateTempSubdirectory("synx-base-").FullName;
        var links = new List<string>();
        try
        {
            Directory.CreateDirectory(Path.Combine(outside, "x"));
            File.WriteAllText(Path.Combine(outside, "x", "secret.synx"), "token outside\n");
            File.WriteAllText(Path.Combine(outside, "x", "main.synx"), "token outside\n");
            void Link(string target, string link)
            {
                Release382Tests.DirectoryLink(target, link);
                links.Add(link);
            }
            Link(outside, Path.Combine(dir, "b"));
            Link(Path.Combine(dir, "b", "x"), Path.Combine(dir, "a"));
            Directory.CreateDirectory(Path.Combine(dir, "synx_packages", "@x", "y"));
            Link(Path.Combine(dir, "a"), Path.Combine(dir, "synx_packages", "@x", "y", "src"));
            var got = SynxFormat.ToJson(SynxFormat.ParseActive(doc, new SynxOptions { BasePath = dir }));
            Assert.DoesNotContain("outside", got);
        }
        finally
        {
            for (var i = links.Count - 1; i >= 0; i--) Directory.Delete(links[i]);
            Directory.Delete(dir, true);
            Directory.Delete(outside, true);
        }
    }

    [Theory]
    // a -> b/x, b -> out of the base: b is found inside a's target.
    [InlineData("base/a/f", "outside/x/f")]
    [InlineData("base/abs/f", "outside/x/f")]
    [InlineData("base/up/f", "outside/f")]
    [InlineData("base/plain/./f", "base/plain/f")]
    public void Resolution_restarts_on_the_target_of_every_link(string path, string real)
    {
        var root = Path.GetPathRoot(Path.GetTempPath())!;
        string At(string p) => Path.Combine(root, p.Replace('/', Path.DirectorySeparatorChar));
        var links = new Dictionary<string, string>
        {
            [At("base/a")] = "b/x".Replace('/', Path.DirectorySeparatorChar),
            [At("base/b")] = At("outside"),
            [At("base/abs")] = At("base/a"),
            [At("base/up")] = "b/x/..".Replace('/', Path.DirectorySeparatorChar),
        };
        Assert.Equal(At(real), SynxLinks.Resolve(At("base") + path[4..].Replace('/', Path.DirectorySeparatorChar),
            p => links.GetValueOrDefault(p)));
    }

    [Fact]
    public void A_loop_of_links_is_refused()
    {
        var root = Path.GetPathRoot(Path.GetTempPath())!;
        var loop = Path.Combine(root, "loop");
        Assert.Throws<InvalidOperationException>(() => SynxLinks.Resolve(loop, p => p == loop ? loop : null));
    }

    /// <summary>Relative targets exist only as symbolic links, which Windows keeps from unprivileged processes.</summary>
    private sealed class UnixFactAttribute : FactAttribute
    {
        public UnixFactAttribute()
        {
            if (OperatingSystem.IsWindows()) Skip = "needs symbolic links";
        }
    }

    [UnixFact]
    public void A_relative_link_through_a_link_does_not_leave_the_base()
    {
        var outside = Directory.CreateTempSubdirectory("synx-outside-").FullName;
        var dir = Directory.CreateTempSubdirectory("synx-base-").FullName;
        try
        {
            Directory.CreateDirectory(Path.Combine(outside, "x"));
            File.WriteAllText(Path.Combine(outside, "x", "secret.synx"), "token outside\n");
            Directory.CreateSymbolicLink(Path.Combine(dir, "b"), outside);
            Directory.CreateSymbolicLink(Path.Combine(dir, "a"), "b/x");
            var got = SynxFormat.ToJson(SynxFormat.ParseActive("!active\nk:include a/secret.synx\n",
                new SynxOptions { BasePath = dir }));
            Assert.Equal("{\"k\":\"INCLUDE_ERR: SECURITY: path escapes base directory: 'a/secret.synx'\"}", got);
        }
        finally
        {
            Directory.Delete(dir, true);
            Directory.Delete(outside, true);
        }
    }
}
