package synx

import (
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"testing"
)

// Expected strings are synx-core's output for the same document.

func TestInheritFromASecretGroupStaysSecret(t *testing.T) {
	got := activeJSON(t, "!active\nchild:inherit base\nbase:secret\n  p hunter2\n  n 7\nleak:alias child.p\nshown {child.p}\n", "")
	want := `{"base":{"n":"[SECRET]","p":"[SECRET]"},"child":{"n":"[SECRET]","p":"[SECRET]"},"leak":"[SECRET]","shown":"[SECRET]"}`
	if got != want {
		t.Fatalf("got %s", got)
	}
}

func TestSecretIncludeOfNoPathIsMasked(t *testing.T) {
	got := activeJSON(t, "!active\nk:secret:include\n  - hunter2\nn:include:secret 7731\n", "")
	if want := `{"k":["[SECRET]"],"n":"[SECRET]"}`; got != want {
		t.Fatalf("got %s", got)
	}
}

func TestResolutionBudgetStopsAnInheritChain(t *testing.T) {
	var sb strings.Builder
	sb.WriteString("!active\nb0\n  v 0\n")
	for i := 0; i < 2000; i++ {
		n := strconv.Itoa(i)
		sb.WriteString("b" + strconv.Itoa(i+1) + ":inherit b" + n + "\n  w" + n + " 1\n")
	}
	got := activeJSON(t, sb.String(), "")
	if !strings.Contains(got, "LIMIT_ERR: resolution budget exceeded") || len(got) != 4519738 {
		t.Fatalf("%d bytes", len(got))
	}
}

func TestMetadataPathsAreCapped(t *testing.T) {
	var sb strings.Builder
	sb.WriteString("!active\n" + strings.Repeat("k", 1<<20) + "\n")
	for i := 0; i < 100; i++ {
		sb.WriteString("  g" + strconv.Itoa(i) + "\n    v:env X\n")
	}
	if !Parse(sb.String()).Truncated {
		t.Fatal("not truncated")
	}
}

func TestDecompileRefusesARootThatIsNoObject(t *testing.T) {
	bytes, err := Compile(ParseResult{Root: String("!active\nleak:env PATH")}, false)
	if err != nil {
		t.Fatal(err)
	}
	if text, err := DecompileToText(bytes); err == nil {
		t.Fatalf("written as %q", text)
	}
}

func TestStringifyRenamesKeysThatWouldNotReadBack(t *testing.T) {
	o := NewObjectMap()
	o.Set("a\n!active", Int(1))
	o.Set("a b", Int(2))
	o.Set("a:b", Int(3))
	o.Set("__proto__", Int(4))
	o.Set("l", Array([]Value{String("x\n!active"), Object_(objectOf("b c", Int(5)))}))
	text := Stringify(Object_(o))
	r := Parse(text)
	root, _ := AsObject(r.Root)
	if r.Mode != ModeStatic || root.Len() != 5 {
		t.Fatalf("%q", text)
	}
}

func TestOnceLeavesALinkedLockAlone(t *testing.T) {
	for name, link := range map[string]func(string, string) error{"hard": os.Link, "symbolic": os.Symlink} {
		dir, outside := t.TempDir(), filepath.Join(t.TempDir(), "victim")
		if err := os.WriteFile(outside, []byte("token stolen\n"), 0o600); err != nil {
			t.Fatal(err)
		}
		if err := link(outside, filepath.Join(dir, ".synx.lock")); err != nil {
			t.Logf("%s link: %v", name, err)
			continue
		}
		got := activeJSON(t, "!active\ntoken:once\nother:once\n", dir)
		left, _ := os.ReadFile(outside)
		if strings.Contains(got, "stolen") || string(left) != "token stolen\n" {
			t.Fatalf("%s: %s, file %q", name, got, left)
		}
	}
}

// synx-core stops at the same child in each of these.
func TestInheritedSplitIsCharged(t *testing.T) {
	many, semi := strings.Repeat("a,", 50000), strings.Repeat("a;", 50000)
	for name, body := range map[string]string{
		"field":  "  l:split " + many + "\n",
		"group":  "  g\n    l:split " + many + "\n",
		"picked": "  l:random:split\n    - " + many + "\n    - " + many + "\n",
		"chain":  "  l:split:semi:default:" + semi + " x\n",
	} {
		doc := "!active\nbase\n" + body
		for i := 0; i < 30; i++ {
			doc += "c" + strconv.Itoa(i) + ":inherit:base\n  n 1\n"
		}
		r := Parse(doc)
		Resolve(&r, Options{Env: map[string]string{}})
		if got := strings.Count(ToJSON(r.Root), "LIMIT_ERR"); got != 20 {
			t.Errorf("%s: %d of 30 copies refused, want 20", name, got)
		}
	}
}

func TestCustomMarkerSeesTheMask(t *testing.T) {
	var seen []string
	r := Parse("!active\ng:secret\n  k:mine hunter2\n  in\n    n:mine 4242\nown:mine:secret hunter2\nopen:mine plain\n")
	Resolve(&r, Options{Env: map[string]string{}, MarkerFns: map[string]MarkerFn{
		"mine": func(key string, args []string, v Value) Value {
			if _, masked := v.(SecretValue); !masked {
				seen = append(seen, key+"="+valueToString(v))
			}
			return v
		},
	}})
	if got := strings.Join(seen, " "); got != "open=plain" {
		t.Fatalf("a custom marker was given %q in the clear", got)
	}
	want := `{"g":{"in":{"n":"[SECRET]"},"k":"[SECRET]"},"open":"plain","own":"[SECRET]"}`
	if got := ToJSON(r.Root); got != want {
		t.Fatalf("\n got: %s\nwant: %s", got, want)
	}
}

func TestUseDoesNotFollowALinkOutOfTheBase(t *testing.T) {
	outside, dir := t.TempDir(), t.TempDir()
	if err := os.WriteFile(filepath.Join(outside, "main.synx"), []byte("token outside\n"), 0o600); err != nil {
		t.Fatal(err)
	}
	pkg := filepath.Join(dir, "synx_packages", "@x", "y")
	if err := os.MkdirAll(pkg, 0o755); err != nil {
		t.Fatal(err)
	}
	if err := os.Symlink(outside, filepath.Join(pkg, "src")); err != nil {
		t.Skip("no symlinks here:", err)
	}
	const doc = "!active\n!use @x/y as p\nv 1\n"
	if got := activeJSON(t, doc, dir); got != `{"v":1}` {
		t.Fatalf("got %s", got)
	}
	// A packages path the host names is its own responsibility.
	r := Parse(doc)
	Resolve(&r, Options{Env: map[string]string{}, BasePath: dir, PackagesPath: "synx_packages"})
	if got := ToJSON(r.Root); got != `{"p":{"token":"outside"},"v":1}` {
		t.Fatalf("got %s", got)
	}
}
