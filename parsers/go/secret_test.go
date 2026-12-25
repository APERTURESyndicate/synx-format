package synx

// The fixtures and the expected texts are those of synx-core's engine.rs.

import (
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"testing"
)

func secretRun(doc, dir string, env map[string]string) (*Object, string) {
	if env == nil {
		env = map[string]string{}
	}
	m := ParseActive(doc, Options{Env: env, BasePath: dir})
	return m, ToJSON(Object_(m))
}

func noneOf(t *testing.T, json string, words ...string) {
	t.Helper()
	for _, w := range words {
		if strings.Contains(json, w) {
			t.Errorf("%q in %s", w, json)
		}
	}
}

func says(t *testing.T, json string, parts ...string) {
	t.Helper()
	for _, p := range parts {
		if !strings.Contains(json, p) {
			t.Errorf("%s not in %s", p, json)
		}
	}
}

func writeFixtures(t *testing.T, dir string, files map[string]string) {
	t.Helper()
	for name, text := range files {
		full := filepath.Join(dir, name)
		if err := os.MkdirAll(filepath.Dir(full), 0o755); err != nil {
			t.Fatal(err)
		}
		if err := os.WriteFile(full, []byte(text), 0o600); err != nil {
			t.Fatal(err)
		}
	}
}

func TestNoErrorQuotesASecret(t *testing.T) {
	env := map[string]string{"V": "../hunter2", "F": "hunter2", "N": "12.34.56", "Q": "2 + '", "G": "7 7"}
	doc := `!active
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
`
	secretRun(doc, "", env)
	_, json := secretRun(doc, "", env)
	noneOf(t, json, "hunter2", "12.34", "777", "'h'", "'''", "'7'")
	says(t, json,
		`"up":"WATCH_ERR: SECURITY: path traversal detected: '[SECRET]'"`,
		`"file":"WATCH_ERR: file not found: [SECRET]"`,
		`"number":"CALC_ERR: SYNX :calc — invalid number: '[SECRET]'"`,
		`"word":"CALC_ERR: SYNX :calc — unexpected character: '[SECRET]' in expression"`,
		`"pin":"CONSTRAINT_ERR: 'pin' value [SECRET] is below min 1000"`,
		`"top":"CONSTRAINT_ERR: 'top' value [SECRET] exceeds max 1000"`,
		`"spam":"SPAM_ERR: '[SECRET]' exceeded 1 calls per 60s"`)
	_, json = secretRun("!active\nx:env:watch F\nn:calc 1.2.3\n", "", env)
	says(t, json, "file not found: hunter2", "invalid number: '1.2.3'")
}

func TestNoErrorQuotesAPathUnderSecret(t *testing.T) {
	dir := t.TempDir()
	writeFixtures(t, dir, map[string]string{
		"hunter2.bin":      "\xff\xfe",
		"hunter2dir/x":     "",
		"creds.synx":       "!active\nfile:include hunter2\ntext:watch hunter2\npin:calc 12.34.56\ntop[max:10] 7777\nin\n  deep:watch hunter2\nmore:include more.synx\n",
		"more.synx":        "!active\npin:calc 12.34.56\n",
		"hunter2loop.synx": "!active\nx:secret:include hunter2loop.synx\n",
	})
	doc := "!active\n"
	paths := []string{"hunter2", "hunter2'", "'hunter2", "it's hunter2", "../hunter2", "/hunter2", "\\hunter2", "C:/hunter2",
		"hunter2dir", "hunter2.bin", "hunter2|x"}
	for i, path := range paths {
		for _, m := range []string{"include", "import", "watch"} {
			n := strconv.Itoa(i) + m
			doc += "a" + n + ":secret:" + m + " " + path + "\nb" + n + ":" + m + ":secret " + path + "\n"
			doc += "g" + n + ":secret\n  x:" + m + " " + path + "\n  l\n    - y:" + m + " " + path + "\n      z 1\n"
		}
	}
	doc += "db:secret:include creds.synx\nfrom {pin:db} {file:db}\nin:secret\n  db:include creds.synx\nloop:include hunter2loop.synx\n"
	_, json := secretRun(doc, dir, nil)
	noneOf(t, json, "hunter2", "12.34", "7777")
	says(t, json,
		`"a0include":"INCLUDE_ERR: file not found: [SECRET]"`,
		`"a1watch":"WATCH_ERR: file not found: [SECRET]"`,
		`"a4include":"INCLUDE_ERR: SECURITY: path traversal detected: '[SECRET]'"`,
		`"a5watch":"WATCH_ERR: SECURITY: rooted paths are not allowed: '[SECRET]'"`,
		`"a8watch":"WATCH_ERR: not a file: [SECRET]"`,
		`"a9include":"INCLUDE_ERR: file is not valid UTF-8: [SECRET]"`,
		`"x":"INCLUDE_ERR: circular include: '[SECRET]'"`)
}

func TestConstraintsAfterSecretDoNotUnhideIt(t *testing.T) {
	doc := `!active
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
`
	_, json := secretRun(doc, "", map[string]string{"V": "hunter2"})
	noneOf(t, json, "hunter2", "7731")
	says(t, json, `"c":null`, `"j":"hunter3"`)
}

func TestKeyLineUnderASecretListIsHiddenWhereItLands(t *testing.T) {
	doc := `!active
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
`
	env := map[string]string{"V": "hunter2"}
	_, json := secretRun(doc, "", env)
	noneOf(t, json, "hunter2", "7731")
	says(t, json, `"US":"[SECRET]"`, `"DE":"[SECRET]"`, `"open":1`, `"shown":2`, `"free":3`)
	root, _ := AsObject(Parse(doc).Root)
	if v, _ := root.Get("US"); v != String("hunter2") {
		t.Errorf("tree changed: %v", v)
	}
	roundTripsTo(t, doc, env, json)
}

// roundTripsTo: the declarations travel in .synxb, those of an item that is a
// text included.
func roundTripsTo(t *testing.T, doc string, env map[string]string, want string) {
	t.Helper()
	bytes, err := CompileText(doc, false)
	if err != nil {
		t.Fatal(err)
	}
	back, err := Decompile(bytes)
	if err != nil {
		t.Fatal(err)
	}
	Resolve(&back, Options{Env: env})
	if got := ToJSON(back.Root); got != want {
		t.Errorf("after .synxb\ngot  %s\nwant %s", got, want)
	}
}

func TestSecretOnADashLineIsHidden(t *testing.T) {
	doc := `!active
one
  - token:secret hunter2
  - plain text
  - token:secret:default:hunter2
  - token:secret[required] hunter2
  - 'token':secret 'hunter2'
  - "token":secret:default:x "hunter2"
  - 'quoted:secret text'
  - 'a' is 'b:secret c'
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
`
	env := map[string]string{"V": "hunter2"}
	_, json := secretRun(doc, "", env)
	noneOf(t, json, "hunter2")
	says(t, json, `"plain text"`, `"quoted:secret text","a' is 'b:secret c","admin:secret","read:org:secret"]`,
		`"name":"Ann"`, `"age":5`, `"text":"[SECRET],b"`)
	roundTripsTo(t, doc, env, json)
	quoted := "!active\nl\n  - 'quoted:secret text'\n  - \"quoted:secret it's\"\n"
	_, want := secretRun(quoted, "", nil)
	roundTripsTo(t, quoted, nil, want)
	if Parse("l\n  - token:secret x\n").Metadata.Len() != 0 {
		t.Error("a static document declares nothing")
	}
}

func TestTypedHeadWithoutAValueHidesItsItem(t *testing.T) {
	for _, head := range []string{"db(object)", "db(string)", "db(int)", "db(bool)", "db(float)", "db(nosuch)", "db[type:object]", "db"} {
		for _, chain := range []string{":secret", ":secret[required]"} {
			_, json := secretRun("!active\nl\n  - "+head+chain+"\n    pass hunter2\n    in\n      deep hunter2\n", "", nil)
			noneOf(t, json, "hunter2")
		}
	}
	for _, head := range []string{"id(int):secret 7", "id(random:int):secret", "id:secret x", "id(string):secret x", "id:secret:once"} {
		_, json := secretRun("!active\nl\n  - "+head+"\n    name Ann\n", t.TempDir(), nil)
		says(t, json, `"name":"Ann"`)
	}
}

func TestIncludedSecretsAreNotQuotedByConstraintsOrPackages(t *testing.T) {
	dir := t.TempDir()
	inc := "!active\n!include deep.synx deep\na\n  port[max:5] 1\nb\n  port 7731\nl\n  - port 7732\n    n(int) 1\nc\n  n hunter2\nd {port:deep}\n"
	writeFixtures(t, dir, map[string]string{
		"inc.synx":  inc,
		"deep.synx": "!active\nx[max:5] 1\nport[max:5] 7733\ny:calc 7.7.3.3\n",
		// What a document brings in by !include and !use is under its secret too.
		"outer.synx":                       "!active\n!include deep.synx deep\n!use @t/p\ne {y:deep}\nf {port:deep}\ng {y:p}\n",
		"synx_packages/@t/p/src/main.synx": "!active\ny:calc 7.7.3.3\n",
	})
	doc := "!active\nk:secret:include inc.synx\ng:secret\n  k:include inc.synx\nh {d:k}\no:secret:include outer.synx\nplain:include inc.synx\n"
	m, json := secretRun(doc, dir, nil)
	for _, key := range []string{"k", "g", "h", "o"} {
		v, _ := m.Get(key)
		noneOf(t, ToJSON(v), "773", "hunter2", "7.7")
	}
	says(t, json, "'port' value 7731 exceeds max 5", `"port":"CONSTRAINT_ERR: 'port' value [SECRET] exceeds max 5"`)
}

// Copies of a variable, and each byte of a copied text that :split makes a
// value of, count against the budget.
func TestCopiesOfAVariableStopAtTheBudget(t *testing.T) {
	big := strings.Repeat("x,", 4096)
	for _, c := range []struct {
		chain, of, v string
		lines        int
	}{
		{":env", "V", strings.Repeat("v", 64<<10), 1100},
		{":env:split", "V", big, 300},
		{":ref:split", "big", big, 300},
		{":alias:split", "big", big, 300},
	} {
		var sb strings.Builder
		sb.WriteString("!active\nbig " + big + "\n")
		for i := 0; i < c.lines; i++ {
			sb.WriteString("k" + strconv.Itoa(i) + c.chain + " " + c.of + "\n")
		}
		m := ParseActive(sb.String(), Options{Env: map[string]string{"V": c.v}})
		first, _ := m.Get("k0")
		last, _ := m.Get("k" + strconv.Itoa(c.lines-1))
		if first == Value(String(limitErr)) || last != Value(String(limitErr)) {
			t.Errorf("%s: the last is no %s", c.chain, limitErr)
		}
	}
	// A text of the document itself is split whatever its size.
	m := ParseActive("!active\nk:split "+strings.Repeat("x,", 700_000)+"\n", Options{})
	v, _ := m.Get("k")
	if a, ok := v.(ArrayValue); !ok || len(a.V) != 700_000 {
		t.Error("the document's own text was not split")
	}
}

// A type or a constraint may stand between the quoted name and its marker.
func TestQuotedNameWithATypeBeforeSecretIsHidden(t *testing.T) {
	m, json := secretRun("!active\nl\n  - 'token'(string):secret 'hunter2'\n  - 'token'[required]:secret 'hunter2'\n  - 'a' is 'b:secret c'\n", "", nil)
	noneOf(t, json, "hunter2")
	says(t, json, "a' is 'b:secret c")
	if l, _ := m.Get("l"); l == nil {
		t.Error("the list is gone")
	}
}

func TestSplitOfATextCopiedBySpamStopsAtTheBudget(t *testing.T) {
	doc := "!active\nbig " + strings.Repeat("x,", 4096) + "\n"
	for i := 0; i < 2000; i++ {
		doc += "k" + strconv.Itoa(i) + ":spam:99999:60:split big\n"
	}
	m, _ := secretRun(doc, "", nil)
	first, _ := m.Get("k0")
	last, _ := m.Get("k1999")
	if s, ok := first.(StringValue); ok {
		t.Errorf("the first is %q", s.V)
	}
	if s, ok := last.(StringValue); !ok || s.V != limitErr {
		t.Errorf("the last is no %s", limitErr)
	}
}
