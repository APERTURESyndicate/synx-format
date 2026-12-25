package com.aperturesyndicate.synx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Expected strings are synx-core's output for the same document. */
class Release382Test {

    private static SynxOptions options(Path base) {
        SynxOptions o = new SynxOptions();
        o.env = new HashMap<>();
        if (base != null) o.basePath = base.toString();
        return o;
    }

    private static String resolved(String src, Path base) {
        return Synx.toJson(Synx.parseFullActive(src, options(base)).root);
    }

    private static String resolved(String src) { return resolved(src, null); }

    @Test
    void inherit_from_a_secret_group_stays_secret() {
        assertEquals("{\"base\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},\"child\":{\"n\":\"[SECRET]\",\"p\":\"[SECRET]\"},"
                + "\"leak\":\"[SECRET]\",\"shown\":\"[SECRET]\"}",
            resolved("!active\nchild:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n"));
    }

    @Test
    void secret_include_of_no_path_is_masked() {
        assertEquals("{\"k\":[\"[SECRET]\"],\"n\":\"[SECRET]\"}",
            resolved("!active\nk:secret:include\n  - hunter2\nn:include:secret 7731\n"));
    }

    @Test
    void spam_error_does_not_show_a_secret() {
        String src = "!active\nk:secret:spam:1:60 hunter2-spam\n";
        resolved(src);
        String second = resolved(src);
        assertTrue(second.contains("SPAM_ERR: '[SECRET]'") && !second.contains("hunter2"), second);
    }

    @Test
    void resolution_budget_stops_an_inherit_chain() {
        StringBuilder sb = new StringBuilder("!active\nb0\n  v 0\n");
        for (int i = 0; i < 2000; i++) {
            sb.append('b').append(i + 1).append(":inherit b").append(i).append("\n  w").append(i).append(" 1\n");
        }
        String got = resolved(sb.toString());
        assertTrue(got.contains("LIMIT_ERR: resolution budget exceeded"));
        assertEquals(4519738, got.length());
    }

    @Test
    void resolution_budget_covers_interpolation_and_copies() {
        StringBuilder sb = new StringBuilder("!active\nbig ").append("x".repeat(1 << 20)).append('\n');
        for (int i = 0; i < 80; i++) sb.append('t').append(i).append(" {big}\n");
        sb.append("late:alias big\n");
        SynxObject root = Synx.parseActive(sb.toString(), options(null));
        assertEquals("LIMIT_ERR: resolution budget exceeded", root.get("t79").asString());
    }

    @Test
    void copies_of_a_variable_stop_at_the_budget() {
        String big = "x,".repeat(4096);
        for (String chain : List.of(":env", ":env:split", ":ref:split", ":alias:split", ":spam:99999:60:split")) {
            String of = chain.startsWith(":env") ? "V" : "big";
            StringBuilder sb = new StringBuilder("!active\nbig ").append(big).append('\n');
            for (int i = 0; i < 1990; i++) sb.append('k').append(i).append(chain).append(' ').append(of).append('\n');
            // 1990 copies of 8 KB are under the budget; four variables' worth of 9 KB are over it.
            SynxOptions o = options(null);
            o.env.put("V", chain.equals(":env") ? "x".repeat(40_000) : big);
            SynxObject m = Synx.parseActive(sb.toString(), o);
            assertNotEquals("LIMIT_ERR: resolution budget exceeded", m.get("k0").asString(), chain);
            assertEquals("LIMIT_ERR: resolution budget exceeded", m.get("k1989").asString(), chain);
        }
        // A text of the document itself is split whatever its size.
        SynxObject own = Synx.parseActive("!active\nk:split " + "x,".repeat(700_000) + "\n", options(null));
        assertEquals(700_000, own.get("k").asArray().size());
    }

    @Test
    void calc_beside_thousands_of_keys_that_are_not_words_is_not_quadratic() {
        StringBuilder sb = new StringBuilder("!active\n");
        for (int i = 0; i < 30_000; i++) sb.append("a-").append(i).append(" 1\n");
        for (int i = 0; i < 30_000; i++) sb.append('c').append(i).append(":calc a-7 + 2\n");
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(20), () ->
            assertEquals(3, Synx.parseActive(sb.toString(), options(null)).get("c29999").asInt()));
    }

    @Test
    void metadata_paths_are_capped() {
        StringBuilder sb = new StringBuilder("!active\n").append("k".repeat(1 << 20)).append('\n');
        for (int i = 0; i < 100; i++) sb.append("  g").append(i).append("\n    v:env X\n");
        assertTrue(SynxParser.parse(sb.toString()).truncated);
    }

    @Test
    void decompile_refuses_a_root_that_is_no_object() {
        SynxParseResult r = new SynxParseResult();
        r.root = SynxValue.ofString("!active\nleak:env PATH");
        var text = Synx.decompile(SynxBinary.compile(r, false).value);
        assertFalse(text.ok, () -> "written as " + text.value);
    }

    @Test
    void decompiled_resolved_file_is_static() {
        var text = Synx.decompile(Synx.compile("!active\nv:default:x\n", true).value);
        assertFalse(text.value.contains("!active"), text.value);
    }

    @Test
    void an_include_line_that_would_not_read_back_is_refused() {
        for (String[] ok : new String[][] { { "./a.synx", "a" }, { "./a.synx", "a b" }, { "./.synx", "" } }) {
            var text = decompiled(ok[0], ok[1]);
            assertTrue(text.ok, text.error);
            assertEquals(List.of(new SynxIncludeDirective(ok[0], ok[1])), SynxParser.parse(text.value).includes, text.value);
        }
        for (String[] bad : new String[][] { { "a\npw:env HOME", "a" }, { "a", "a\n!lock" }, { "a", "b\r\nc 1" },
                { "a b", "c" }, { "", "a" }, { "a", " b" }, { "dir/a.synx", "" } }) {
            var text = decompiled(bad[0], bad[1]);
            assertFalse(text.ok, () -> "written as " + text.value);
            assertTrue(text.error.contains("!include"), text.error);
        }
    }

    private static SynxBinary.Outcome<String> decompiled(String path, String alias) {
        SynxParseResult r = SynxParser.parse("!active\nk:default:x 1\n");
        r.includes = List.of(new SynxIncludeDirective(path, alias));
        return Synx.decompile(SynxBinary.compile(r, false).value);
    }

    @Test
    void an_active_document_without_markers_comes_back_whole() {
        String doc = "!active\n!include ./base.synx b\nz {y}\ny {x}\nx {name:b}\n";
        SynxParseResult parsed = SynxParser.parse(doc);
        SynxParseResult back = SynxBinary.decompile(SynxBinary.compile(parsed, false).value).value;
        assertEquals(parsed.includes, back.includes);
        assertEquals(List.of("z", "y", "x"), back.root.asObject().keys());
        String text = Synx.decompile(Synx.compile(doc, false).value).value;
        assertEquals(parsed.includes, SynxParser.parse(text).includes, text);
        assertEquals(List.of("z", "y", "x"), SynxParser.parse(text).root.asObject().keys(), text);
        // Nothing to resolve, nothing to keep: the bytes are what they were.
        byte[] plain = Synx.compile("!include ./base.synx b\nz 1\na 2\n", false).value;
        assertEquals(0, plain[6]);
        assertEquals(List.of("a", "z"), SynxBinary.decompile(plain).value.root.asObject().keys());
    }

    @Test
    void stringify_renames_keys_that_would_not_read_back() {
        SynxObject item = new SynxObject();
        item.set("b c", SynxValue.ofInt(5));
        item.set("d", SynxValue.ofString("//x"));
        SynxObject o = new SynxObject();
        o.set("a\n!active", SynxValue.ofInt(1));
        o.set("a b", SynxValue.ofInt(2));
        o.set("a:b", SynxValue.ofInt(3));
        o.set("__proto__", SynxValue.ofInt(4));
        o.set("l", SynxValue.ofArray(List.of(SynxValue.ofString("x\n!active"), SynxValue.ofObject(item))));
        String text = Synx.stringify(o);
        SynxParseResult r = SynxParser.parse(text);
        assertEquals(SynxMode.STATIC, r.mode, text);
        assertEquals(5, r.root.asObject().size(), text);
        assertEquals("{\"b_c\":5,\"d\":\"//x\"}", Synx.toJson(r.root.asObject().get("l").asArray().get(1)), text);
    }

    @Test
    void once_leaves_a_hard_linked_lock_alone(@TempDir Path dir, @TempDir Path outside) throws IOException {
        Path victim = Files.writeString(outside.resolve("victim"), "token stolen\n");
        Files.createLink(dir.resolve(".synx.lock"), victim);
        assertOnceAvoids(dir, victim);
    }

    @Test
    void once_leaves_a_symlinked_lock_alone(@TempDir Path dir, @TempDir Path outside) throws IOException {
        Path victim = Files.writeString(outside.resolve("victim"), "token stolen\n");
        try {
            Files.createSymbolicLink(dir.resolve(".synx.lock"), victim);
        } catch (IOException | UnsupportedOperationException e) {
            assumeTrue(false, "no symlinks here: " + e);
        }
        assertOnceAvoids(dir, victim);
    }

    // A path fsutil cannot open leaves the number of names unknown.
    @Test
    void once_leaves_a_lock_it_cannot_count_alone(@TempDir Path dir, @TempDir Path outside) throws IOException {
        Path deep = dir;
        while (deep.toString().length() < 475) deep = deep.resolve("d".repeat(40));
        Files.createDirectories(deep);
        Path victim = Files.writeString(outside.resolve("victim"), "token stolen\n");
        Files.createLink(deep.resolve(".synx.lock"), victim);
        assertOnceAvoids(deep, victim);
    }

    private static void assertOnceAvoids(Path dir, Path victim) throws IOException {
        String got = resolved("!active\ntoken:once\nother:once\n", dir);
        assertFalse(got.contains("stolen"), got);
        assertEquals("token stolen\n", Files.readString(victim));
    }

    @Test
    void once_still_persists_in_an_ordinary_lock(@TempDir Path dir) {
        String first = resolved("!active\ntoken:once\n", dir);
        assertEquals(first, resolved("!active\ntoken:once\n", dir));
    }

    @Test
    void once_examines_a_lock_once_per_resolve(@TempDir Path dir) throws IOException {
        StringBuilder sb = new StringBuilder("!active\n");
        for (int i = 0; i < 50; i++) sb.append('k').append(i).append(":once\n");
        Files.writeString(dir.resolve(".synx.lock"), "k0 kept\n");
        for (int run = 1; run <= 2; run++) {
            int before = SynxLock.checks.get();
            assertTrue(resolved(sb.toString(), dir).contains("kept"));
            // One look to read, one more at the opening that writes; none when nothing is new.
            assertEquals(run == 1 ? 2 : 1, SynxLock.checks.get() - before, "resolve " + run);
        }
    }

    @Test
    void once_appends_to_a_lock_and_leaves_its_lines_alone(@TempDir Path dir) throws IOException {
        Path lock = Files.writeString(dir.resolve(".synx.lock"), "a one\r\nb two");
        SynxObject m = Synx.parseActive("!active\na:once\nb:once\nc:once\n", options(dir));
        assertEquals("one", m.get("a").asString());
        assertEquals("two", m.get("b").asString());
        assertEquals("a one\r\nb two\nc " + m.get("c").asString() + "\n", Files.readString(lock));
    }

    /** synx-core stops at the same child in each of these. */
    @Test
    void inherited_split_is_charged() {
        String many = "a,".repeat(50000), semi = "a;".repeat(50000);
        for (String body : new String[] {
            "  l:split " + many + "\n",
            "  g\n    l:split " + many + "\n",
            "  l:random:split\n    - " + many + "\n    - " + many + "\n",
            "  l:split:semi:default:" + semi + " x\n",
        }) {
            StringBuilder doc = new StringBuilder("!active\nbase\n").append(body);
            for (int i = 0; i < 30; i++) doc.append("c").append(i).append(":inherit:base\n  n 1\n");
            SynxOptions o = new SynxOptions();
            o.env = new java.util.HashMap<>();
            String json = Synx.toJson(Synx.parseFullActive(doc.toString(), o).root);
            assertEquals(20, json.split("LIMIT_ERR", -1).length - 1, body.substring(0, 12));
        }
    }

    @Test
    void custom_marker_sees_the_mask() {
        SynxOptions o = new SynxOptions();
        o.env = new java.util.HashMap<>();
        java.util.List<String> seen = new java.util.ArrayList<>();
        o.markerFns.put("mine", (key, args, v) -> {
            if (!(v instanceof SynxValue.Secret)) seen.add(key + "=" + Synx.toJson(v));
            return v;
        });
        String doc = "!active\ng:secret\n  k:mine hunter2\n  in\n    n:mine 4242\nown:mine:secret hunter2\nopen:mine plain\n";
        assertEquals("{\"g\":{\"in\":{\"n\":\"[SECRET]\"},\"k\":\"[SECRET]\"},\"open\":\"plain\",\"own\":\"[SECRET]\"}",
            Synx.toJson(Synx.parseFullActive(doc, o).root));
        assertEquals(java.util.List.of("open=\"plain\""), seen);
    }

    @Test
    void use_does_not_follow_a_link_out_of_the_base(@TempDir Path dir, @TempDir Path outside) throws Exception {
        Files.writeString(outside.resolve("main.synx"), "token outside\n");
        Path pkg = Files.createDirectories(dir.resolve("synx_packages").resolve("@x").resolve("y"));
        link(pkg.resolve("src"), outside);
        String doc = "!active\n!use @x/y as p\nv 1\n";
        assertEquals("{\"v\":1}", resolved(doc, dir));
        // A packages path the host names is its own responsibility.
        SynxOptions o = options(dir);
        o.packagesPath = "synx_packages";
        assertEquals("{\"p\":{\"token\":\"outside\"},\"v\":1}", Synx.toJson(Synx.parseFullActive(doc, o).root));
    }

    /** A directory link: a junction on Windows, where symlinks need a privilege. */
    private static void link(Path at, Path target) throws Exception {
        if (System.getProperty("os.name").startsWith("Windows")) {
            Process p = new ProcessBuilder("cmd", "/c", "mklink", "/J", at.toString(), target.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            assertEquals(0, p.waitFor());
        } else {
            Files.createSymbolicLink(at, target);
        }
    }
}
