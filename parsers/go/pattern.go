package synx

// `[pattern:…]` in the dialect of the `regex` crate synx-core checks patterns
// with, matched in time linear in the value.
//
// spec: Go's `regexp` reads another dialect (RE2): no class set operations, no
// `(?x)` or `\b{start}`, ASCII `\d \w \s \b`, other case folding and another
// size limit. A pattern the crate does not compile is not checked there, so
// each gap was a value accepted by one implementation and refused by the
// other. The reader follows regex-syntax step for step, the size check counts
// what regex-automata would build, and the match is a Thompson NFA run as a
// Pike VM, so every character costs at most the size of the program.

import (
	"slices"
	"sort"
	"strings"
	"unicode/utf8"
)

const (
	// patternSizeLimit is `RegexBuilder::size_limit` as `Regex::new` leaves it.
	patternSizeLimit = 10 << 20
	// patternNestLimit is the deepest syntax tree the crate reads.
	patternNestLimit = 250
	maxScalar        = utf8.MaxRune
	surrogateLo      = 0xD800
	surrogateHi      = 0xDFFF
)

// patternRefused unwinds the reader and the size count: the crate would not
// compile this pattern.
type patternRefused struct{}

func refusePattern() { panic(patternRefused{}) }

// ─── sets of scalar values: sorted inclusive [lo, hi] pairs ─────────────────

func normalizeRanges(pairs []rune) []rune {
	if len(pairs) <= 2 {
		return pairs
	}
	order := make([][2]rune, len(pairs)/2)
	for i := range order {
		order[i] = [2]rune{pairs[2*i], pairs[2*i+1]}
	}
	slices.SortFunc(order, func(a, b [2]rune) int { return int(a[0] - b[0]) })
	out := make([]rune, 0, len(pairs))
	for _, r := range order {
		if last := len(out) - 1; last >= 0 && r[0] <= out[last]+1 {
			out[last] = max(out[last], r[1])
		} else {
			out = append(out, r[0], r[1])
		}
	}
	return out
}

// complementRanges is every scalar value outside `r`: the surrogates belong to
// neither side.
func complementRanges(r []rune) []rune {
	var out []rune
	gap := func(lo, hi rune) {
		if lo > hi {
			return
		}
		if lo < surrogateLo {
			out = append(out, lo, min(hi, surrogateLo-1))
		}
		if hi > surrogateHi {
			out = append(out, max(lo, surrogateHi+1), hi)
		}
	}
	next := rune(0)
	for i := 0; i < len(r); i += 2 {
		gap(next, r[i]-1)
		next = r[i+1] + 1
	}
	gap(next, maxScalar)
	return out
}

func intersectRanges(a, b []rune) []rune {
	var out []rune
	for i, j := 0, 0; i < len(a) && j < len(b); {
		if lo, hi := max(a[i], b[j]), min(a[i+1], b[j+1]); lo <= hi {
			out = append(out, lo, hi)
		}
		if a[i+1] < b[j+1] {
			i += 2
		} else {
			j += 2
		}
	}
	return out
}

func subtractRanges(a, b []rune) []rune { return intersectRanges(a, complementRanges(b)) }

func rangesContain(r []rune, c rune) bool {
	lo, hi := 0, len(r)/2
	for lo < hi {
		mid := int(uint(lo+hi) >> 1)
		switch {
		case c < r[2*mid]:
			hi = mid
		case c > r[2*mid+1]:
			lo = mid + 1
		default:
			return true
		}
	}
	return false
}

// foldOrbit is the other members of the simple case folding orbit of `c`.
func foldOrbit(c rune) []rune {
	i := sort.Search(len(patternFolds), func(i int) bool { return patternFolds[i].c >= c })
	if i < len(patternFolds) && patternFolds[i].c == c {
		return patternFolds[i].to
	}
	return nil
}

func foldRanges(r []rune) []rune {
	out := slices.Clone(r)
	for i := 0; i < len(r); i += 2 {
		lo, hi := r[i], r[i+1]
		k := sort.Search(len(patternFolds), func(k int) bool { return patternFolds[k].c >= lo })
		for ; k < len(patternFolds) && patternFolds[k].c <= hi; k++ {
			for _, d := range patternFolds[k].to {
				out = append(out, d, d)
			}
		}
	}
	return normalizeRanges(out)
}

// foldASCIIRanges is all `(?i-u)` folds: the ASCII letters.
func foldASCIIRanges(r []rune) []rune {
	out := slices.Clone(r)
	for c := rune('A'); c <= 'Z'; c++ {
		if rangesContain(r, c) || rangesContain(r, c+32) {
			out = append(out, c, c, c+32, c+32)
		}
	}
	return normalizeRanges(out)
}

// ─── property names (regex-syntax `ClassQuery`) ─────────────────────────────

// normalizePropertyName is UAX44-LM3 as regex-syntax applies it: a leading
// `is` goes, then spaces, `_`, `-` and every byte beyond ASCII.
func normalizePropertyName(name string) string {
	startsWithIs := len(name) >= 2 && name[0]|0x20 == 'i' && name[1]|0x20 == 's'
	if startsWithIs {
		name = name[2:]
	}
	var b strings.Builder
	for i := 0; i < len(name); i++ {
		c := name[i]
		if c == ' ' || c == '_' || c == '-' || c > 0x7F {
			continue
		}
		if c >= 'A' && c <= 'Z' {
			c += 32
		}
		b.WriteByte(c)
	}
	// `isc` is an alias of the Other category, not `c` with the prefix dropped.
	if startsWithIs && b.String() == "c" {
		return "isc"
	}
	return b.String()
}

func tableSet(key string) []rune {
	r, ok := patternSets[key]
	if !ok {
		refusePattern()
	}
	return r
}

func generalCategoryName(norm string) (string, bool) {
	switch norm {
	case "any":
		return "Any", true
	case "assigned":
		return "Assigned", true
	case "ascii":
		return "ASCII", true
	}
	name, ok := patternPropertyValues["General_Category"][norm]
	return name, ok
}

func generalCategorySet(name string) []rune {
	switch name {
	case "Any":
		return []rune{0, maxScalar}
	case "ASCII":
		return []rune{0, 0x7F}
	case "Assigned":
		return complementRanges(tableSet("gc:Unassigned"))
	}
	return tableSet("gc:" + name)
}

// namedClass is `\pL`, `\p{Greek}`, `\p{Alphabetic}`: a binary property, then
// a general category, then a script.
func namedClass(name string) []rune {
	norm := normalizePropertyName(name)
	// `cf`, `sc` and `lc` are general categories here, though each also
	// abbreviates a property.
	if norm != "cf" && norm != "sc" && norm != "lc" {
		if prop, ok := patternPropertyNames[norm]; ok {
			if prop == "Decimal_Number" {
				return tableSet("gc:Decimal_Number")
			}
			return tableSet("bool:" + prop)
		}
	}
	if gc, ok := generalCategoryName(norm); ok {
		return generalCategorySet(gc)
	}
	script, ok := patternPropertyValues["Script"][norm]
	if !ok {
		refusePattern()
	}
	return tableSet("sc:" + script)
}

var ageTables = []string{"V1_1", "V2_0", "V2_1", "V3_0", "V3_1", "V3_2", "V4_0", "V4_1", "V5_0", "V5_1", "V5_2",
	"V6_0", "V6_1", "V6_2", "V6_3", "V7_0", "V8_0", "V9_0", "V10_0", "V11_0", "V12_0", "V12_1", "V13_0", "V14_0",
	"V15_0", "V15_1", "V16_0"}

// valuedClass is `\p{name=value}` and its `:` and `!=` forms.
func valuedClass(name, value string) []rune {
	prop := patternPropertyNames[normalizePropertyName(name)]
	norm := normalizePropertyName(value)
	if prop == "General_Category" {
		gc, ok := generalCategoryName(norm)
		if !ok {
			refusePattern()
		}
		return generalCategorySet(gc)
	}
	v, ok := patternPropertyValues[prop][norm]
	if !ok {
		refusePattern()
	}
	switch prop {
	case "Script":
		return tableSet("sc:" + v)
	case "Script_Extensions":
		return tableSet("scx:" + v)
	case "Grapheme_Cluster_Break":
		return tableSet("gcb:" + v)
	case "Word_Break":
		return tableSet("wb:" + v)
	case "Sentence_Break":
		return tableSet("sb:" + v)
	case "Age":
		// An age takes in everything assigned up to that version.
		var all []rune
		for _, age := range ageTables {
			all = append(all, tableSet("age:"+age)...)
			if age == v {
				return normalizeRanges(all)
			}
		}
	}
	refusePattern()
	return nil
}

// ─── syntax tree ────────────────────────────────────────────────────────────

const (
	nodeEmpty = iota
	nodeLit
	nodeSet
	nodeCat
	nodeAlt
	nodeRep
	nodeCap
	nodeAssert
)

const (
	lookTextStart = iota
	lookTextEnd
	lookLineStart
	lookLineEnd
	lookLineStartCRLF
	lookLineEndCRLF
	lookWord
	lookNotWord
	lookWordStart
	lookWordEnd
	lookWordStartHalf
	lookWordEndHalf
	// lookASCII marks a word assertion under `(?-u)`.
	lookASCII = 16
)

// patternNode is the pattern as the crate's translator leaves it, before its
// own simplifications. `h` is how deep the crate's syntax tree is under it.
type patternNode struct {
	t        int
	c        rune
	set      []rune
	kids     []*patternNode
	min, max int64 // max -1: unbounded
	look     int
	h        int
}

// bareFlags is `(?i)` on its own: it matches nothing and cannot be repeated.
var bareFlags = &patternNode{t: nodeEmpty}

type patternFlags struct{ i, m, s, crlf, u, x bool }

type patternReader struct {
	p     []rune
	pos   int
	flags patternFlags
	names map[string]bool
}

func deeper(h int) int {
	if h > patternNestLimit {
		refusePattern()
	}
	return h
}

func (r *patternReader) eof() bool { return r.pos >= len(r.p) }

func (r *patternReader) at(i int) rune {
	if i < len(r.p) {
		return r.p[i]
	}
	return -1
}

func (r *patternReader) char() rune { return r.at(r.pos) }

// bump steps over the current character; false when nothing follows.
func (r *patternReader) bump() bool {
	if r.eof() {
		return false
	}
	r.pos++
	return !r.eof()
}

func isPatternSpace(c rune) bool { return rangesContain(patternSets["bool:White_Space"], c) }

// bumpSpace steps over whitespace and `#` comments under `(?x)`.
func (r *patternReader) bumpSpace() {
	if !r.flags.x {
		return
	}
	for !r.eof() {
		c := r.char()
		switch {
		case isPatternSpace(c):
			r.pos++
		case c == '#':
			r.pos++
			for !r.eof() {
				d := r.char()
				r.pos++
				if d == '\n' {
					break
				}
			}
		default:
			return
		}
	}
}

func (r *patternReader) bumpAndBumpSpace() bool {
	if !r.bump() {
		return false
	}
	r.bumpSpace()
	return !r.eof()
}

func (r *patternReader) bumpIf(prefix string) bool {
	for i := 0; i < len(prefix); i++ {
		if r.at(r.pos+i) != rune(prefix[i]) {
			return false
		}
	}
	r.pos += len(prefix)
	return true
}

// peekSpace is the character after the current one, past whitespace under
// `(?x)`. As in the crate, a `#` on the way is stepped over and what follows
// is the answer; with nothing but whitespace left, the next character is.
func (r *patternReader) peekSpace() rune {
	if !r.flags.x {
		return r.at(r.pos + 1)
	}
	if r.eof() {
		return -1
	}
	inComment := false
	for i := r.pos + 1; i < len(r.p); i++ {
		c := r.p[i]
		if isPatternSpace(c) {
			continue
		}
		if !inComment && c == '#' {
			inComment = true
			continue
		}
		return c
	}
	return r.at(r.pos + 1)
}

func concatNode(items []*patternNode) *patternNode {
	if len(items) == 0 {
		return &patternNode{t: nodeEmpty}
	}
	if len(items) == 1 {
		if items[0] == bareFlags {
			return &patternNode{t: nodeEmpty}
		}
		return items[0]
	}
	h := 0
	kids := make([]*patternNode, 0, len(items))
	for _, n := range items {
		h = max(h, n.h)
		if n != bareFlags {
			kids = append(kids, n)
		}
	}
	return &patternNode{t: nodeCat, kids: kids, h: deeper(h + 1)}
}

// alternation reads up to the end of the pattern or the `)` closing a group.
func (r *patternReader) alternation() *patternNode {
	var branches, items []*patternNode
	for {
		r.bumpSpace()
		if r.eof() || r.char() == ')' {
			break
		}
		switch c := r.char(); c {
		case '|':
			branches = append(branches, concatNode(items))
			items = nil
			r.bump()
		case '(':
			items = append(items, r.group())
		case '[':
			set, h := r.bracketed()
			items = append(items, &patternNode{t: nodeSet, set: set, h: h})
		case '?', '*', '+':
			r.uncounted(items, c)
		case '{':
			r.counted(items)
		default:
			items = append(items, r.primitiveNode())
		}
	}
	if branches == nil {
		return concatNode(items)
	}
	branches = append(branches, concatNode(items))
	h := 0
	for _, b := range branches {
		h = max(h, b.h)
	}
	return &patternNode{t: nodeAlt, kids: branches, h: deeper(h + 1)}
}

// repeat wraps the last expression, which a bare `(?i)` is not, in place.
func repeat(items []*patternNode, lo, hi int64) {
	n := len(items) - 1
	if n < 0 || items[n] == bareFlags {
		refusePattern()
	}
	items[n] = &patternNode{t: nodeRep, kids: []*patternNode{items[n]}, min: lo, max: hi, h: deeper(items[n].h + 1)}
}

func (r *patternReader) uncounted(items []*patternNode, op rune) {
	lo, hi := int64(0), int64(-1)
	if op == '+' {
		lo = 1
	}
	if op == '?' {
		hi = 1
	}
	repeat(items, lo, hi)
	// A `?` after the operator makes it lazy, which a yes/no match does not see.
	if r.bump() && r.char() == '?' {
		r.bump()
	}
}

// counted reads `{n}`, `{n,}`, `{n,m}`, with whitespace around the numbers.
func (r *patternReader) counted(items []*patternNode) {
	if len(items) == 0 || items[len(items)-1] == bareFlags || !r.bumpAndBumpSpace() {
		refusePattern()
	}
	lo := r.decimal()
	hi := lo
	if r.eof() {
		refusePattern()
	}
	if r.char() == ',' {
		if !r.bumpAndBumpSpace() {
			refusePattern()
		}
		if r.char() != '}' {
			hi = r.decimal()
		} else {
			hi = -1
		}
	}
	if r.eof() || r.char() != '}' {
		refusePattern()
	}
	if r.bumpAndBumpSpace() && r.char() == '?' {
		r.bump()
	}
	if hi != -1 && lo > hi {
		refusePattern()
	}
	repeat(items, lo, hi)
}

func isASCIIDigit(c rune) bool { return c >= '0' && c <= '9' }

func isASCIILetter(c rune) bool { return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') }

func (r *patternReader) decimal() int64 {
	for !r.eof() && isPatternSpace(r.char()) {
		r.pos++
	}
	digits, value := 0, int64(0)
	for !r.eof() && isASCIIDigit(r.char()) {
		// Past a `u32` the count is refused; its digits are read all the same.
		if value <= 0xFFFFFFFF {
			value = value*10 + int64(r.char()-'0')
		}
		digits++
		r.bumpAndBumpSpace()
	}
	for !r.eof() && isPatternSpace(r.char()) {
		r.bumpAndBumpSpace()
	}
	if digits == 0 || value > 0xFFFFFFFF {
		refusePattern()
	}
	return value
}

func (r *patternReader) group() *patternNode {
	r.bump()
	r.bumpSpace()
	// Look-around is not part of the dialect.
	if r.bumpIf("?=") || r.bumpIf("?!") || r.bumpIf("?<=") || r.bumpIf("?<!") {
		refusePattern()
	}
	saved := r.flags
	capture := true
	if r.bumpIf("?P<") || r.bumpIf("?<") {
		r.captureName()
	} else if r.bumpIf("?") {
		if r.eof() {
			refusePattern()
		}
		next, count := r.flagItems()
		end := r.char()
		r.bump()
		r.flags = next
		if end == ')' {
			// `(?)` is a quantifier with nothing to repeat to the crate.
			if count == 0 {
				refusePattern()
			}
			return bareFlags
		}
		capture = false
	}
	inner := r.alternation()
	if r.char() != ')' {
		refusePattern()
	}
	r.bump()
	r.flags = saved
	h := deeper(inner.h + 1)
	if capture {
		return &patternNode{t: nodeCap, kids: []*patternNode{inner}, h: h}
	}
	// A group is one expression, whatever it holds.
	group := *inner
	group.h = h
	return &group
}

// captureName reads a letter or `_`, then letters, digits, `_ . [ ]`; no name
// twice.
func (r *patternReader) captureName() {
	if r.eof() {
		refusePattern()
	}
	start := r.pos
	for r.char() != '>' {
		c := r.char()
		ok := c == '_' || rangesContain(patternSets["bool:Alphabetic"], c)
		if !ok && r.pos != start {
			ok = c == '.' || c == '[' || c == ']' || rangesContain(patternSets["gc:Number"], c)
		}
		if !ok || !r.bump() {
			refusePattern()
		}
	}
	name := string(r.p[start:r.pos])
	r.bump()
	if name == "" || r.names[name] {
		refusePattern()
	}
	if r.names == nil {
		r.names = map[string]bool{}
	}
	r.names[name] = true
}

// flagItems reads the flags between `(?` and `:` or `)`.
func (r *patternReader) flagItems() (patternFlags, int) {
	next := r.flags
	var seen []rune
	negated, dangling := false, false
	count := 0
	for r.char() != ':' && r.char() != ')' {
		c := r.char()
		if c == '-' {
			if negated {
				refusePattern()
			}
			negated, dangling = true, true
		} else {
			if slices.Contains(seen, c) {
				refusePattern()
			}
			seen = append(seen, c)
			switch c {
			case 'i':
				next.i = !negated
			case 'm':
				next.m = !negated
			case 's':
				next.s = !negated
			case 'R':
				next.crlf = !negated
			case 'u':
				next.u = !negated
			case 'x':
				next.x = !negated
			case 'U': // swaps greedy and lazy: the same yes or no
			default:
				refusePattern()
			}
			dangling = false
		}
		count++
		if !r.bump() {
			refusePattern()
		}
	}
	if dangling {
		refusePattern()
	}
	return next, count
}

// ─── primitives ─────────────────────────────────────────────────────────────

const (
	primLit = iota
	primPerl
	primUnicode
	primAssert
)

type patternPrim struct {
	k       int
	c       rune // the literal, or the letter of a Perl class (`d`, `s`, `w`)
	byteHex bool // written `\xNN`, which under `(?-u)` is a byte
	negated bool
	set     []rune
	look    int
	word    bool
}

func (r *patternReader) primitiveNode() *patternNode {
	c := r.char()
	if c == '\\' {
		return r.primNode(r.escape())
	}
	r.bump()
	switch c {
	case '.':
		// Without Unicode a dot is any byte, which need not be text.
		if !r.flags.u {
			refusePattern()
		}
		set := []rune{0, 9, 11, maxScalar}
		if r.flags.s {
			set = []rune{0, maxScalar}
		} else if r.flags.crlf {
			set = []rune{0, 9, 11, 12, 14, maxScalar}
		}
		return &patternNode{t: nodeSet, set: set}
	case '^', '$':
		look := lookTextStart
		if r.flags.m {
			look = lookLineStart
			if r.flags.crlf {
				look = lookLineStartCRLF
			}
		}
		if c == '$' {
			look++ // each end follows its start
		}
		return &patternNode{t: nodeAssert, look: look}
	}
	return r.literalNode(c, false)
}

func (r *patternReader) primNode(p patternPrim) *patternNode {
	switch p.k {
	case primLit:
		return r.literalNode(p.c, p.byteHex)
	case primAssert:
		if p.word && !r.flags.u {
			p.look |= lookASCII
		}
		return &patternNode{t: nodeAssert, look: p.look}
	case primPerl:
		return &patternNode{t: nodeSet, set: r.perlSet(p.c, p.negated)}
	}
	return &patternNode{t: nodeSet, set: r.unicodeSet(p.set, p.negated)}
}

func (r *patternReader) literalNode(c rune, byteHex bool) *patternNode {
	if r.flags.u {
		if r.flags.i {
			if others := foldOrbit(c); len(others) > 0 {
				pairs := []rune{c, c}
				for _, d := range others {
					pairs = append(pairs, d, d)
				}
				return &patternNode{t: nodeSet, set: normalizeRanges(pairs)}
			}
		}
		return &patternNode{t: nodeLit, c: c}
	}
	// `(?-u)`: `\xNN` past 7F is a lone byte, which is not text.
	if byteHex && c > 0x7F {
		refusePattern()
	}
	if r.flags.i && isASCIILetter(c) {
		return &patternNode{t: nodeSet, set: normalizeRanges([]rune{c, c, c ^ 0x20, c ^ 0x20})}
	}
	return &patternNode{t: nodeLit, c: c}
}

// escape reads the escape at the cursor, which is on its `\`.
func (r *patternReader) escape() patternPrim {
	if !r.bump() {
		refusePattern()
	}
	c := r.char()
	// Back-references and octal escapes are not part of the dialect.
	if isASCIIDigit(c) {
		refusePattern()
	}
	switch c {
	case 'x', 'u', 'U':
		return r.hexEscape(c)
	case 'p', 'P':
		return r.unicodeClass(c == 'P')
	case 'd', 's', 'w', 'D', 'S', 'W':
		r.bump()
		return patternPrim{k: primPerl, c: c | 0x20, negated: c < 'a'}
	}
	r.bump()
	// Any other ASCII punctuation or control but `<` and `>` stands for itself.
	if c < 128 && !isASCIILetter(c) && c != '<' && c != '>' {
		return patternPrim{k: primLit, c: c}
	}
	lit := func(c rune) patternPrim { return patternPrim{k: primLit, c: c} }
	look := func(kind int, word bool) patternPrim { return patternPrim{k: primAssert, look: kind, word: word} }
	switch c {
	case 'a':
		return lit(7)
	case 'f':
		return lit(12)
	case 't':
		return lit(9)
	case 'n':
		return lit(10)
	case 'r':
		return lit(13)
	case 'v':
		return lit(11)
	case 'A':
		return look(lookTextStart, false)
	case 'z':
		return look(lookTextEnd, false)
	case 'b':
		if !r.eof() && r.char() == '{' {
			if kind, ok := r.specialWordBoundary(); ok {
				return look(kind, true)
			}
		}
		return look(lookWord, true)
	case 'B':
		return look(lookNotWord, true)
	case '<':
		return look(lookWordStart, true)
	case '>':
		return look(lookWordEnd, true)
	}
	refusePattern()
	return patternPrim{}
}

// specialWordBoundary reads `{start}` and its kin after `\b`; false, with the
// cursor back on `{`, when what follows is a repetition count.
func (r *patternReader) specialWordBoundary() (int, bool) {
	start := r.pos
	isNameChar := func(c rune) bool { return isASCIILetter(c) || c == '-' }
	if !r.bumpAndBumpSpace() {
		refusePattern()
	}
	if !isNameChar(r.char()) {
		r.pos = start
		return 0, false
	}
	var name []rune
	for !r.eof() && isNameChar(r.char()) {
		name = append(name, r.char())
		r.bumpAndBumpSpace()
	}
	if r.eof() || r.char() != '}' {
		refusePattern()
	}
	r.bump()
	switch string(name) {
	case "start":
		return lookWordStart, true
	case "end":
		return lookWordEnd, true
	case "start-half":
		return lookWordStartHalf, true
	case "end-half":
		return lookWordEndHalf, true
	}
	refusePattern()
	return 0, false
}

// hexEscape reads `\xNN`, `\uNNNN`, `\UNNNNNNNN` and their `{…}` forms.
func (r *patternReader) hexEscape(kind rune) patternPrim {
	if !r.bumpAndBumpSpace() {
		refusePattern()
	}
	value, digits := rune(0), 0
	digit := func() {
		d := r.char()
		switch {
		case isASCIIDigit(d):
			d -= '0'
		case d|0x20 >= 'a' && d|0x20 <= 'f':
			d = (d | 0x20) - 'a' + 10
		default:
			refusePattern()
		}
		if value <= maxScalar {
			value = value*16 + d
		}
		digits++
	}
	fixed := r.char() != '{'
	if !fixed {
		for r.bumpAndBumpSpace() && r.char() != '}' {
			digit()
		}
		if r.eof() || digits == 0 {
			refusePattern()
		}
		r.bumpAndBumpSpace()
	} else {
		count := 8
		switch kind {
		case 'x':
			count = 2
		case 'u':
			count = 4
		}
		for i := 0; i < count; i++ {
			if i > 0 && !r.bumpAndBumpSpace() {
				refusePattern()
			}
			digit()
		}
		r.bumpAndBumpSpace()
	}
	if !utf8.ValidRune(value) {
		refusePattern()
	}
	return patternPrim{k: primLit, c: value, byteHex: fixed && kind == 'x'}
}

// unicodeClass reads `\p{…}`, `\pX` and their negations.
func (r *patternReader) unicodeClass(negated bool) patternPrim {
	if !r.bumpAndBumpSpace() {
		refusePattern()
	}
	var set []rune
	if r.char() == '{' {
		var chars []rune
		for r.bumpAndBumpSpace() && r.char() != '}' {
			chars = append(chars, r.char())
		}
		if r.eof() {
			refusePattern()
		}
		r.bump()
		body := string(chars)
		if name, value, ok := strings.Cut(body, "!="); ok {
			set, negated = valuedClass(name, value), !negated
		} else if name, value, ok := strings.Cut(body, ":"); ok {
			set = valuedClass(name, value)
		} else if name, value, ok := strings.Cut(body, "="); ok {
			set = valuedClass(name, value)
		} else {
			set = namedClass(body)
		}
	} else {
		c := r.char()
		if c == '\\' {
			refusePattern()
		}
		r.bumpAndBumpSpace()
		set = namedClass(string(c))
	}
	return patternPrim{k: primUnicode, set: set, negated: negated}
}

// ─── sets, in the Unicode world and in the world of bytes ───────────────────

var asciiWordRanges = []rune{'0', '9', 'A', 'Z', '_', '_', 'a', 'z'}

func (r *patternReader) perlSet(which rune, negated bool) []rune {
	if r.flags.u {
		var set []rune
		switch which {
		case 'd':
			set = patternSets["gc:Decimal_Number"]
		case 's':
			set = patternSets["bool:White_Space"]
		default:
			set = patternSets["perl_word"]
		}
		if negated {
			return complementRanges(set)
		}
		return set
	}
	// Negated, any of the three takes in every byte past 7F.
	if negated {
		refusePattern()
	}
	switch which {
	case 'd':
		return []rune{'0', '9'}
	case 's':
		return []rune{9, 13, 32, 32}
	}
	return asciiWordRanges
}

func (r *patternReader) unicodeSet(set []rune, negated bool) []rune {
	if !r.flags.u {
		refusePattern()
	}
	set = r.fold(set)
	if negated {
		return complementRanges(set)
	}
	return set
}

func (r *patternReader) fold(set []rune) []rune {
	switch {
	case !r.flags.i:
		return set
	case r.flags.u:
		return foldRanges(set)
	}
	return foldASCIIRanges(set)
}

var posixClasses = map[string][]rune{
	"alnum": {'0', '9', 'A', 'Z', 'a', 'z'}, "alpha": {'A', 'Z', 'a', 'z'}, "ascii": {0, 127},
	"blank": {9, 9, 32, 32}, "cntrl": {0, 31, 127, 127}, "digit": {'0', '9'}, "graph": {'!', '~'},
	"lower": {'a', 'z'}, "print": {' ', '~'}, "punct": {'!', '/', ':', '@', '[', '`', '{', '~'},
	"space": {9, 13, 32, 32}, "upper": {'A', 'Z'}, "word": asciiWordRanges,
	"xdigit": {'0', '9', 'A', 'F', 'a', 'f'},
}

// classByte is a class member under `(?-u)`: ASCII, however it is written.
func (r *patternReader) classByte(c rune) rune {
	if !r.flags.u && c > 0x7F {
		refusePattern()
	}
	return c
}

// bracketed reads `[…]`: folded when case is ignored, then negated. It returns
// the set and the depth of its syntax.
func (r *patternReader) bracketed() ([]rune, int) {
	if !r.bumpAndBumpSpace() {
		refusePattern()
	}
	negated := false
	if r.char() == '^' {
		negated = true
		if !r.bumpAndBumpSpace() {
			refusePattern()
		}
	}
	var items []rune // the union being read
	count, itemsH := 0, 0
	add := func(set []rune) {
		items = append(items, set...)
		count++
	}
	// Any number of leading `-`, then a leading `]`, are themselves.
	for r.char() == '-' {
		add([]rune{'-', '-'})
		if !r.bumpAndBumpSpace() {
			refusePattern()
		}
	}
	if count == 0 && r.char() == ']' {
		add([]rune{']', ']'})
		if !r.bumpAndBumpSpace() {
			refusePattern()
		}
	}
	// `a && b -- c` is `(a && b) -- c`: one precedence, left to right.
	var lhs []rune
	lhsH, op := 0, rune(0)
	operand := func() ([]rune, int) {
		set := normalizeRanges(items)
		h := itemsH
		if count >= 2 {
			h++
		}
		items, count, itemsH = nil, 0, 0
		if op == 0 {
			return set, h
		}
		// With case ignored each side is folded before the two are combined.
		a, b := r.fold(lhs), r.fold(set)
		switch op {
		case '&':
			set = intersectRanges(a, b)
		case '-':
			set = subtractRanges(a, b)
		default:
			set = normalizeRanges(append(subtractRanges(a, b), subtractRanges(b, a)...))
		}
		return set, deeper(max(lhsH, h) + 1)
	}
	for {
		r.bumpSpace()
		if r.eof() {
			refusePattern()
		}
		c := r.char()
		switch {
		case c == '[': // a POSIX class, else a class inside this one
			if set, ok := r.posixClass(); ok {
				add(set)
			} else {
				nested, h := r.bracketed()
				add(nested)
				itemsH = max(itemsH, h)
			}
		case c == ']':
			r.bump()
			set, h := operand()
			set = r.fold(set)
			if negated {
				// The complement of a set of bytes has a byte past 7F.
				if !r.flags.u {
					refusePattern()
				}
				set = complementRanges(set)
			}
			if !r.flags.u && len(set) > 0 && set[len(set)-1] > 0x7F {
				refusePattern()
			}
			return set, deeper(h + 1)
		case (c == '&' || c == '-' || c == '~') && r.at(r.pos+1) == c:
			r.pos += 2
			lhs, lhsH = operand()
			op = c
		default:
			add(r.classRange())
		}
	}
}

// posixClass reads `[:alpha:]`, or leaves the cursor where it was.
func (r *patternReader) posixClass() (set []rune, ok bool) {
	start := r.pos
	defer func() {
		if !ok {
			r.pos = start
		}
	}()
	if !r.bump() || r.char() != ':' || !r.bump() {
		return nil, false
	}
	negated := false
	if r.char() == '^' {
		negated = true
		if !r.bump() {
			return nil, false
		}
	}
	nameStart := r.pos
	for r.char() != ':' && r.bump() {
	}
	if r.eof() {
		return nil, false
	}
	name := string(r.p[nameStart:r.pos])
	if !r.bumpIf(":]") {
		return nil, false
	}
	set, ok = posixClasses[name]
	if !ok {
		return nil, false
	}
	if negated && !r.flags.u {
		refusePattern()
	}
	set = r.fold(set)
	if negated {
		set = complementRanges(set)
	}
	return set, true
}

// classRange reads one member of a class: a character, a range, or an escape
// that is a class.
func (r *patternReader) classRange() []rune {
	first := r.classItem()
	r.bumpSpace()
	if r.eof() {
		refusePattern()
	}
	// A `-` before `]` is itself; before another `-` it begins the `--` operator.
	if r.char() != '-' || r.peekSpace() == ']' || r.peekSpace() == '-' {
		switch first.k {
		case primLit:
			c := r.classByte(first.c)
			return []rune{c, c}
		case primPerl:
			return r.perlSet(first.c, first.negated)
		case primUnicode:
			return r.unicodeSet(first.set, first.negated)
		}
		refusePattern() // an assertion in a class
	}
	if !r.bumpAndBumpSpace() {
		refusePattern()
	}
	last := r.classItem()
	if first.k != primLit || last.k != primLit {
		refusePattern()
	}
	lo, hi := r.classByte(first.c), r.classByte(last.c)
	if lo > hi {
		refusePattern()
	}
	return []rune{lo, hi}
}

func (r *patternReader) classItem() patternPrim {
	if r.char() == '\\' {
		return r.escape()
	}
	c := r.char()
	r.bump()
	return patternPrim{k: primLit, c: c}
}

// ─── the pattern as the crate simplifies it (`Hir`) ─────────────────────────

const (
	hirEmpty = iota
	hirFail
	hirLit
	hirSet // neither empty nor one single character
	hirLook
	hirRep
	hirCap
	hirCat
	hirAlt
)

type patternHir struct {
	k        int
	lit      string
	set      []rune
	seqs     [][]byte // the UTF-8 byte ranges of `set`, worked out once
	look     int
	min, max int64
	sub      *patternHir
	subs     []*patternHir
}

func hirClassOf(set []rune) *patternHir {
	switch {
	case len(set) == 0:
		return &patternHir{k: hirFail}
	case len(set) == 2 && set[0] == set[1]:
		return &patternHir{k: hirLit, lit: string(set[0])}
	}
	return &patternHir{k: hirSet, set: set}
}

// matchesOnlyEmpty is `Properties::maximum_len() == Some(0)`.
func (h *patternHir) matchesOnlyEmpty() bool {
	switch h.k {
	case hirEmpty, hirLook:
		return true
	case hirRep, hirCap:
		return h.sub.matchesOnlyEmpty()
	case hirCat, hirAlt:
		for _, s := range h.subs {
			if !s.matchesOnlyEmpty() {
				return false
			}
		}
		return true
	}
	return false
}

// minimumLength is `Properties::minimum_len`, in bytes: false where the crate
// has none. It saturates far above any value's length.
func (h *patternHir) minimumLength() (int64, bool) {
	const huge = int64(1) << 40
	switch h.k {
	case hirFail:
		return 0, false
	case hirLit:
		return int64(len(h.lit)), true
	case hirSet:
		return int64(utf8.RuneLen(h.set[0])), true
	case hirCap:
		return h.sub.minimumLength()
	case hirRep:
		n, ok := h.sub.minimumLength()
		if ok && n > 0 && h.min > huge/n {
			return huge, true
		}
		return n * h.min, ok
	case hirCat, hirAlt:
		total := int64(0)
		for i, s := range h.subs {
			n, ok := s.minimumLength()
			if !ok {
				return 0, false
			}
			if h.k == hirCat {
				total = min(total+n, huge)
			} else if i == 0 || n < total {
				total = n
			}
		}
		return total, true
	}
	return 0, true
}

// anchored says every match starts at the start of the text, or, `atEnd`,
// ends at its end.
func (h *patternHir) anchored(atEnd bool) bool {
	switch h.k {
	case hirLook:
		if atEnd {
			return h.look == lookTextEnd
		}
		return h.look == lookTextStart
	case hirCap:
		return h.sub.anchored(atEnd)
	case hirRep:
		return h.min > 0 && h.sub.anchored(atEnd)
	case hirAlt:
		for _, s := range h.subs {
			if !s.anchored(atEnd) {
				return false
			}
		}
		return true
	case hirCat:
		for i := range h.subs {
			s := h.subs[i]
			if atEnd {
				s = h.subs[len(h.subs)-1-i]
			}
			if s.anchored(atEnd) {
				return true
			}
			if !s.matchesOnlyEmpty() {
				return false
			}
		}
	}
	return false
}

func sameHir(a, b *patternHir) bool {
	// Every group has a number of its own.
	if a.k != b.k || a.k == hirCap {
		return false
	}
	switch a.k {
	case hirRep:
		return a.min == b.min && a.max == b.max && sameHir(a.sub, b.sub)
	case hirCat, hirAlt:
		return slices.EqualFunc(a.subs, b.subs, sameHir)
	}
	return a.lit == b.lit && a.look == b.look && slices.Equal(a.set, b.set)
}

// hirConcat is `Hir::concat`: nested concatenations flattened, neighbouring
// literals joined, empty ones dropped.
func hirConcat(subs []*patternHir) *patternHir {
	var out []*patternHir
	var lit []byte
	flush := func() {
		if len(lit) > 0 {
			out = append(out, &patternHir{k: hirLit, lit: string(lit)})
			lit = lit[:0]
		}
	}
	for _, s := range subs {
		switch s.k {
		case hirCat:
			// One level only, and an empty expression inside stays, as in the crate.
			for _, inner := range s.subs {
				if inner.k == hirLit {
					lit = append(lit, inner.lit...)
				} else {
					flush()
					out = append(out, inner)
				}
			}
		case hirLit:
			lit = append(lit, s.lit...)
		case hirEmpty:
		default:
			flush()
			out = append(out, s)
		}
	}
	flush()
	switch len(out) {
	case 0:
		return &patternHir{k: hirEmpty}
	case 1:
		return out[0]
	}
	return &patternHir{k: hirCat, subs: out}
}

func singleRune(h *patternHir) (rune, bool) {
	if h.k != hirLit {
		return 0, false
	}
	c, size := utf8.DecodeRuneInString(h.lit)
	return c, size == len(h.lit)
}

// hirAlternation is `Hir::alternation`: nested alternations flattened, single
// characters and classes made one class, a shared prefix taken out.
func hirAlternation(subs []*patternHir) *patternHir {
	var flat []*patternHir
	for _, s := range subs {
		if s.k == hirAlt {
			flat = append(flat, s.subs...)
		} else {
			flat = append(flat, s)
		}
	}
	switch len(flat) {
	case 0:
		return &patternHir{k: hirFail}
	case 1:
		return flat[0]
	}
	chars, classes, cats := true, true, true
	for _, h := range flat {
		_, single := singleRune(h)
		chars = chars && single
		classes = classes && h.k == hirSet
		cats = cats && h.k == hirCat
	}
	if chars || classes {
		var all []rune
		for _, h := range flat {
			if c, ok := singleRune(h); ok {
				all = append(all, c, c)
			}
			all = append(all, h.set...)
		}
		return hirClassOf(normalizeRanges(all))
	}
	if cats {
		common := len(flat[0].subs)
		for _, h := range flat[1:] {
			same := 0
			for same < common && same < len(h.subs) && sameHir(flat[0].subs[same], h.subs[same]) {
				same++
			}
			common = same
		}
		if common > 0 {
			rest := make([]*patternHir, len(flat))
			for i, h := range flat {
				rest[i] = hirConcat(h.subs[common:])
			}
			head := append(slices.Clone(flat[0].subs[:common]), hirAlternation(rest))
			return hirConcat(head)
		}
	}
	return &patternHir{k: hirAlt, subs: flat}
}

func hirRepetition(lo, hi int64, sub *patternHir) *patternHir {
	// spec: what can only match the empty string is repeated at most once, as
	// the crate rewrites it — `(?:){4000000000}` is one empty match.
	if sub.matchesOnlyEmpty() {
		lo = min(lo, 1)
		if hi == -1 || hi > 1 {
			hi = 1
		}
	}
	switch {
	case lo == 0 && hi == 0:
		return &patternHir{k: hirEmpty}
	case lo == 1 && hi == 1:
		return sub
	}
	return &patternHir{k: hirRep, min: lo, max: hi, sub: sub}
}

func (n *patternNode) hir() *patternHir {
	switch n.t {
	case nodeLit:
		return &patternHir{k: hirLit, lit: string(n.c)}
	case nodeSet:
		return hirClassOf(n.set)
	case nodeAssert:
		return &patternHir{k: hirLook, look: n.look}
	case nodeCap:
		return &patternHir{k: hirCap, sub: n.kids[0].hir()}
	case nodeRep:
		return hirRepetition(n.min, n.max, n.kids[0].hir())
	case nodeCat, nodeAlt:
		subs := make([]*patternHir, len(n.kids))
		for i, k := range n.kids {
			subs[i] = k.hir()
		}
		if n.t == nodeCat {
			return hirConcat(subs)
		}
		return hirAlternation(subs)
	}
	return &patternHir{k: hirEmpty}
}

// ─── size: the states regex-automata would build, counted ───────────────────

// utf8Sequences appends the byte sequences of the characters lo–hi, each a run
// of byte ranges [s0, e0, s1, e1, …] (`regex_syntax::utf8::Utf8Sequences`).
func utf8Sequences(lo, hi rune, out [][]byte) [][]byte {
	stack := [][2]rune{{lo, hi}}
	for len(stack) > 0 {
		s, e := stack[len(stack)-1][0], stack[len(stack)-1][1]
		stack = stack[:len(stack)-1]
	narrow:
		for {
			if s <= surrogateHi && e >= surrogateLo {
				stack = append(stack, [2]rune{surrogateHi + 1, e})
				e = surrogateLo - 1
				continue
			}
			if s > e {
				break
			}
			for _, top := range [3]rune{0x7F, 0x7FF, 0xFFFF} {
				if s <= top && top < e {
					stack = append(stack, [2]rune{top + 1, e})
					e = top
					continue narrow
				}
			}
			if e <= 0x7F {
				out = append(out, []byte{byte(s), byte(e)})
				break
			}
			for i := 1; i < 4; i++ {
				m := rune(1)<<(6*i) - 1
				if s&^m != e&^m {
					if s&m != 0 {
						stack = append(stack, [2]rune{(s | m) + 1, e})
						e = s | m
						continue narrow
					}
					if e&m != m {
						stack = append(stack, [2]rune{e &^ m, e})
						e = (e &^ m) - 1
						continue narrow
					}
				}
			}
			var from, to [4]byte
			n := utf8.EncodeRune(from[:], s)
			utf8.EncodeRune(to[:], e)
			seq := make([]byte, 0, 2*n)
			for i := 0; i < n; i++ {
				seq = append(seq, from[i], to[i])
			}
			out = append(out, seq)
			break
		}
	}
	return out
}

const (
	// What the crate's builder accounts for a state, a transition of a sparse
	// state and an alternate of a union.
	stateBytes      = 32
	transitionBytes = 8
	alternateBytes  = 4
	// The slots of the suffix caches of the two UTF-8 compilers; last writer wins.
	forwardSlots = 10000
	reverseSlots = 1000
)

type forwardSlot struct {
	stamp, id int
	key       []int
}

type reverseSlot struct {
	stamp, id, from, byteRange int
}

// sizeCounter is the crate's NFA compiler keeping only what its size depends
// on.
type sizeCounter struct {
	reverse bool
	bytes   int
	unions  []bool // which states are unions: a patch adds an alternate to one
	forward []forwardSlot
	back    []reverseSlot
	stamp   int
}

type stateRef struct{ start, end int }

func (s *sizeCounter) grow(n int) {
	s.bytes += n
	if s.bytes > patternSizeLimit {
		refusePattern()
	}
}

func (s *sizeCounter) add(union bool, heap int) int {
	s.unions = append(s.unions, union)
	s.grow(stateBytes + heap)
	return len(s.unions) - 1
}

func (s *sizeCounter) patch(from int) {
	if s.unions[from] {
		s.grow(alternateBytes)
	}
}

func (s *sizeCounter) empty() stateRef {
	id := s.add(false, 0)
	return stateRef{id, id}
}

// build counts a whole automaton, as `Compiler::compile` builds it.
func (s *sizeCounter) build(h *patternHir) {
	var prefix stateRef
	if h.anchored(s.reverse) {
		prefix = s.empty()
	} else {
		// `(?s-u:.)*?` in front of a pattern that may start anywhere.
		union := s.add(true, 0)
		end := s.add(false, 0)
		s.add(false, transitionBytes)
		s.patch(union)
		s.patch(end)
		prefix = stateRef{union, union}
	}
	// Only the forward automaton records groups, the outermost one included.
	var one stateRef
	if s.reverse {
		one = s.compile(h)
	} else {
		one = s.capture(h)
	}
	s.add(false, 0) // the match state
	s.patch(one.end)
	s.patch(prefix.end)
}

func (s *sizeCounter) capture(h *patternHir) stateRef {
	start := s.add(false, 0)
	inner := s.compile(h)
	end := s.add(false, 0)
	s.patch(start)
	s.patch(inner.end)
	return stateRef{start, end}
}

func (s *sizeCounter) compile(h *patternHir) stateRef {
	switch h.k {
	case hirLit:
		// One state a byte.
		ref := s.empty()
		for i := 1; i < len(h.lit); i++ {
			ref.end = s.add(false, 0)
		}
		return ref
	case hirSet:
		return s.class(h)
	case hirRep:
		return s.repetition(h)
	case hirCap:
		if s.reverse {
			return s.compile(h.sub)
		}
		return s.capture(h.sub)
	case hirCat:
		return s.concat(int64(len(h.subs)), func(i int64) *patternHir { return h.subs[i] })
	case hirAlt:
		return s.alternation(h.subs)
	}
	return s.empty()
}

// concat counts the pieces in the order the automaton reads them.
func (s *sizeCounter) concat(n int64, piece func(int64) *patternHir) stateRef {
	if n == 0 {
		return s.empty()
	}
	var ref stateRef
	for k := int64(0); k < n; k++ {
		i := k
		if s.reverse {
			i = n - 1 - k
		}
		next := s.compile(piece(i))
		if k == 0 {
			ref = next
		} else {
			s.patch(ref.end)
			ref.end = next.end
		}
	}
	return ref
}

func (s *sizeCounter) alternation(subs []*patternHir) stateRef {
	literals := 0
	for _, h := range subs {
		if h.k == hirLit {
			literals++
		}
	}
	if literals > 1 && literals == len(subs) {
		return s.literalTrie(subs)
	}
	first := s.compile(subs[0])
	second := s.compile(subs[1])
	union := s.add(true, 0)
	end := s.add(false, 0)
	s.patch(union)
	s.patch(first.end)
	s.patch(union)
	s.patch(second.end)
	for _, h := range subs[2:] {
		next := s.compile(h)
		s.patch(union)
		s.patch(next.end)
	}
	return stateRef{union, end}
}

type trieState struct {
	bytes        []byte
	next, chunks []int
}

// literalTrie counts an alternation of literals (`LiteralTrie`).
func (s *sizeCounter) literalTrie(subs []*patternHir) stateRef {
	states := []trieState{{}}
	for _, h := range subs {
		at := 0
		for k := 0; k < len(h.lit); k++ {
			b := h.lit[k]
			if s.reverse {
				b = h.lit[len(h.lit)-1-k]
			}
			st := &states[at]
			i := 0
			if len(st.chunks) > 0 {
				i = st.chunks[len(st.chunks)-1]
			}
			for i < len(st.bytes) && st.bytes[i] < b {
				i++
			}
			if i < len(st.bytes) && st.bytes[i] == b {
				at = st.next[i]
			} else {
				st.bytes = slices.Insert(st.bytes, i, b)
				st.next = slices.Insert(st.next, i, len(states))
				at = len(states)
				states = append(states, trieState{})
			}
		}
		// A match closes the transitions added so far into a chunk of their own.
		if st := &states[at]; len(st.bytes) != 0 || len(st.chunks) == 0 {
			st.chunks = append(st.chunks, len(st.bytes))
		}
	}
	end := s.add(false, 0)
	var compileState func(int) int
	compileState = func(index int) int {
		st := &states[index]
		alternates, from := 0, 0
		for chunk := 0; chunk <= len(st.chunks); chunk++ {
			to := len(st.bytes)
			if chunk < len(st.chunks) {
				to = st.chunks[chunk]
			}
			if chunk > 0 {
				alternates++ // the end of a literal that stops here
			}
			for i := from; i < to; i++ {
				if len(states[st.next[i]].bytes) > 0 {
					compileState(st.next[i])
				}
			}
			switch width := to - from; {
			case width == 1:
				s.add(false, 0)
				alternates++
			case width > 1:
				s.add(false, width*transitionBytes)
				alternates++
			}
			from = to
		}
		return s.add(true, alternates*alternateBytes)
	}
	return stateRef{compileState(0), end}
}

func (s *sizeCounter) repetition(h *patternHir) stateRef {
	lo, hi, sub := h.min, h.max, h.sub
	if lo == 0 && hi == 1 {
		union := s.add(true, 0)
		inner := s.compile(sub)
		empty := s.add(false, 0)
		s.patch(union)
		s.patch(union)
		s.patch(inner.end)
		return stateRef{union, empty}
	}
	if hi == -1 {
		return s.atLeast(sub, lo)
	}
	prefix := s.concat(lo, func(int64) *patternHir { return sub })
	if lo == hi {
		return prefix
	}
	empty := s.add(false, 0)
	previous := prefix.end
	for i := lo; i < hi; i++ {
		union := s.add(true, 0)
		inner := s.compile(sub)
		s.patch(previous)
		s.patch(union)
		s.patch(union)
		previous = inner.end
	}
	s.patch(previous)
	return stateRef{prefix.start, empty}
}

func (s *sizeCounter) atLeast(sub *patternHir, n int64) stateRef {
	switch n {
	case 0:
		if least, ok := sub.minimumLength(); ok && least > 0 {
			union := s.add(true, 0)
			inner := s.compile(sub)
			s.patch(union)
			s.patch(inner.end)
			return stateRef{union, union}
		}
		inner := s.compile(sub)
		plus := s.add(true, 0)
		s.patch(inner.end)
		s.patch(plus)
		question := s.add(true, 0)
		empty := s.add(false, 0)
		s.patch(question)
		s.patch(question)
		s.patch(plus)
		return stateRef{question, empty}
	case 1:
		inner := s.compile(sub)
		union := s.add(true, 0)
		s.patch(inner.end)
		s.patch(union)
		return stateRef{inner.start, union}
	}
	prefix := s.concat(n-1, func(int64) *patternHir { return sub })
	last := s.compile(sub)
	union := s.add(true, 0)
	s.patch(prefix.end)
	s.patch(last.end)
	s.patch(union)
	return stateRef{prefix.start, union}
}

func (s *sizeCounter) class(h *patternHir) stateRef {
	if h.set[len(h.set)-1] <= 0x7F {
		end := s.add(false, 0)
		return stateRef{s.add(false, len(h.set)/2*transitionBytes), end}
	}
	// perf: a class under `{1000}` is compiled a thousand times from one list.
	if h.seqs == nil {
		for i := 0; i < len(h.set); i += 2 {
			h.seqs = utf8Sequences(h.set[i], h.set[i+1], h.seqs)
		}
	}
	s.stamp++
	if s.reverse {
		return s.classReversed(h.seqs)
	}
	return s.classForward(h.seqs)
}

const fnvOffset, fnvPrime = uint64(0xcbf29ce484222325), uint64(0x100000001B3)

// classForward counts Daciuk's construction over the sorted byte sequences,
// with a bounded cache of the states already built (`Utf8Compiler`).
func (s *sizeCounter) classForward(seqs [][]byte) stateRef {
	if s.forward == nil {
		s.forward = make([]forwardSlot, forwardSlots)
	}
	target := s.add(false, 0)
	// A state not built yet: its transitions (start, end, next) and the range
	// of the one still open.
	type pending struct {
		trans      []int
		start, end int
	}
	nodes := []pending{{start: -1}}
	compile := func(key []int) int {
		hash := fnvOffset
		for _, v := range key {
			hash = (hash ^ uint64(v)) * fnvPrime
		}
		slot := &s.forward[hash%forwardSlots]
		if slot.stamp == s.stamp && slices.Equal(slot.key, key) {
			return slot.id
		}
		id := s.add(false, len(key)/3*transitionBytes)
		*slot = forwardSlot{s.stamp, id, key}
		return id
	}
	freeze := func(at, next int) {
		if n := &nodes[at]; n.start != -1 {
			n.trans = append(n.trans, n.start, n.end, next)
			n.start = -1
		}
	}
	compileFrom := func(from int) {
		next := target
		for from+1 < len(nodes) {
			at := len(nodes) - 1
			freeze(at, next)
			key := nodes[at].trans
			nodes = nodes[:at]
			next = compile(key)
		}
		freeze(len(nodes)-1, next)
	}
	for _, seq := range seqs {
		length, shared := len(seq)/2, 0
		for shared < length && shared < len(nodes) &&
			nodes[shared].start == int(seq[2*shared]) && nodes[shared].end == int(seq[2*shared+1]) {
			shared++
		}
		compileFrom(shared)
		top := &nodes[len(nodes)-1]
		top.start, top.end = int(seq[2*shared]), int(seq[2*shared+1])
		for i := shared + 1; i < length; i++ {
			nodes = append(nodes, pending{start: int(seq[2*i]), end: int(seq[2*i+1])})
		}
	}
	compileFrom(0)
	return stateRef{compile(nodes[0].trans), target}
}

// classReversed counts one path a sequence, sharing what the cache of
// suffixes still remembers (`c_unicode_class_reverse_with_suffix`).
func (s *sizeCounter) classReversed(seqs [][]byte) stateRef {
	if s.back == nil {
		s.back = make([]reverseSlot, reverseSlots)
	}
	union := s.add(true, 0)
	end := s.add(false, 0)
	for _, seq := range seqs {
		from := end
		for i := 0; i < len(seq); i += 2 {
			hash := fnvOffset
			for _, v := range [3]uint64{uint64(from), uint64(seq[i]), uint64(seq[i+1])} {
				hash = (hash ^ v) * fnvPrime
			}
			slot := &s.back[hash%reverseSlots]
			byteRange := int(seq[i])<<8 | int(seq[i+1])
			if slot.stamp == s.stamp && slot.from == from && slot.byteRange == byteRange {
				from = slot.id
				continue
			}
			id := s.add(false, 0)
			*slot = reverseSlot{s.stamp, id, from, byteRange}
			from = id
		}
		s.patch(union)
	}
	return stateRef{union, end}
}

// ─── program and match ──────────────────────────────────────────────────────

const (
	instChar   = iota // a: the code point
	instSet           // a: the index of its set
	instSplit         // on to a and to b
	instJmp           // on to a
	instAssert        // a: the look
	instFail
	instMatch
	instRun // a: the index of its counted class
)

// shortRun is the longest count written out copy by copy.
const shortRun = 32

// countedRun is `x{min,max}` of one class: max -1 is unbounded.
type countedRun struct {
	set      int32
	min, max int
}

type patternInst struct {
	op   uint8
	a, b int32
}

type patternSet struct {
	ascii  [2]uint64
	ranges []rune
}

func (s *patternSet) has(c rune) bool {
	if c < 128 {
		return s.ascii[c>>6]&(1<<(c&63)) != 0
	}
	return rangesContain(s.ranges, c)
}

// linearPattern is a compiled `[pattern]`; it does not change once built, so
// goroutines may share one.
type linearPattern struct {
	prog     []patternInst
	sets     []patternSet
	runs     []countedRun
	setIDs   map[*patternHir]int32
	anchored bool
	// A value shorter than this cannot hold a match: a long counted repeat
	// would otherwise be stepped through for nothing.
	minLen int64
}

func (p *linearPattern) emit(op uint8, a int32) int {
	p.prog = append(p.prog, patternInst{op: op, a: a})
	return len(p.prog) - 1
}

func (p *linearPattern) here() int32 { return int32(len(p.prog)) }

// setID is the index of the set of a class or of one literal character.
func (p *linearPattern) setID(h *patternHir) int32 {
	if id, ok := p.setIDs[h]; ok {
		return id
	}
	ranges := h.set
	if c, ok := singleRune(h); ok {
		ranges = []rune{c, c}
	}
	set := patternSet{ranges: ranges}
	for c := rune(0); c < 128; c++ {
		if rangesContain(ranges, c) {
			set.ascii[c>>6] |= 1 << (c & 63)
		}
	}
	id := int32(len(p.sets))
	p.sets = append(p.sets, set)
	p.setIDs[h] = id
	return id
}

func (p *linearPattern) node(h *patternHir) {
	switch h.k {
	case hirFail:
		p.emit(instFail, 0)
	case hirLit:
		for _, c := range h.lit {
			p.emit(instChar, c)
		}
	case hirSet:
		p.emit(instSet, p.setID(h))
	case hirLook:
		p.emit(instAssert, int32(h.look))
	case hirCap:
		p.node(h.sub)
	case hirCat:
		for _, s := range h.subs {
			p.node(s)
		}
	case hirAlt:
		var jumps []int
		for i, s := range h.subs {
			if i == len(h.subs)-1 {
				p.node(s)
				break
			}
			split := p.emit(instSplit, 0)
			p.prog[split].a = p.here()
			p.node(s)
			jumps = append(jumps, p.emit(instJmp, 0))
			p.prog[split].b = p.here()
		}
		for _, j := range jumps {
			p.prog[j].a = p.here()
		}
	case hirRep:
		// perf: copies of `a{100000}` are all live at once against a run of
		// `a`, which is value × count; one counting instruction is not.
		_, single := singleRune(h.sub)
		if (single || h.sub.k == hirSet) && max(h.min, h.max) > shortRun {
			p.runs = append(p.runs, countedRun{set: p.setID(h.sub), min: int(h.min), max: int(h.max)})
			p.emit(instRun, int32(len(p.runs)-1))
			return
		}
		for i := int64(0); i < h.min; i++ {
			p.node(h.sub)
		}
		if h.max == -1 {
			split := p.emit(instSplit, 0)
			p.prog[split].a = p.here()
			p.node(h.sub)
			p.emit(instJmp, int32(split))
			p.prog[split].b = p.here()
			return
		}
		var exits []int
		for i := h.min; i < h.max; i++ {
			split := p.emit(instSplit, 0)
			p.prog[split].a = p.here()
			exits = append(exits, split)
			p.node(h.sub)
		}
		for _, s := range exits {
			p.prog[s].b = p.here()
		}
	}
}

// compileLinearPattern is the pattern compiled, or nil when the `regex` crate
// would refuse it, for its syntax or for its size.
func compileLinearPattern(source string) (compiled *linearPattern) {
	defer func() {
		if x := recover(); x != nil {
			if _, ok := x.(patternRefused); !ok {
				panic(x)
			}
			compiled = nil
		}
	}()
	r := &patternReader{p: []rune(source), flags: patternFlags{u: true}}
	tree := r.alternation()
	if !r.eof() {
		refusePattern() // a `)` nothing opened
	}
	h := tree.hir()
	// The crate builds the automaton forward and reversed; either one over the
	// limit refuses the pattern.
	(&sizeCounter{}).build(h)
	(&sizeCounter{reverse: true}).build(h)
	p := &linearPattern{setIDs: map[*patternHir]int32{}, anchored: h.anchored(false)}
	// spec: the crate has no minimum for an alternation with a branch that
	// cannot match, whatever the other branches take.
	if least, ok := h.minimumLength(); ok {
		p.minLen = least
	}
	p.node(h)
	p.emit(instMatch, 0)
	p.setIDs = nil
	return p
}

func isASCIIWord(c rune) bool { return isASCIILetter(c) || isASCIIDigit(c) || c == '_' }

func isWordRune(c rune) bool {
	if c < 128 {
		return isASCIIWord(c)
	}
	return rangesContain(patternSets["perl_word"], c)
}

// lookHolds reports whether an assertion holds between prev and next, each -1
// at an end of the text.
func lookHolds(look int, prev, next rune) bool {
	switch look {
	case lookTextStart:
		return prev == -1
	case lookTextEnd:
		return next == -1
	case lookLineStart:
		return prev == -1 || prev == '\n'
	case lookLineEnd:
		return next == -1 || next == '\n'
	// `\r\n` is one line break: nothing starts or ends inside it.
	case lookLineStartCRLF:
		return prev == -1 || prev == '\n' || (prev == '\r' && next != '\n')
	case lookLineEndCRLF:
		return next == -1 || next == '\r' || (next == '\n' && prev != '\r')
	}
	word := isWordRune
	if look&lookASCII != 0 {
		word = isASCIIWord
	}
	before := prev != -1 && word(prev)
	after := next != -1 && word(next)
	switch look &^ lookASCII {
	case lookWord:
		return before != after
	case lookNotWord:
		return before == after
	case lookWordStart:
		return !before && after
	case lookWordEnd:
		return before && !after
	case lookWordStartHalf:
		return !before
	}
	return !after
}

// patternRun is the scratch of one match.
type patternRun struct {
	p          *linearPattern
	mark       []int // the step an instruction was last expanded in
	list       []int32
	stack      []int32
	step       int
	prev, next rune
	pos        int     // characters read
	entries    [][]int // per counted run, where its live threads entered
}

// follow expands jumps, splits and assertions from pc; the character steps it
// reaches join r.list. True when it reaches the end of the program.
func (r *patternRun) follow(pc int32) bool {
	r.stack = append(r.stack[:0], pc)
	for len(r.stack) > 0 {
		at := r.stack[len(r.stack)-1]
		r.stack = r.stack[:len(r.stack)-1]
		// A run takes a new entry even when it is already live in this step.
		if in := r.p.prog[at]; in.op == instRun {
			r.enter(at, in.a)
			continue
		}
		if r.mark[at] == r.step {
			continue
		}
		r.mark[at] = r.step
		switch in := r.p.prog[at]; in.op {
		case instChar, instSet:
			r.list = append(r.list, at)
		case instJmp:
			r.stack = append(r.stack, in.a)
		case instSplit:
			r.stack = append(r.stack, in.b, in.a)
		case instAssert:
			if lookHolds(int(in.a), r.prev, r.next) {
				r.stack = append(r.stack, at+1)
			}
		case instMatch:
			return true
		}
	}
	return false
}

func (r *patternRun) enter(at, id int32) {
	run, q := r.p.runs[id], r.entries[id]
	if n := len(q); n > 0 && (q[n-1] == r.pos || run.max == -1) {
		// Unbounded, the oldest entry answers for every later one.
		return
	} else if n == 0 {
		r.list = append(r.list, at)
	}
	r.entries[id] = append(q, r.pos)
	if run.min == 0 {
		r.stack = append(r.stack, at+1)
	}
}

// resume carries a counted run into the next step, leaving it when its oldest
// thread has read enough.
func (r *patternRun) resume(at int32) bool {
	id := r.p.prog[at].a
	run, q := r.p.runs[id], r.entries[id]
	for len(q) > 0 && run.max != -1 && r.pos-q[0] > run.max {
		q = q[1:]
	}
	r.entries[id] = q
	if len(q) == 0 {
		return false
	}
	r.list = append(r.list, at)
	return r.pos-q[0] >= run.min && r.follow(at+1)
}

// matches reports whether `value` contains a match (`Regex::is_match`).
func (p *linearPattern) matches(value string) bool {
	if int64(len(value)) < p.minLen {
		return false
	}
	r := patternRun{p: p, mark: make([]int, len(p.prog)), entries: make([][]int, len(p.runs)), prev: -1}
	var threads, live []int32
	for i := 0; ; {
		next, size := rune(-1), 0
		if i < len(value) {
			next, size = utf8.DecodeRuneInString(value[i:])
		}
		r.next = next
		r.step++
		r.list = r.list[:0]
		for _, pc := range live {
			if r.resume(pc) {
				return true
			}
		}
		for _, pc := range threads {
			if r.follow(pc) {
				return true
			}
		}
		// Unanchored, a thread starts at every position.
		if (i == 0 || !p.anchored) && r.follow(0) {
			return true
		}
		if next == -1 || (len(r.list) == 0 && p.anchored) {
			return false
		}
		threads, live = threads[:0], live[:0]
		for _, pc := range r.list {
			switch in := p.prog[pc]; {
			case in.op == instRun:
				if p.sets[p.runs[in.a].set].has(next) {
					live = append(live, pc)
				} else {
					r.entries[in.a] = r.entries[in.a][:0]
				}
			case (in.op == instChar && in.a == next) || (in.op == instSet && p.sets[in.a].has(next)):
				threads = append(threads, pc+1)
			}
		}
		r.prev = next
		r.pos++
		i += size
	}
}
