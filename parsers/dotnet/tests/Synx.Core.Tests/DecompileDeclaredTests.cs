using Synx;
using Xunit;

namespace Synx.Tests;

public class DecompileDeclaredTests
{
    private static string RoundTrip(string doc) => SynxFormat.Decompile(SynxFormat.Compile(doc));
    private static Dictionary<string, SynxValue> Map(SynxValue v) => ((SynxValue.Obj)v).Map;

    [Fact]
    public void An_active_document_without_markers_comes_back_whole()
    {
        const string doc = "!active\n!include ./base.synx b\nz {y}\ny {x}\nx {name:b}\n";
        var back = SynxFormat.ParseFull(RoundTrip(doc));
        var inc = Assert.Single(back.Includes);
        Assert.Equal(("./base.synx", "b"), (inc.Path, inc.Alias));
        Assert.Equal(["z", "y", "x"], Map(back.Root).Keys);
    }

    [Fact]
    public void Declarations_come_back()
    {
        const string doc = "!active\nb:secret x\na(int)[max:9] 3\nt:random 90 5 5\n  p 1\n  q 2\n  r 3\ne:join\nl\n  - 'quoted:secret text'\n  - token:secret hunter2\n";
        var back = RoundTrip(doc);
        var expected = SynxFormat.ParseFull(doc);
        var got = SynxFormat.ParseFull(back);
        Assert.Equal(SynxFormat.ToJson(expected.Root), SynxFormat.ToJson(got.Root));
        Assert.Equal(expected.Metadata.Keys.Order(), got.Metadata.Keys.Order());
        foreach (var (path, mm) in expected.Metadata)
            foreach (var (key, meta) in mm)
            {
                Assert.Equal(meta.Markers, got.Metadata[path][key].Markers);
                Assert.Equal(meta.Args, got.Metadata[path][key].Args);
                Assert.Equal(meta.TypeHint, got.Metadata[path][key].TypeHint);
            }
    }

    [Theory]
    [InlineData("a\npw:env HOME", "a")]
    [InlineData("a", "a\n!lock")]
    [InlineData("a", "b\r\nc 1")]
    [InlineData("a b", "c")]
    [InlineData("", "a")]
    [InlineData("a", " b")]
    [InlineData("dir/a.synx", "")]
    public void An_include_line_that_would_not_read_back_is_refused(string path, string alias)
    {
        var parsed = SynxFormat.ParseFull("!active\nk 1\n");
        parsed.Includes.Add(new SynxIncludeDirective { Path = path, Alias = alias });
        var data = SynxBinary.Compile(parsed, false);
        var e = Assert.Throws<InvalidDataException>(() => SynxFormat.Decompile(data));
        Assert.Contains("!include", e.Message);
    }
}
