package synx

import (
	"math/rand"
	"strconv"
	"strings"
	"testing"
	"time"
)

// Every special key was tried on every expression by building it anew.
func TestCalcAmongManyKeysWithADashIsNotQuadratic(t *testing.T) {
	var sb strings.Builder
	sb.WriteString("!active\n")
	for i := 0; i < 8000; i++ {
		sb.WriteString("a-" + strconv.Itoa(i) + " " + strconv.Itoa(i%7) + "\n")
	}
	for i := 0; i < 8000; i++ {
		sb.WriteString("k" + strconv.Itoa(i) + ":calc a-1 + a-2 + a-2999 * " + strconv.Itoa(i) + "\n")
	}
	started := time.Now()
	m := ParseActive(sb.String(), Options{})
	if spent := time.Since(started); spent > 5*time.Second {
		t.Error(spent)
	}
	if v, _ := m.Get("k10"); v != Value(Int(1+2+(2999%7)*10)) {
		t.Errorf("k10 = %v", v)
	}
}

// substituteByPlace gives what replacing every key in document order gives.
func TestCalcByPlaceIsTheSequentialReplacement(t *testing.T) {
	words := []string{"a", "b", "a-b", "b-a", "a.b", "1", "2", "-", " + ", "ц", "NaN"}
	rng := rand.New(rand.NewSource(1))
	word := func() string {
		s := ""
		for i := rng.Intn(3) + 1; i > 0; i-- {
			s += words[rng.Intn(len(words))]
		}
		return s
	}
	for round := 0; round < 3000; round++ {
		o := NewObjectMap()
		for i := rng.Intn(6); i > 0; i-- {
			o.Set(word(), Int(int64(rng.Intn(30))))
		}
		expr, self := word()+" "+word()+word(), word()
		want := expr
		for _, p := range o.pairs {
			if p.Key != self {
				n, _ := valueAsNumber(p.Value)
				want = replaceWord(want, p.Key, formatNumber(n))
			}
		}
		r := &resolver{}
		got, _ := substituteByPlace(expr, o, self, r.specialKeysOf(o), nil, specialKeys{})
		if got != want {
			t.Fatalf("round %d: %q with %v but %q: %q, want %q", round, expr, o, self, got, want)
		}
	}
}
