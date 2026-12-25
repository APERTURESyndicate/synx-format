using Synx;
using Xunit;

namespace Synx.Tests;

/// <summary>synx-core's tests of what <c>:secret</c> keeps out of the output, ported.</summary>
public class SecretParityTests
{
    private static Dictionary<string, SynxValue> Run(string text, Dictionary<string, string>? env = null, string? basePath = null) =>
        SynxFormat.ParseActive(text, new SynxOptions { Env = env ?? [], BasePath = basePath });

    private static SynxValue Secret(string s) => new SynxValue.Secret(s);
    private static string Text(SynxValue v) => ((SynxValue.Str)v).Value;
    private static Dictionary<string, SynxValue> Obj(SynxValue v) => ((SynxValue.Obj)v).Map;
    private static List<SynxValue> Arr(SynxValue v) => ((SynxValue.Arr)v).Items;
    private static string Plain(SynxValue v) => Assert.IsType<SynxValue.Secret>(v).Value;

    [Fact]
    public void No_error_quotes_a_secret()
    {
        var env = new Dictionary<string, string> { ["V"] = "../hunter2", ["F"] = "hunter2", ["N"] = "12.34.56", ["Q"] = "2 + '", ["G"] = "7 7" };
        const string doc = """
            !active
            up:secret:env:watch V
            file:secret:env:watch F
            number:secret:env:calc N
            word:secret:env:calc F
            quote:secret:env:calc Q
            two:secret:env:calc G
            group:secret
              file:env:watch F
              word:env:calc F
              sum:calc 12.34.56
              pin[min:1000] 777
              top[max:1000] 7777
              spam382:spam:1:60 hunter2
              deep
                word:env:calc F

            """;
        Run(doc, env);
        var json = SynxFormat.ToJson(Run(doc, env));
        foreach (var quoted in new[] { "hunter2", "12.34", "777", "'h'", "'''", "'7'" })
            Assert.DoesNotContain(quoted, json);
        foreach (var said in new[]
                 {
                     "\"up\":\"WATCH_ERR: SECURITY: path traversal detected: '[SECRET]'\"",
                     "\"file\":\"WATCH_ERR: file not found: [SECRET]\"",
                     "\"number\":\"CALC_ERR: SYNX :calc — invalid number: '[SECRET]'\"",
                     "\"word\":\"CALC_ERR: SYNX :calc — unexpected character: '[SECRET]' in expression\"",
                     "\"pin\":\"CONSTRAINT_ERR: 'pin' value [SECRET] is below min 1000\"",
                     "\"top\":\"CONSTRAINT_ERR: 'top' value [SECRET] exceeds max 1000\"",
                     "\"spam382\":\"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s\"",
                 })
            Assert.Contains(said, json);

        // Nothing is hidden beside the group.
        var m = Run("!active\nx:env:watch F\nn:calc 1.2.3\n", env);
        Assert.Equal("WATCH_ERR: file not found: hunter2", Text(m["x"]));
        Assert.Equal("CALC_ERR: SYNX :calc — invalid number: '1.2.3'", Text(m["n"]));
    }

    [Fact]
    public void No_error_quotes_a_path_under_secret()
    {
        var d = Directory.CreateTempSubdirectory("synx-secret-path-").FullName;
        try
        {
            Directory.CreateDirectory(Path.Combine(d, "hunter2dir"));
            File.WriteAllBytes(Path.Combine(d, "hunter2.bin"), [0xff, 0xfe]);
            // Everything in a file included under `:secret` is secret, an error of its own included.
            File.WriteAllText(Path.Combine(d, "creds.synx"),
                "!active\nfile:include hunter2\ntext:watch hunter2\npin:calc 12.34.56\ntop[max:10] 7777\nin\n  deep:watch hunter2\nmore:include more.synx\n");
            File.WriteAllText(Path.Combine(d, "more.synx"), "!active\npin:calc 12.34.56\n");
            File.WriteAllText(Path.Combine(d, "hunter2loop.synx"), "!active\nx:secret:include hunter2loop.synx\n");
            var doc = new System.Text.StringBuilder("!active\n");
            string[] paths = ["hunter2", "hunter2'", "'hunter2", "it's hunter2", "../hunter2", "/hunter2", "\\hunter2", "C:/hunter2", "hunter2dir", "hunter2.bin", "hunter2|x"];
            for (var i = 0; i < paths.Length; i++)
                foreach (var marker in new[] { "include", "import", "watch" })
                {
                    var path = paths[i];
                    doc.Append($"a{i}{marker}:secret:{marker} {path}\nb{i}{marker}:{marker}:secret {path}\n");
                    doc.Append($"g{i}{marker}:secret\n  x:{marker} {path}\n  l\n    - y:{marker} {path}\n      z 1\n");
                }
            doc.Append("db:secret:include creds.synx\nfrom {pin:db} {file:db}\nin:secret\n  db:include creds.synx\nloop:include hunter2loop.synx\n");
            var m = Run(doc.ToString(), basePath: d);
            var json = SynxFormat.ToJson(m);
            foreach (var quoted in new[] { "hunter2", "12.34", "7777" })
                Assert.DoesNotContain(quoted, json);
            Assert.Equal("INCLUDE_ERR: file not found: [SECRET]", Text(m["a0include"]));
            Assert.Equal("WATCH_ERR: file not found: [SECRET]", Text(m["a1watch"]));
            Assert.Equal("INCLUDE_ERR: SECURITY: path traversal detected: '[SECRET]'", Text(m["a4include"]));
            Assert.Equal("WATCH_ERR: SECURITY: rooted paths are not allowed: '[SECRET]'", Text(m["a5watch"]));
            Assert.Equal("WATCH_ERR: not a file: [SECRET]", Text(m["a8watch"]));
            Assert.Equal("INCLUDE_ERR: file is not valid UTF-8: [SECRET]", Text(m["a9include"]));
            Assert.Equal("INCLUDE_ERR: circular include: '[SECRET]'", Text(Obj(m["loop"])["x"]));
        }
        finally { Directory.Delete(d, true); }
    }

    [Fact]
    public void Constraints_after_secret_do_not_unhide_it()
    {
        const string doc = "!active\na:secret[enum:x] hunter2\nb:secret[required] hunter2\nc:env:secret[min:3, max:9] V\nd:secret(int) 7731\ne:secret[required]:env V\n"
                           + "f:secret[x\n  user hunter2\ng:include:secret[required] hunter2\nh:alias a\ni {b} {c}\nj:secretary hunter3\n";
        var m = Run(doc, new() { ["V"] = "hunter2" });
        var json = SynxFormat.ToJson(m);
        Assert.DoesNotContain("hunter2", json);
        Assert.DoesNotContain("7731", json);
        Assert.Equal("hunter2", Plain(m["a"]));
        // What follows the space in the brackets is a part of the value.
        Assert.IsType<SynxValue.Null>(m["c"]);
        Assert.Equal("hunter2", Plain(m["e"]));
        Assert.Equal("hunter2", Plain(Obj(m["f"])["user"]));
        // Another word is another marker.
        Assert.Equal("hunter3", Text(m["j"]));
        // What the parser gives is what it gave.
        Assert.Equal("hunter2", Text(SynxFormat.Parse(doc)["a"]));
    }

    [Fact]
    public void A_secret_on_a_dash_line_is_hidden()
    {
        const string doc = """
            !active
            one
              - token:secret hunter2
              - plain text
              - token:secret:default:hunter2
              - token:secret[required] hunter2
              - 'quoted:secret text'
              - admin:secret
              - read:org:secret
            in
              many
                - token:env:secret hunter2
            db
              - db:secret
                pass hunter2
                from:env V
                deep
                  key hunter2
                list
                  - hunter2
              - db:secret[required]
                pass hunter2
              - id:secret:default:7
                name Ann
              - name Bob
                db:secret
                age 5
            copy:alias one
            text:join
              - token:secret hunter2
              - b

            """;
        var m = Run(doc, new() { ["V"] = "hunter2" });
        Assert.DoesNotContain("hunter2", SynxFormat.ToJson(m));
        var one = Arr(m["one"]);
        Assert.Equal("token:secret hunter2", Plain(one[0]));
        Assert.Equal("plain text", Text(one[1]));
        // A text in quotes is a text, and a name with nothing after it hides nothing.
        Assert.Equal(["quoted:secret text", "admin:secret", "read:org:secret"], one.Skip(4).Select(Text));
        var db = Arr(m["db"]);
        Assert.Equal("hunter2", Plain(Obj(db[0])["from"]));
        Assert.Equal("Ann", Text(Obj(db[2])["name"]));
        Assert.Equal(5L, ((SynxValue.Int)Obj(db[3])["age"]).Value);
        Assert.Equal("[SECRET],b", Text(m["text"]));

        // The tree the parser gives is as it was, and so is its text.
        var parsed = SynxFormat.ParseFull(doc);
        Assert.Equal("token:secret hunter2", Text(Arr(Obj(parsed.Root)["one"])[0]));
        var back = SynxFormat.Decompile(SynxFormat.Compile(doc));
        Assert.Equal(SynxFormat.ToJson(parsed.Root), SynxFormat.ToJson(SynxFormat.ParseFull(back).Root));
        const string quoted = "!active\nl\n  - 'quoted:secret text'\n  - \"quoted:secret it's\"\n";
        back = SynxFormat.Decompile(SynxFormat.Compile(quoted));
        Assert.Equal(SynxFormat.ToJson(Run(quoted)), SynxFormat.ToJson(Run(back)));
        // Without `!active` a marker says nothing.
        Assert.Empty(SynxFormat.ParseFull("l\n  - token:secret x\n").Metadata);
    }
}
