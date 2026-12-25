using System.Text;
using Synx;
using Xunit;

namespace Synx.Tests;

public class CopyBudgetTests
{
    private const string Limit = "LIMIT_ERR: resolution budget exceeded";

    private static Dictionary<string, SynxValue> Run(string doc, string v) =>
        SynxFormat.ParseActive(doc, new SynxOptions { Env = new() { ["V"] = v } });

    private static string Doc(string chain, string of)
    {
        var sb = new StringBuilder("!active\nbig ").Append(string.Concat(Enumerable.Repeat("x,", 4096))).Append('\n');
        for (var i = 0; i < 2000; i++) sb.Append('k').Append(i).Append(chain).Append(' ').Append(of).Append('\n');
        return sb.ToString();
    }

    // Each byte of a copied text becomes a value of its own in `:split`.
    [Theory]
    [InlineData(":env:split", "V")]
    [InlineData(":ref:split", "big")]
    [InlineData(":alias:split", "big")]
    public void Split_of_a_copied_text_stops_at_the_budget(string chain, string of)
    {
        var m = Run(Doc(chain, of), string.Concat(Enumerable.Repeat("x,", 4096)));
        Assert.IsType<SynxValue.Arr>(m["k0"]);
        Assert.Equal(Limit, m["k1999"].AsString());
    }

    [Fact]
    public void Copies_of_a_variable_stop_at_the_budget()
    {
        // 2000 copies of 40 KB are past 64 MiB.
        var m = Run(Doc(":env", "V"), new string('v', 40_000));
        Assert.NotEqual(Limit, m["k0"].AsString());
        Assert.Equal(Limit, m["k1999"].AsString());
        Assert.Equal(8080L, ((SynxValue.Int)Run(Doc(":env", "V"), "8080")["k1999"]).Value);
    }

    [Fact]
    public void A_text_of_the_document_is_split_whatever_its_size()
    {
        var m = Run("!active\nk:split " + string.Concat(Enumerable.Repeat("x,", 700_000)) + "\n", "");
        Assert.Equal(700_000, ((SynxValue.Arr)m["k"]).Items.Count);
    }
}
