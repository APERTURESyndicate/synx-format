package synx

import (
	"strings"
	"sync"
	"testing"
	"time"
)

// Every expectation here is what `regex::Regex::new` and `is_match` answer.
func TestPatternDialect(t *testing.T) {
	cases := []struct {
		pattern, value string
		want           bool
	}{
		{`(?i)^abc$`, "ABC", true},
		{`(?i)^k$`, "\u212A", true},
		{`^\p{L}+$`, "жß", true},
		{`^\d\s\w$`, "٣\u00A0é", true},
		{`(?-u)^\w$`, "é", false},
		{`^[a-z&&[^aeiou]]+$`, "bcd", true},
		{`^[a-z--b]$`, "b", false},
		{`^[a~~b]$`, "a", true},
		{`(?x) ^ a \ b $ # tail`, "a b", true},
		{`\b{start}é\b{end}`, "é", true},
		{`(?mR)^a$`, "x\r\na\r\n", true},
		{`^\p{scx=Grek}$`, "\u0342", true},
		{`^\p{age=3.0}$`, "A", true},
		{`^\p{Hyphen}\p{gcb=ZWJ}$`, "-\u200D", true},
		{`[&&]|`, "", true},
		{`a(?:){4000000000}b`, "ab", true},
		{`a(?:){4000000000}b`, "zz", false},
		{`^(?:^){4000000000}a`, "a", true},
		{`^(a|aa)+$`, "aaa", true},
	}
	for _, c := range cases {
		p := compileLinearPattern(c.pattern)
		if p == nil {
			t.Errorf("%q: not compiled", c.pattern)
		} else if got := p.matches(c.value); got != c.want {
			t.Errorf("%q on %q: %v, want %v", c.pattern, c.value, got, c.want)
		}
	}
}

func TestPatternRefused(t *testing.T) {
	for _, pattern := range []string{
		`(`, `)`, `a{`, `{1}`, `(?i)*`, `(?)`, `(?=a)`, `\1`, `\e`, `a{2,1}`, `a{,2}`, `[z-a]`, `[\b]`,
		`(?-u).`, `(?-u)\W`, `(?-u)[^a]`, `(?-u)é|\xFF`, `\p{Nope}`, `\p{Cs}`, `\p{Age}`, `\x{D800}`,
		`(?P<n>a)(?<n>b)`, strings.Repeat("(", 251) + strings.Repeat(")", 251),
	} {
		if compileLinearPattern(pattern) != nil {
			t.Errorf("%q: compiled", pattern)
		}
	}
}

// A long count of one class is a counter, not copies: check its edges.
func TestPatternCountedRun(t *testing.T) {
	a := func(n int) string { return strings.Repeat("a", n) }
	cases := []struct {
		pattern, value string
		want           bool
	}{
		{`^a{40}$`, a(39), false},
		{`^a{40}$`, a(40), true},
		{`^a{40}$`, a(41), false},
		{`^a{35,40}b`, a(34) + "b", false},
		{`^a{35,40}b`, a(40) + "b", true},
		{`^a{35,40}b`, a(41) + "b", false},
		{`a{35,40}b`, a(90) + "b", true},
		{`^a{40,}b`, a(100) + "b", true},
		{`a{40}b`, a(39) + "xab", false},
		{`^x{0,40}y`, "y", true},
		{`^(?:a{33}|a)*$`, a(100), true},
		{`a{33}a{33}$`, a(65), false},
		{`a{33}a{33}$`, a(66), true},
	}
	for _, c := range cases {
		if got := compileLinearPattern(c.pattern).matches(c.value); got != c.want {
			t.Errorf("%q on %d bytes: %v, want %v", c.pattern, len(c.value), got, c.want)
		}
	}
}

// The last count the crate compiles under its 10 MiB limit, and the first it
// refuses.
func TestPatternSizeLimit(t *testing.T) {
	for _, c := range [][2]string{
		{`^\w{209}$`, `^\w{210}$`},
		{`^\pL{244}$`, `^\pL{245}$`},
		{`^.{10485}$`, `^.{10486}$`},
		{`a{327673}`, `a{327674}`},
		{`(?:abc|abd|x){26478}`, `(?:abc|abd|x){26479}`},
	} {
		if compileLinearPattern(c[0]) == nil {
			t.Errorf("%q: not compiled", c[0])
		}
		if compileLinearPattern(c[1]) != nil {
			t.Errorf("%q: compiled", c[1])
		}
	}
}

func TestPatternHostile(t *testing.T) {
	long := strings.Repeat("a", 1<<20) + "!"
	for _, pattern := range []string{`^(a|aa)+$`, `a{1000000}`, `a{300000}b`, `a{100000}b`, `(?:.{1000}){1000}`, `\w{4000000000}`, `^\w{200}$`} {
		start := time.Now()
		compiledPattern(pattern) // nil for the oversized ones
		patternRejects(pattern, long)
		if took := time.Since(start); took > 5*time.Second {
			t.Errorf("%q took %v", pattern, took)
		}
	}
}

func TestPatternCacheConcurrent(t *testing.T) {
	var wg sync.WaitGroup
	for g := 0; g < 8; g++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for i := 0; i < 600; i++ {
				pattern := "^x{" + strings.Repeat("1", 1+i%3) + "}|y" + string(rune('a'+i%26))
				if patternRejects(pattern, "y"+string(rune('a'+i%26))) {
					t.Errorf("%q rejected its own value", pattern)
					return
				}
			}
		}()
	}
	wg.Wait()
}
