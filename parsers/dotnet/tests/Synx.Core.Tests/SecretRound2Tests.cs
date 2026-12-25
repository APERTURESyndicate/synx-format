using Synx;
using Xunit;

namespace Synx.Tests;

public class SecretRound2Tests
{
    private static Dictionary<string, SynxValue> Run(string text, string? basePath = null) => SynxFormat.ParseActive(text,
        new SynxOptions { Env = new() { ["V"] = "hunter2" }, BasePath = basePath });

    private static string Json(SynxValue v) => SynxFormat.ToJson(v);
    private static Dictionary<string, SynxValue> Obj(SynxValue v) => ((SynxValue.Obj)v).Map;

    private static void Hidden(string json, params string[] quoted)
    {
        foreach (var q in quoted) Assert.DoesNotContain(q, json);
    }

    [Fact]
    public void A_constraint_by_field_name_and_include_directives_keep_an_included_secret()
    {
        var d = Directory.CreateTempSubdirectory("synx-by-name-").FullName;
        try
        {
            File.WriteAllText(Path.Combine(d, "inc.synx"),
                "!active\n!include deep.synx deep\na\n  port[max:5] 1\nb\n  port 7731\nl\n  - port 7732\n    n(int) 1\nc\n  n hunter2\nd {port:deep}\n");
            File.WriteAllText(Path.Combine(d, "deep.synx"), "!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n");
            var m = Run("!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\nh {d:k}\nplain:include inc.synx\n", d);
            Assert.Contains("'port' value 7731 exceeds max 5", Json(m["plain"]));
            foreach (var key in new[] { "k", "g", "h" }) Hidden(Json(m[key]), "773", "hunter2", "7.7");
            Assert.Equal("CONSTRAINT_ERR: 'port' value [SECRET] exceeds max 5",
                ((SynxValue.Str)Obj(Obj(m["k"])["b"])["port"]).Value);
        }
        finally { Directory.Delete(d, true); }
    }

    [Fact]
    public void A_package_loaded_under_secret_quotes_nothing()
    {
        var d = Directory.CreateTempSubdirectory("synx-pkg-secret-").FullName;
        try
        {
            var src = Path.Combine(d, "synx_packages", "@x", "y", "src");
            Directory.CreateDirectory(src);
            File.WriteAllText(Path.Combine(src, "main.synx"), "!active\npin:calc 12.34.56\n");
            File.WriteAllText(Path.Combine(d, "inc.synx"), "!active\n!use @x/y as p\n");
            var m = Run("!active\nk:secret:include inc.synx\n", d);
            Hidden(Json(m["k"]), "12.34");
        }
        finally { Directory.Delete(d, true); }
    }

    [Theory]
    [InlineData("db(object)")]
    [InlineData("db(string)")]
    [InlineData("db(int)")]
    [InlineData("db(bool)")]
    [InlineData("db(float)")]
    [InlineData("db(nosuch)")]
    [InlineData("db[type:object]")]
    [InlineData("db")]
    public void A_typed_head_without_a_value_hides_its_item_too(string head)
    {
        foreach (var chain in new[] { ":secret", ":secret[required]" })
            Hidden(Json(new SynxValue.Obj(Run($"!active\nl\n  - {head}{chain}\n    pass hunter2\n    in\n      deep hunter2\n"))), "hunter2");
    }

    [Theory]
    [InlineData("id(int):secret 7")]
    [InlineData("id(random:int):secret")]
    [InlineData("id:secret x")]
    [InlineData("id(string):secret x")]
    [InlineData("id:secret:once")]
    public void A_head_with_a_value_hides_that_value_only(string head)
    {
        var d = Directory.CreateTempSubdirectory("synx-head-").FullName;
        try
        {
            var m = Run($"!active\nl\n  - {head}\n    name Ann\n", d);
            Assert.Equal("Ann", ((SynxValue.Str)Obj(((SynxValue.Arr)m["l"]).Items[0])["name"]).Value);
        }
        finally { Directory.Delete(d, true); }
    }

    [Fact]
    public void A_quoted_name_on_a_dash_line_is_hidden()
    {
        var m = Run("!active\none\n  - 'token':secret 'hunter2'\n  - \"token\":secret:default:x \"hunter2\"\n  - 'quoted:secret text'\n  - 'a' is 'b:secret c'\n");
        var json = Json(new SynxValue.Obj(m));
        Hidden(json, "hunter2");
        Assert.Contains("quoted:secret text", json);
        Assert.Contains("a' is 'b:secret c", json);
    }

    [Fact]
    public void A_key_line_under_a_secret_list_is_hidden_where_it_lands()
    {
        const string doc = "!active\ngeo:secret:geo\n  US hunter2\n  DE:env V\n  deep\n    key hunter2\nlist:secret\n  - hunter2\n  after hunter2\n"
                           + "in\n  one:join:secret\n    a[max:3] 7731\n  open 1\nplain:join\n  shown 2\nlast:secret\n  - k hunter2\n    m hunter2\nfree 3\n";
        var m = Run(doc);
        Hidden(Json(new SynxValue.Obj(m)), "hunter2", "7731");
        Assert.Equal("hunter2", Assert.IsType<SynxValue.Secret>(m["DE"]).Value);
        Assert.Equal(1L, ((SynxValue.Int)Obj(m["in"])["open"]).Value);
        Assert.Equal(2L, ((SynxValue.Int)m["shown"]).Value);
        Assert.Equal(3L, ((SynxValue.Int)m["free"]).Value);
        var parsed = SynxFormat.ParseFull(doc);
        Assert.Equal("hunter2", ((SynxValue.Str)Obj(parsed.Root)["US"]).Value);
        Assert.False(parsed.Metadata.ContainsKey("last.#0"));
    }
}
