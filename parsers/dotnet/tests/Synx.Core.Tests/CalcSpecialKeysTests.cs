using System.Diagnostics;
using System.Text;
using Synx;
using Xunit;
using Xunit.Abstractions;

namespace Synx.Tests;

public class CalcSpecialKeysTests(ITestOutputHelper output)
{
    [Fact]
    public void Calc_with_thousands_of_keys_that_are_not_words_is_not_quadratic()
    {
        var times = new List<long>();
        foreach (var n in new[] { 2000, 4000, 8000 })
        {
            var sb = new StringBuilder("!active\n");
            for (var i = 0; i < n; i++) sb.Append("a-").Append(i).Append(" 1\n");
            for (var i = 0; i < n; i++) sb.Append('k').Append(i).Append(":calc a-").Append(i).Append(" + 1\n");
            var clock = Stopwatch.StartNew();
            var m = SynxFormat.ParseActive(sb.ToString());
            times.Add(clock.ElapsedMilliseconds);
            Assert.Equal(2L, ((SynxValue.Int)m[$"k{n - 1}"]).Value);
        }
        output.WriteLine(string.Join(" ", times));
        Assert.True(times[2] < 3000, string.Join(" ", times));
    }

    // Looking by the places of the expression answers as trying every key does.
    [Fact]
    public void Many_and_few_special_keys_give_the_same_answer()
    {
        const string keys = "a-1 2\na 3\n1 5\na-1-2 7\nx.y 11\nNaN 13\nb- 17\n";
        var parts = new[] { "a-1", "a", "1", "a-1-2", "x.y", "NaN", "b-", "2", "-", "+", "*", " " };
        var random = new Random(1);
        var exprs = new StringBuilder();
        for (var i = 0; i < 300; i++)
            exprs.Append('k').Append(i).Append(":calc 0 + ")
                .Append(string.Join(" ", Enumerable.Range(0, 1 + random.Next(4)).Select(_ => parts[random.Next(parts.Length)]))).Append('\n');
        var filler = string.Concat(Enumerable.Range(0, 2000).Select(i => $"zz-{i} 1\n"));
        var few = SynxFormat.ParseActive("!active\n" + keys + exprs);
        var many = SynxFormat.ParseActive("!active\n" + keys + filler + exprs);
        for (var i = 0; i < 300; i++)
            Assert.Equal(SynxFormat.ToJson(few[$"k{i}"]), SynxFormat.ToJson(many[$"k{i}"]));
    }
}
