package com.aperturesyndicate.synx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** synx-core's {@code :secret} tests (engine.rs), with its messages. */
class SecretParityTest {

    private static SynxObject run(String doc, Map<String, String> env, Path base) {
        SynxOptions o = new SynxOptions();
        o.env = new HashMap<>(env);
        if (base != null) o.basePath = base.toString();
        return Synx.parseActive(doc, o);
    }

    private static SynxValue secret(String s) { return SynxValue.ofSecret(s); }

    private static SynxValue text(String s) { return SynxValue.ofString(s); }

    private static void hides(String json, String... quoted) {
        for (String q : quoted) assertFalse(json.contains(q), q + " in " + json);
    }

    @Test
    void no_error_quotes_a_secret() {
        Map<String, String> env = Map.of("V", "../hunter2", "F", "hunter2", "N", "12.34.56", "Q", "2 + '", "G", "7 7");
        String doc = """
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
              spam:spam:1:60 hunter2
              deep
                word:env:calc F
            """;
        run(doc, env, null);
        String json = Synx.toJson(run(doc, env, null));
        hides(json, "hunter2", "12.34", "777", "'h'", "'''", "'7'");
        for (String said : List.of(
                "\"up\":\"WATCH_ERR: SECURITY: path traversal detected: '[SECRET]'\"",
                "\"file\":\"WATCH_ERR: file not found: [SECRET]\"",
                "\"number\":\"CALC_ERR: SYNX :calc — invalid number: '[SECRET]'\"",
                "\"word\":\"CALC_ERR: SYNX :calc — unexpected character: '[SECRET]' in expression\"",
                "\"pin\":\"CONSTRAINT_ERR: 'pin' value [SECRET] is below min 1000\"",
                "\"top\":\"CONSTRAINT_ERR: 'top' value [SECRET] exceeds max 1000\"",
                "\"spam\":\"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s\"")) {
            assertTrue(json.contains(said), said + " not in " + json);
        }
        // Nothing is hidden beside the group.
        SynxObject m = run("!active\nx:env:watch F\nn:calc 1.2.3\n", env, null);
        assertEquals(text("WATCH_ERR: file not found: hunter2"), m.get("x"));
        assertEquals(text("CALC_ERR: SYNX :calc — invalid number: '1.2.3'"), m.get("n"));
    }

    @Test
    void no_error_quotes_a_path_under_secret(@TempDir Path d) throws IOException {
        Files.createDirectories(d.resolve("hunter2dir"));
        Files.write(d.resolve("hunter2.bin"), new byte[] { (byte) 0xff, (byte) 0xfe });
        // Everything in a file included under `:secret` is secret, an error of its own included.
        Files.writeString(d.resolve("creds.synx"),
            "!active\nfile:include hunter2\ntext:watch hunter2\npin:calc 12.34.56\ntop[max:10] 7777\n"
            + "in\n  deep:watch hunter2\nmore:include more.synx\n");
        Files.writeString(d.resolve("more.synx"), "!active\npin:calc 12.34.56\n");
        Files.writeString(d.resolve("hunter2loop.synx"), "!active\nx:secret:include hunter2loop.synx\n");
        StringBuilder doc = new StringBuilder("!active\n");
        String[] paths = { "hunter2", "hunter2'", "'hunter2", "it's hunter2", "../hunter2", "/hunter2", "\\hunter2",
            "C:/hunter2", "hunter2dir", "hunter2.bin", "hunter2|x" };
        for (int i = 0; i < paths.length; i++) {
            for (String marker : List.of("include", "import", "watch")) {
                String p = paths[i];
                doc.append("a" + i + marker + ":secret:" + marker + " " + p + "\nb" + i + marker + ":" + marker + ":secret " + p + "\n");
                doc.append("g" + i + marker + ":secret\n  x:" + marker + " " + p + "\n  l\n    - y:" + marker + " " + p + "\n      z 1\n");
            }
        }
        doc.append("db:secret:include creds.synx\nfrom {pin:db} {file:db}\nin:secret\n  db:include creds.synx\nloop:include hunter2loop.synx\n");
        SynxObject m = run(doc.toString(), Map.of(), d);
        hides(Synx.toJson(m), "hunter2", "12.34", "7777");
        assertEquals(text("INCLUDE_ERR: file not found: [SECRET]"), m.get("a0include"));
        assertEquals(text("WATCH_ERR: file not found: [SECRET]"), m.get("a1watch"));
        assertEquals(text("INCLUDE_ERR: SECURITY: path traversal detected: '[SECRET]'"), m.get("a4include"));
        assertEquals(text("WATCH_ERR: SECURITY: rooted paths are not allowed: '[SECRET]'"), m.get("a5watch"));
        assertEquals(text("WATCH_ERR: not a file: [SECRET]"), m.get("a8watch"));
        assertEquals(text("INCLUDE_ERR: file is not valid UTF-8: [SECRET]"), m.get("a9include"));
        assertEquals(text("INCLUDE_ERR: circular include: '[SECRET]'"), m.get("loop").asObject().get("x"));
    }

    @Test
    void constraints_after_secret_do_not_unhide_it() {
        String doc = """
            !active
            a:secret[enum:x] hunter2
            b:secret[required] hunter2
            c:env:secret[min:3, max:9] V
            d:secret(int) 7731
            e:secret[required]:env V
            f:secret[x
              user hunter2
            g:include:secret[required] hunter2
            h:alias a
            i {b} {c}
            j:secretary hunter3
            """;
        SynxObject m = run(doc, Map.of("V", "hunter2"), null);
        hides(Synx.toJson(m), "hunter2", "7731");
        assertEquals(secret("hunter2"), m.get("a"));
        // What follows the space in the brackets is a part of the value.
        assertEquals(SynxValue.ofNull(), m.get("c"));
        assertEquals(secret("hunter2"), m.get("e"));
        assertEquals(secret("hunter2"), m.get("f").asObject().get("user"));
        // Another word is another marker.
        assertEquals(text("hunter3"), m.get("j"));
        // What the parser gives is what it gave.
        assertEquals(text("hunter2"), SynxParser.parse(doc).root.asObject().get("a"));
    }

    @Test
    void a_constraint_by_field_name_does_not_quote_an_included_secret(@TempDir Path d) throws IOException {
        Files.writeString(d.resolve("inc.synx"),
            "!active\n!include deep.synx deep\na\n  port[max:5] 1\nb\n  port 7731\nl\n  - port 7732\n    n(int) 1\nc\n  n hunter2\nd {port:deep}\n");
        Files.writeString(d.resolve("deep.synx"), "!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n");
        String doc = "!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\nh {d:k}\nplain:include inc.synx\n";
        SynxObject m = run(doc, Map.of(), d);
        String plain = Synx.toJson(m.get("plain"));
        assertTrue(plain.contains("'port' value 7731 exceeds max 5"), plain);
        for (String key : List.of("k", "g", "h")) hides(Synx.toJson(m.get(key)), "773", "hunter2", "7.7");
        assertEquals(text("CONSTRAINT_ERR: 'port' value [SECRET] exceeds max 5"), m.get("k").asObject().get("b").asObject().get("port"));
    }

    @Test
    void a_typed_head_without_a_value_hides_its_item_too() {
        for (String head : List.of("db(object)", "db(string)", "db(int)", "db(bool)", "db(float)", "db(nosuch)", "db[type:object]", "db")) {
            for (String chain : List.of(":secret", ":secret[required]")) {
                String doc = "!active\nl\n  - " + head + chain + "\n    pass hunter2\n    in\n      deep hunter2\n";
                hides(Synx.toJson(run(doc, Map.of(), null)), "hunter2");
            }
        }
        // A head with a value of its own hides that value only.
        for (String head : List.of("id(int):secret 7", "id(random:int):secret", "id:secret x", "id(string):secret x", "id:secret:once")) {
            SynxObject m = run("!active\nl\n  - " + head + "\n    name Ann\n", Map.of(), null);
            assertEquals(text("Ann"), m.get("l").asArray().get(0).asObject().get("name"), head);
        }
    }

    @Test
    void include_and_use_under_a_secret_document_resolve_as_secret(@TempDir Path d) throws IOException {
        Files.writeString(d.resolve("deep.synx"), "!active\ny:calc 7.7.3.3\n");
        Files.writeString(d.resolve("inc.synx"), "!active\n!include deep.synx deep\n!use @x/y as p\nv {y:deep}\nw {y:p}\n");
        Path pkg = Files.createDirectories(d.resolve("synx_packages/@x/y/src"));
        Files.writeString(pkg.resolve("main.synx"), "!active\ny:calc 8.8.4.4\n");
        SynxObject m = run("!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\n", Map.of(), d);
        hides(Synx.toJson(m), "7.7", "8.8");
    }

    @Test
    void a_quoted_name_with_secret_on_a_dash_line_is_hidden() {
        SynxObject m = run("!active\nl\n  - 'token':secret 'hunter2'\n  - \"token\":secret:default:x \"hunter2\"\n  - 'a' is 'b:secret c'\n  - 'token'(string):secret 'hunter2'\n  - 'token'[required]:secret 'hunter2'\n", Map.of(), null);
        hides(Synx.toJson(m), "hunter2");
        assertEquals(text("a' is 'b:secret c"), m.get("l").asArray().get(2));
    }

    @Test
    void a_key_line_under_a_secret_list_is_hidden_where_it_lands() {
        String doc = """
            !active
            geo:secret:geo
              US hunter2
              DE:env V
              deep
                key hunter2
            list:secret
              - hunter2
              after hunter2
            in
              one:join:secret
                a[max:3] 7731
              open 1
            plain:join
              shown 2
            last:secret
              - k hunter2
                m hunter2
            free 3
            """;
        SynxObject m = run(doc, Map.of("V", "hunter2"), null);
        hides(Synx.toJson(m), "hunter2", "7731");
        assertEquals(secret("hunter2"), m.get("DE"));
        assertEquals(SynxValue.ofInt(1), m.get("in").asObject().get("open"));
        assertEquals(SynxValue.ofInt(2), m.get("shown"));
        assertEquals(SynxValue.ofInt(3), m.get("free"));
        SynxParseResult parsed = SynxParser.parse(doc);
        assertEquals(text("hunter2"), parsed.root.asObject().get("US"));
        assertFalse(parsed.metadata.containsKey("last.#0"));
    }

    @Test
    void a_secret_on_a_dash_line_is_hidden() {
        String doc = """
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
        SynxObject m = run(doc, Map.of("V", "hunter2"), null);
        hides(Synx.toJson(m), "hunter2");
        List<SynxValue> one = m.get("one").asArray();
        assertEquals(secret("token:secret hunter2"), one.get(0));
        assertEquals(text("plain text"), one.get(1));
        // A text in quotes is a text, and a name with nothing after it hides nothing.
        assertEquals(List.of(text("quoted:secret text"), text("admin:secret"), text("read:org:secret")), one.subList(4, one.size()));
        List<SynxValue> db = m.get("db").asArray();
        assertEquals(secret("hunter2"), db.get(0).asObject().get("from"));
        assertEquals(text("Ann"), db.get(2).asObject().get("name"));
        assertEquals(SynxValue.ofInt(5), db.get(3).asObject().get("age"));
        assertEquals(text("[SECRET],b"), m.get("text"));
        // The tree the parser gives is as it was.
        SynxParseResult parsed = SynxParser.parse(doc);
        assertEquals(text("token:secret hunter2"), parsed.root.asObject().get("one").asArray().get(0));
        // Without `!active` a marker says nothing.
        assertTrue(SynxParser.parse("l\n  - token:secret x\n").metadata.isEmpty());
    }
}
