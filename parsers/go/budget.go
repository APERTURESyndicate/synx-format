package synx

import (
	"math"
	"strings"
)

// maxResolveExpansionBytes: the most the markers of one top-level Resolve may
// add to a document — copies made by `:alias`, `:ref`, `:spam` and `:inherit`,
// and text built by `{…}`, `:replace`, `:join`, `:format` and `:prompt`. The
// prices are synx-core's, so both stop on the same value.
//
// safety: each of them can multiply what it reads; 413 bytes of templates grew
// to 503 MiB, and a chain of 2000 `:inherit` to 18 MB of output.
const maxResolveExpansionBytes = 64 * 1024 * 1024

// splitSeparator is what `:split` in this chain cuts at.
func splitSeparator(markers []string) string {
	if d, ok := markerArg(markers, markerIndex(markers, "split"), 1); ok {
		return delimiterFromKeyword(d)
	}
	return ","
}

// splitCost is what the items of a copied `key:split` text will cost. The text
// may be one of a list or a group that `:random`, `:geo` or `:i18n` picks from
// first, or a default in the chain itself: the longest counts.
//
// safety: `:split` charges what the chain copied, and an inherited text was
// copied before any chain ran: 500 children of one 100 KB list took 750 MB.
func splitCost(v Value, m *Meta) int {
	if markerIndex(m.Markers, "split") < 0 {
		return 0
	}
	sep := splitSeparator(m.Markers)
	count := func(text string) int {
		n := 0
		for _, part := range strings.Split(text, sep) {
			if strings.TrimSpace(part) != "" {
				n++
			}
		}
		return n
	}
	var most func(v Value) int
	most = func(v Value) int {
		n := 0
		switch x := v.(type) {
		case StringValue:
			n = count(x.V)
		case ArrayValue:
			for _, item := range x.V {
				n = max(n, most(item))
			}
		case ObjectValue:
			if x.V != nil {
				for _, p := range x.V.pairs {
					n = max(n, most(p.Value))
				}
			}
		}
		return n
	}
	n := most(v)
	for _, text := range m.Markers {
		n = max(n, count(text))
	}
	return n * valueCost
}

// valueCost is what one copied value costs, text aside.
const valueCost = 128

const limitErr = "LIMIT_ERR: resolution budget exceeded"

const nestingErr = "NESTING_ERR: maximum object nesting depth exceeded"

// charge takes `bytes` from the expansion budget; false once it is spent.
func (s *resolveShared) charge(bytes int) bool {
	if bytes <= maxResolveExpansionBytes-s.expansion {
		s.expansion += bytes
		return true
	}
	s.expansion = maxResolveExpansionBytes
	return false
}

// spend marks the budget as used up.
func (s *resolveShared) spend() { s.charge(math.MaxInt) }

func (s *resolveShared) room() int { return maxResolveExpansionBytes - s.expansion }

// valueCostWithin is what copying `v` costs and how many levels of objects and
// lists it nests; false as soon as the cost passes `room`, without measuring
// the rest (every further copy of a large group used to be measured whole).
func valueCostWithin(v Value, room int) (cost, nesting int, ok bool) {
	left := room
	var walk func(Value) (int, bool)
	walk = func(v Value) (int, bool) {
		own := valueCost
		switch x := v.(type) {
		case StringValue:
			own += len(x.V)
		case SecretValue:
			own += len(x.V)
		}
		if own > left {
			return 0, false
		}
		left -= own
		depth := 0
		switch x := v.(type) {
		case ArrayValue:
			for _, item := range x.V {
				d, ok := walk(item)
				if !ok {
					return 0, false
				}
				depth = max(depth, d)
			}
			return depth + 1, true
		case ObjectValue:
			if x.V != nil {
				for _, p := range x.V.pairs {
					if len(p.Key) > left {
						return 0, false
					}
					left -= len(p.Key)
					d, ok := walk(p.Value)
					if !ok {
						return 0, false
					}
					depth = max(depth, d)
				}
			}
			return depth + 1, true
		}
		return 0, true
	}
	nesting, ok = walk(v)
	return room - left, nesting, ok
}

// budgetedCopy is a copy of `v` for a marker to place in an object `depth`
// levels below the root, or the error it leaves instead. The budget is asked
// before the depth, as in the reference.
func (s *resolveShared) budgetedCopy(v Value, depth int) Value {
	cost, nesting, ok := valueCostWithin(v, s.room())
	if !ok {
		s.spend()
		return String(limitErr)
	}
	if depth+nesting >= MaxResolveDepth {
		return String(nestingErr)
	}
	if !s.charge(cost) {
		return String(limitErr)
	}
	return CloneValue(v)
}

// placedDocument readies a value read from a file for an object `depth` levels
// below the root: refused when it would nest past MaxResolveDepth, and under
// `:secret` masked leaf by leaf.
func placedDocument(v Value, depth int, secret bool) Value {
	if _, nesting, _ := valueCostWithin(v, math.MaxInt); depth+nesting >= MaxResolveDepth {
		return String(nestingErr)
	}
	if secret {
		return maskSecretValue(v)
	}
	return v
}

// metaCost is what copying one key's declarations costs.
func metaCost(key string, m *Meta) int {
	cost := 2*valueCost + len(key) + len(m.TypeHint)
	for _, s := range m.Markers {
		cost += 24 + len(s)
	}
	for _, s := range m.Args {
		cost += 24 + len(s)
	}
	if c := m.Constraints; c != nil {
		if c.hasTypeName() {
			cost += 24 + len(c.TypeName)
		}
		if c.hasPattern() {
			cost += 24 + len(c.Pattern)
		}
		for _, s := range c.EnumValues {
			cost += 24 + len(s)
		}
	}
	return cost
}

// metaMapCost is what copying one object's declarations costs.
func metaMapCost(mm *MetaMap) int {
	cost := valueCost
	for key, m := range mm.items {
		cost += metaCost(key, m)
	}
	return cost
}
