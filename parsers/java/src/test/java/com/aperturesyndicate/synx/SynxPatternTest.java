package com.aperturesyndicate.synx;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code [pattern]} in the dialect of the reference's {@code regex} crate, in linear time. */
class SynxPatternTest {
    private static boolean matches(String pattern, String value) {
        SynxPattern p = SynxPattern.compile(pattern);
        assertNotNull(p, pattern);
        return p.matches(value);
    }

    @Test
    void readsTheDialectOfTheCrate() {
        assertTrue(matches("(?i)^abc$", "ABC"));
        assertTrue(matches("^\\p{L}+$", "жé中"));
        assertFalse(matches("^\\p{L}+$", "p{L}"));
        assertTrue(matches("\\d", "٣"));
        assertTrue(matches("^[a-z&&[^aeiou]]+$", "xyz"));
        assertTrue(matches("(?i)^k$", "\u212A"));
        assertTrue(matches("^a++$", "aaa"));
        assertFalse(matches("a$", "a\n"));
        assertTrue(matches("(?x) a \\  b # c", "a b"));
        assertTrue(matches("\\bfoo\\b", "a foo."));
    }

    @Test
    void knowsThePropertiesTheJdkDoesNot() {
        assertTrue(matches("^\\p{age=6.0}+$", "a"));
        assertFalse(matches("\\p{age=6.0}", "\u20BD"));
        assertTrue(matches("\\p{scx=Kana}", "ー"));
        assertTrue(matches("\\p{wb=ALetter}", "a"));
        assertTrue(matches("\\p{gcb=Extend}", "\u0301"));
    }

    @Test
    void refusesWhatTheCrateRefuses() {
        for (String p : new String[] {"(?=a)", "(?<!a)", "(a)\\1", "(?>a)", "\\k<n>", "a{", "a{2,1}", "[z-a]",
                "(?-u)\\W", "\\p{Nope}", "(?<n>a)(?<n>b)", "*a", "(?i)*", "^a{,$", "a{,2}", "\\y"}) {
            assertNull(SynxPattern.compile(p), p);
        }
    }

    @Test
    void drawsTheSizeLimitWhereTheCrateDoes() {
        // Each boundary was read off regex 1.12.3 with its default 10 MiB limit.
        assertNull(SynxPattern.compile("^\\w{300}$"));
        assertNotNull(SynxPattern.compile("^\\w{100}$"));
        assertNull(SynxPattern.compile("a{1000000}"));
        assertNotNull(SynxPattern.compile("(?:[^\\s\\S]){163836}"));
        assertNull(SynxPattern.compile("(?:[^\\s\\S]){163837}"));
    }

    @Test
    void repeatsWhatOnlyMatchesEmptyAtMostOnce() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertFalse(matches("a(?:){4000000000}b", "zz"));
            assertTrue(matches("a(?:){4000000000}b", "ab"));
            assertFalse(matches("^(?:^){4000000000}a", "zz"));
            assertTrue(matches("(?:a{0}){4000000000}", ""));
            assertTrue(matches("(?:(?:a{0})*){4000000000}", ""));
        });
    }

    @Test
    void answersHostileInputsInTime() {
        String a = "a".repeat(1_000_000);
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertFalse(matches("^(a|aa)+$", a + "!"));
            assertFalse(matches("^(.*)(.*)(.*)(.*)(.*)x$", a));
            assertFalse(matches("a{1000}b", a));
            assertTrue(matches("a{1000}b", a + "b"));
            assertNull(SynxPattern.compile("(?:\\w{1000}){1000}"));
            assertNull(SynxPattern.compile("(".repeat(100_000)));
            assertNull(SynxPattern.compile("[".repeat(100_000)));
        });
    }

    @Test
    void documentChecksThePatternWithOneMatcher() {
        SynxOptions o = new SynxOptions();
        Object bad = Synx.parseActive("!active\nname[pattern:(?i)^abc$] xyz\n", o).get("name");
        Object good = Synx.parseActive("!active\nname[pattern:(?i)^abc$] ABC\n", o).get("name");
        assertTrue(bad.toString().contains("CONSTRAINT_ERR"), bad.toString());
        assertEquals("Str[value=ABC]", good.toString());
        assertFalse(SynxEngine.patternRejects("(a+)+$", "b"));
    }
}
