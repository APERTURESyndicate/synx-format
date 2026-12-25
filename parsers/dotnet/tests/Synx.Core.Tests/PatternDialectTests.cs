using System.Diagnostics;
using Synx;
using Xunit;

namespace Synx.Tests;

/// <summary><c>[pattern:…]</c> reads the dialect of the <c>regex</c> crate, as synx-core does.</summary>
public class PatternDialectTests
{
    private static bool Rejects(string pattern, string value)
    {
        var map = SynxFormat.ParseActive($"!active\nv[pattern:{pattern}] {value}\n");
        return ((SynxValue.Str)map["v"]).Value.StartsWith("CONSTRAINT_ERR", StringComparison.Ordinal);
    }

    [Theory]
    [InlineData("(?i)^abc$", "ABC", "abd")]
    [InlineData("(?i)^k$", "\u212A", "q")]
    [InlineData("^\\p{Greek}+$", "αβγ", "abc")]
    [InlineData("^\\p{scx=Grek}$", "\u0342", "a")]
    [InlineData("^\\p{age=1.1}$", "a", "😀")]
    [InlineData("^[a-z&&[^aeiou]]+$", "xyz", "abc")]
    [InlineData("^.$", "😀", "ab")]
    [InlineData("^\\d+$", "٣", "x")]
    [InlineData("\\<cat\\>", "a cat", "concat")]
    [InlineData("(?x) ^ a b $ # tail", "ab", "a b")]
    [InlineData("^[[:alpha:]]{2}$", "ab", "a1")]
    public void Matches_what_the_crate_matches(string pattern, string good, string bad)
    {
        Assert.False(Rejects(pattern, good));
        Assert.True(Rejects(pattern, bad));
    }

    // A pattern the crate does not compile is not checked.
    [Theory]
    [InlineData("^a{,2}$")]
    [InlineData("a(?=b)")]
    [InlineData("(a)\\1")]
    [InlineData("\\Z")]
    [InlineData("^\\w{300}$")]
    [InlineData("a{1000000}")]
    [InlineData("(?-u)\\W")]
    public void Skips_what_the_crate_refuses(string pattern) => Assert.False(Rejects(pattern, "zz"));

    [Fact]
    public void Checks_a_repeat_that_stays_under_the_size_limit()
    {
        Assert.True(Rejects("^\\w{100}$", "zz"));
        Assert.True(Rejects("a{100000}", "zz"));
    }

    // Long repetitions of one character are stepped together. No commas: the constraint list splits on them.
    [Theory]
    [InlineData("^a{40}$", 40, 39)]
    [InlineData("^a{40}$", 40, 41)]
    [InlineData("^(?:a|b){33}c?$", 33, 34)]
    [InlineData("x*a{33}$", 40, 32)]
    public void Counts_long_repetitions(string pattern, int good, int bad)
    {
        Assert.False(Rejects(pattern, new string('a', good)));
        Assert.True(Rejects(pattern, new string('a', bad)));
    }

    [Fact]
    public void Repeats_of_the_empty_string_are_one_repeat()
    {
        Assert.True(Rejects("a(?:){4000000000}b", "zz"));
        Assert.True(Rejects("^(?:|){4000000000}$", "zz"));
        Assert.True(Rejects("^(?:^){4000000000}a", "zz"));
        Assert.False(Rejects("a(?:){4000000000}b", "ab"));
    }

    [Fact]
    public void Hostile_patterns_and_values_answer_quickly()
    {
        var sw = Stopwatch.StartNew();
        Assert.True(Rejects("^(a|aa)+$", new string('a', 100_000) + "!"));
        Assert.False(Rejects("a{1000000}", new string('a', 100_000)));
        Assert.False(Rejects("(?:.{1000}){36}", "zz"));
        Assert.True(Rejects("(.*)(.*)(.*)(.*)x", new string('a', 100_000)));
        Assert.False(Rejects("a{100000}", new string('a', 200_000)));
        Assert.True(sw.ElapsedMilliseconds < 2000, $"took {sw.ElapsedMilliseconds} ms");
    }
}
