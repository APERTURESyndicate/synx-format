using System.Text;
using Synx;
using Xunit;

namespace Synx.Tests;

public class LateParityTests
{
    private const string Limit = "LIMIT_ERR: resolution budget exceeded";
    private static readonly string Big = string.Concat(Enumerable.Repeat("x,", 4096));

    [Fact]
    public void Split_of_a_text_copied_by_spam_stops_at_the_budget()
    {
        var sb = new StringBuilder("!active\nbig ").Append(Big).Append('\n');
        for (var i = 0; i < 2000; i++) sb.Append('k').Append(i).Append(":spam:99999:60:split big\n");
        var m = SynxFormat.ParseActive(sb.ToString());
        Assert.Equal(Limit, m["k1999"].AsString());
    }

    [Theory]
    [InlineData("  v:split ")]
    [InlineData("  in\n    v:split:, ")]
    public void Split_of_a_text_copied_by_inherit_stops_at_the_budget(string field)
    {
        var children = string.Concat(Enumerable.Range(0, 1000).Select(i => $"c{i}:inherit base\n  n 1\n"));
        var m = SynxFormat.ParseActive($"!active\nbase\n{field}{Big}\n{children}");
        Assert.IsType<SynxValue.Obj>(m["c0"]);
        Assert.Equal(Limit, m["c999"].AsString());
    }

    [Theory]
    [InlineData("'token'(string):secret 'hunter2'")]
    [InlineData("\"token\"[required]:secret \"hunter2\"")]
    public void A_quoted_name_with_a_type_or_a_constraint_is_hidden(string item)
    {
        var m = SynxFormat.ParseActive($"!active\nl\n  - {item}\n");
        Assert.DoesNotContain("hunter2", SynxFormat.ToJson(m["l"]));
    }

    [Theory]
    [InlineData("marker")]
    [InlineData("type")]
    [InlineData("enum")]
    public void A_declaration_with_a_line_break_is_refused(string place)
    {
        var parsed = SynxFormat.ParseFull("!active\na(int)[min:0]:random 1\n");
        var meta = parsed.Metadata.Values.First().Values.First();
        const string forged = "z 1\nleak:env PW";
        if (place == "marker") meta.Markers[0] = forged;
        else if (place == "type") meta.TypeHint = forged;
        else meta.Constraints!.EnumValues = ["x", forged];
        var data = SynxBinary.Compile(parsed, false);
        var e = Assert.Throws<InvalidDataException>(() => SynxFormat.Decompile(data));
        Assert.Equal("a declaration of this .synxb file has no text form", e.Message);
    }

    [Fact]
    public void Inside_a_list_item_an_empty_list_adds_no_dash()
    {
        const string doc = "!active\nl\n  - a 1\n    b\n- _\n    c 2\n  - 5\n";
        var text = SynxFormat.Decompile(SynxFormat.Compile(doc));
        Assert.DoesNotContain("- _", text);
    }
}
