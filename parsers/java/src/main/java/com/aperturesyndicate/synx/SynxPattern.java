package com.aperturesyndicate.synx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A compiled {@code [pattern:…]}: the dialect of the Rust {@code regex} crate synx-core checks
 * patterns with, matched in time linear in the value.
 *
 * <p>why: {@code java.util.regex} backtracks and reads another dialect. A pattern synx-core does
 * not compile is not checked there, so every gap was a value accepted by one implementation and
 * refused by the other. This reads a pattern as {@code regex-syntax} does, refuses what the crate
 * refuses (its 10 MiB automaton limit included) and runs a Thompson NFA over code points.
 *
 * <p>Immutable once compiled: every run keeps its own scratch, so one instance serves any thread.
 */
final class SynxPattern {
    /** why: no pattern under the crate's size limit comes near this; past it the count was wrong. */
    private static final int MAX_PROGRAM = 1_000_000;

    private static final int CHAR = 0, SET = 1, SPLIT = 2, JMP = 3, ASSERT = 4, MATCH = 5;

    private static final int TEXT_START = 0, TEXT_END = 1, LINE_START = 2, LINE_END = 3,
            LINE_START_CRLF = 4, LINE_END_CRLF = 5, WORD = 6, NOT_WORD = 7, WORD_START = 8,
            WORD_END = 9, WORD_START_HALF = 10, WORD_END_HALF = 11;
    /** Added to a word assertion under {@code (?-u)}: a word character is {@code [0-9A-Za-z_]}. */
    private static final int ASCII = 16;

    private final int[] op;
    private final int[] a;
    private final int[] b;
    private final int[][] sets;
    private final boolean anchored;
    /** No assertion but the two ends of the text: a step inside the text reads no neighbour. */
    private final boolean textAssertsOnly;

    private SynxPattern(Program p, boolean anchored) {
        op = Arrays.copyOf(p.op, p.size);
        a = Arrays.copyOf(p.a, p.size);
        b = Arrays.copyOf(p.b, p.size);
        sets = Arrays.copyOf(p.sets, p.size);
        this.anchored = anchored;
        boolean textOnly = true;
        for (int i = 0; i < op.length; i++) {
            if (op[i] == ASSERT && a[i] != TEXT_START && a[i] != TEXT_END) textOnly = false;
        }
        textAssertsOnly = textOnly;
    }

    /** Instructions of the program: what a cache pays for keeping it. */
    int size() {
        return op.length;
    }

    /** The pattern compiled, or null when the {@code regex} crate would refuse it. */
    static SynxPattern compile(String source) {
        try {
            Node tree = new Parser(source.codePoints().toArray()).parse();
            if (exceedsSizeLimit(tree)) return null;
            Program program = new Program();
            program.node(tree);
            program.emit(MATCH, 0, 0, null);
            return new SynxPattern(program, startsAnchored(tree));
        } catch (Refused e) {
            return null;
        }
    }

    private static final class Refused extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Refused() {
            super(null, null, false, false);
        }
    }

    // ─── Matching ─────────────────────────────────────────────

    /** Whether the pattern matches anywhere in {@code text} (Rust {@code Regex::is_match}). */
    boolean matches(String text) {
        int[] cps = text.codePoints().toArray();
        Threads current = new Threads(op.length);
        Threads next = new Threads(op.length);
        int[] stack = new int[2 * op.length + 2];
        int pos = 0;
        if (close(current, stack, 0, cps, 0)) return true;
        // perf: a long value under a long counted repetition is thousands of threads a character;
        // remembering where each set of them goes makes that one lookup.
        if (textAssertsOnly && cps.length > 256) {
            pos = new Memo(current, next, stack, cps).run();
            if (pos < 0) return true;
        }
        for (; pos < cps.length; pos++) {
            if (current.size == 0 && anchored) return false;
            next.size = 0;
            int c = cps[pos];
            for (int k = 0; k < current.size; k++) {
                int pc = current.dense[k];
                if (reads(pc, c) && close(next, stack, pc + 1, cps, pos + 1)) return true;
            }
            if (!anchored && close(next, stack, 0, cps, pos + 1)) return true;
            Threads swap = current;
            current = next;
            next = swap;
        }
        return false;
    }

    private boolean reads(int pc, int c) {
        if (op[pc] == CHAR) return a[pc] == c;
        return op[pc] == SET && contains(sets[pc], c);
    }

    /** Add {@code start} and all it reaches without reading; true when that is the end of the program. */
    private boolean close(Threads set, int[] stack, int start, int[] cps, int pos) {
        int top = 0;
        stack[top++] = start;
        while (top > 0) {
            int pc = stack[--top];
            int at = set.sparse[pc];
            if (at < set.size && set.dense[at] == pc) continue;
            set.sparse[pc] = set.size;
            set.dense[set.size++] = pc;
            switch (op[pc]) {
                case MATCH:
                    return true;
                case JMP:
                    stack[top++] = a[pc];
                    break;
                case SPLIT:
                    stack[top++] = b[pc];
                    stack[top++] = a[pc];
                    break;
                case ASSERT:
                    if (holds(a[pc], cps, pos)) stack[top++] = pc + 1;
                    break;
                default:
                    break;
            }
        }
        return false;
    }

    private static final class Threads {
        final int[] dense;
        final int[] sparse;
        int size;

        Threads(int n) {
            dense = new int[n];
            sparse = new int[n];
        }
    }

    /** The threads waiting at one position inside the text, and where each character took them. */
    private static final class State {
        final int[] pcs;
        final State[] ascii = new State[128];
        Map<Integer, State> other;

        State(int[] pcs) {
            this.pcs = pcs;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof State && Arrays.equals(pcs, ((State) o).pcs);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(pcs);
        }
    }

    /** One run's table of states: the same machine with its steps remembered, within a budget. */
    private final class Memo {
        private static final int MAX_STATES = 4096;
        private static final int MAX_HELD = 1 << 20;

        private final Threads current;
        private final Threads next;
        private final int[] stack;
        private final int[] cps;
        private final Map<State, State> states = new HashMap<>();
        private int held;

        Memo(Threads current, Threads next, int[] stack, int[] cps) {
            this.current = current;
            this.next = next;
            this.stack = stack;
            this.cps = cps;
        }

        /**
         * Step up to the last character. Returns -1 on a match, else the position to go on from,
         * with the threads of that position back in {@code current}.
         */
        int run() {
            State state = intern(current);
            int pos = 0;
            while (state != null && pos < cps.length - 1) {
                if (state.pcs.length == 0 && anchored) break;
                int c = cps[pos];
                State to = c < 128 ? state.ascii[c] : state.other == null ? null : state.other.get(c);
                if (to == null) {
                    next.size = 0;
                    for (int pc : state.pcs) {
                        if (reads(pc, c) && close(next, stack, pc + 1, cps, pos + 1)) return -1;
                    }
                    if (!anchored && close(next, stack, 0, cps, pos + 1)) return -1;
                    to = intern(next);
                    if (to == null) break;
                    if (c < 128) {
                        state.ascii[c] = to;
                    } else if (held < MAX_HELD) {
                        if (state.other == null) state.other = new HashMap<>();
                        state.other.put(c, to);
                        held += 8;
                    }
                }
                state = to;
                pos++;
            }
            if (state != null) {
                current.size = 0;
                for (int pc : state.pcs) {
                    current.sparse[pc] = current.size;
                    current.dense[current.size++] = pc;
                }
            }
            return pos;
        }

        /** The state of these threads, or null when the table is full. */
        private State intern(Threads threads) {
            int n = 0;
            int[] pcs = new int[threads.size];
            for (int k = 0; k < threads.size; k++) {
                int pc = threads.dense[k];
                if (op[pc] == CHAR || op[pc] == SET) pcs[n++] = pc;
            }
            State key = new State(Arrays.copyOf(pcs, n));
            Arrays.sort(key.pcs);
            State known = states.get(key);
            if (known != null) return known;
            if (states.size() >= MAX_STATES || held + n > MAX_HELD) return null;
            held += n;
            states.put(key, key);
            return key;
        }
    }

    private static boolean holds(int kind, int[] cps, int pos) {
        int prev = pos > 0 ? cps[pos - 1] : -1;
        int next = pos < cps.length ? cps[pos] : -1;
        boolean ascii = (kind & ASCII) != 0;
        int k = kind & (ASCII - 1);
        switch (k) {
            case TEXT_START: return prev == -1;
            case TEXT_END: return next == -1;
            case LINE_START: return prev == -1 || prev == '\n';
            case LINE_END: return next == -1 || next == '\n';
            // `\r\n` is one line break: nothing starts or ends inside it.
            case LINE_START_CRLF: return prev == -1 || prev == '\n' || (prev == '\r' && next != '\n');
            case LINE_END_CRLF: return next == -1 || next == '\r' || (next == '\n' && prev != '\r');
            default: break;
        }
        boolean before = prev >= 0 && isWord(prev, ascii);
        boolean after = next >= 0 && isWord(next, ascii);
        switch (k) {
            case WORD: return before != after;
            case NOT_WORD: return before == after;
            case WORD_START: return !before && after;
            case WORD_END: return before && !after;
            case WORD_START_HALF: return !before;
            default: return !after;
        }
    }

    private static boolean isWord(int c, boolean ascii) {
        if (c < 128) return isAsciiLetter(c) || isAsciiDigit(c) || c == '_';
        return !ascii && contains(Sets.WORD, c);
    }

    private static boolean isAsciiDigit(int c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isAsciiLetter(int c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    // ─── Sets of code points ──────────────────────────────────
    // A set is sorted, disjoint, inclusive ranges: {lo0, hi0, lo1, hi1, …}.

    private static final int MAX_SCALAR = 0x10FFFF;

    private static boolean contains(int[] ranges, int c) {
        int lo = 0;
        int hi = ranges.length / 2 - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (c < ranges[2 * mid]) hi = mid - 1;
            else if (c > ranges[2 * mid + 1]) lo = mid + 1;
            else return true;
        }
        return false;
    }

    private static final class Ints {
        int[] v = new int[16];
        int n;

        void add(int x) {
            if (n == v.length) v = Arrays.copyOf(v, 2 * n);
            v[n++] = x;
        }

        void add(int lo, int hi) {
            add(lo);
            add(hi);
        }

        void addAll(int[] xs) {
            for (int x : xs) add(x);
        }

        int[] toArray() {
            return Arrays.copyOf(v, n);
        }
    }

    private static int[] normalize(int[] pairs) {
        if (pairs.length <= 2) return pairs;
        long[] order = new long[pairs.length / 2];
        for (int i = 0; i < order.length; i++) order[i] = ((long) pairs[2 * i] << 32) | pairs[2 * i + 1];
        Arrays.sort(order);
        Ints out = new Ints();
        for (long range : order) {
            int lo = (int) (range >>> 32);
            int hi = (int) range;
            if (out.n > 0 && lo <= out.v[out.n - 1] + 1) {
                out.v[out.n - 1] = Math.max(out.v[out.n - 1], hi);
            } else {
                out.add(lo, hi);
            }
        }
        return out.toArray();
    }

    private static int[] union(List<int[]> parts) {
        if (parts.size() == 1) return parts.get(0);
        Ints all = new Ints();
        for (int[] p : parts) all.addAll(p);
        return normalize(all.toArray());
    }

    private static int[] union(int[] x, int[] y) {
        return union(Arrays.asList(x, y));
    }

    /** Every scalar value outside {@code ranges}: the surrogates belong to neither side. */
    private static int[] complement(int[] ranges) {
        Ints out = new Ints();
        int next = 0;
        for (int i = 0; i <= ranges.length; i += 2) {
            int lo = next;
            int hi = i < ranges.length ? ranges[i] - 1 : MAX_SCALAR;
            if (i < ranges.length) next = ranges[i + 1] + 1;
            if (lo > hi) continue;
            if (hi < 0xD800 || lo > 0xDFFF) {
                out.add(lo, hi);
                continue;
            }
            if (lo < 0xD800) out.add(lo, 0xD7FF);
            if (hi > 0xDFFF) out.add(0xE000, hi);
        }
        return out.toArray();
    }

    private static int[] intersect(int[] x, int[] y) {
        Ints out = new Ints();
        int i = 0;
        int j = 0;
        while (i < x.length && j < y.length) {
            int lo = Math.max(x[i], y[j]);
            int hi = Math.min(x[i + 1], y[j + 1]);
            if (lo <= hi) out.add(lo, hi);
            if (x[i + 1] < y[j + 1]) i += 2;
            else j += 2;
        }
        return out.toArray();
    }

    private static int[] subtract(int[] x, int[] y) {
        return intersect(x, complement(y));
    }

    /** With every character equal to a member when case is ignored (Unicode simple folding). */
    private static int[] fold(int[] ranges) {
        int[][] entries = Sets.FOLD;
        Ints out = new Ints();
        out.addAll(ranges);
        for (int i = 0; i < ranges.length; i += 2) {
            int lo = 0;
            int hi = entries.length;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (entries[mid][0] < ranges[i]) lo = mid + 1;
                else hi = mid;
            }
            for (int e = lo; e < entries.length && entries[e][0] <= ranges[i + 1]; e++) {
                for (int k = 1; k < entries[e].length; k++) out.add(entries[e][k], entries[e][k]);
            }
        }
        return normalize(out.toArray());
    }

    /** All {@code (?i-u)} folds: the two cases of the ASCII letters. */
    private static int[] foldAscii(int[] ranges) {
        Ints out = new Ints();
        out.addAll(ranges);
        for (int c = 'A'; c <= 'Z'; c++) {
            if (contains(ranges, c) || contains(ranges, c + 32)) {
                out.add(c, c);
                out.add(c + 32, c + 32);
            }
        }
        return normalize(out.toArray());
    }

    /** The crate's tables, decoded when first asked for. */
    private static final class Sets {
        private static final Map<String, int[]> DECODED = new java.util.concurrent.ConcurrentHashMap<>();
        static final int[] WORD = named("word");
        static final int[] DIGIT = named("gc:Decimal_Number");
        static final int[] SPACE = named("bool:White_Space");
        static final int[] ALPHABETIC = named("bool:Alphabetic");
        static final int[] NUMBER = named("gc:Number");
        static final int[] ANY = {0, 0xD7FF, 0xE000, MAX_SCALAR};
        static final int[] ASCII_ALL = {0, 127};
        static final int[] DOT = {0, 9, 11, 0xD7FF, 0xE000, MAX_SCALAR};
        static final int[] DOT_CRLF = {0, 9, 11, 12, 14, 0xD7FF, 0xE000, MAX_SCALAR};
        static final int[][] FOLD = foldTable();
        static final Map<String, String> PROPERTIES = pairs(SynxPatternTables.PROPERTY_NAMES);
        private static final Map<String, Map<String, String>> VALUES = new java.util.concurrent.ConcurrentHashMap<>();

        /** The members of a table set, or null when there is none of that name. */
        static int[] named(String name) {
            int[] known = DECODED.get(name);
            if (known != null) return known;
            String packed = SynxPatternTables.set(name);
            if (packed == null) return null;
            Ints out = new Ints();
            int next = 0;
            for (String item : packed.split(" ")) {
                int dot = item.indexOf('.');
                int lo = next + Integer.parseInt(dot < 0 ? item : item.substring(0, dot), 36);
                int hi = dot < 0 ? lo : lo + Integer.parseInt(item.substring(dot + 1), 36);
                out.add(lo, hi);
                next = hi + 1;
            }
            int[] ranges = out.toArray();
            DECODED.put(name, ranges);
            return ranges;
        }

        static Map<String, String> values(String property) {
            return VALUES.computeIfAbsent(property, p -> {
                String packed = SynxPatternTables.values(p);
                return packed == null ? Map.of() : pairs(packed);
            });
        }

        private static Map<String, String> pairs(String packed) {
            Map<String, String> out = new HashMap<>();
            for (String entry : packed.split(";")) {
                int eq = entry.indexOf('=');
                out.put(entry.substring(0, eq), entry.substring(eq + 1));
            }
            return out;
        }

        private static int[][] foldTable() {
            String[] entries = SynxPatternTables.FOLD.split(";");
            int[][] out = new int[entries.length][];
            for (int i = 0; i < entries.length; i++) {
                String[] parts = entries[i].split(",");
                out[i] = new int[parts.length];
                for (int k = 0; k < parts.length; k++) out[i][k] = Integer.parseInt(parts[k], 16);
            }
            return out;
        }
    }

    // ─── Property names (regex-syntax `unicode.rs`) ───────────

    /** UAX44-LM3 as the crate does it: no leading {@code is}, space, {@code _}, {@code -} or non-ASCII. */
    private static String looseName(String name) {
        boolean isPrefix = name.length() >= 2 && (name.charAt(0) == 'i' || name.charAt(0) == 'I')
                && (name.charAt(1) == 's' || name.charAt(1) == 'S');
        StringBuilder out = new StringBuilder();
        for (int i = isPrefix ? 2 : 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == ' ' || c == '_' || c == '-' || c > 0x7F) continue;
            out.append(c >= 'A' && c <= 'Z' ? (char) (c + 32) : c);
        }
        // `isc` is the abbreviation of ISO_Comment, not `is` + `c`.
        if (isPrefix && out.length() == 1 && out.charAt(0) == 'c') return "isc";
        return out.toString();
    }

    private static int[] orRefused(int[] set) {
        if (set == null) throw new Refused();
        return set;
    }

    private static int[] generalCategory(String norm) {
        switch (norm) {
            case "any": return Sets.ANY;
            case "ascii": return Sets.ASCII_ALL;
            case "assigned": return complement(orRefused(Sets.named("gc:Unassigned")));
            default:
                String canon = Sets.values("General_Category").get(norm);
                return canon == null ? null : orRefused(Sets.named("gc:" + canon));
        }
    }

    /** {@code \p{name}} / {@code \pX}: a binary property, then a general category, then a script. */
    private static int[] namedClass(String name) {
        String norm = looseName(name);
        // `cf`, `sc` and `lc` are general categories here, though each also abbreviates a property.
        if (!norm.equals("cf") && !norm.equals("sc") && !norm.equals("lc")) {
            String property = Sets.PROPERTIES.get(norm);
            if (property != null) {
                if (property.equals("White_Space")) return Sets.SPACE;
                if (property.equals("Decimal_Number")) return Sets.DIGIT;
                return orRefused(Sets.named("bool:" + property));
            }
        }
        int[] category = generalCategory(norm);
        if (category != null) return category;
        String script = Sets.values("Script").get(norm);
        return orRefused(script == null ? null : Sets.named("sc:" + script));
    }

    /** {@code \p{name=value}} and its {@code :} and {@code !=} forms. */
    private static int[] valuedClass(String name, String value) {
        String property = Sets.PROPERTIES.get(looseName(name));
        if (property == null) throw new Refused();
        String norm = looseName(value);
        if (property.equals("General_Category")) return orRefused(generalCategory(norm));
        String canon = Sets.values(property).get(norm);
        if (canon == null) throw new Refused();
        switch (property) {
            case "Script": return orRefused(Sets.named("sc:" + canon));
            case "Script_Extensions": return orRefused(Sets.named("scx:" + canon));
            case "Grapheme_Cluster_Break": return orRefused(Sets.named("gcb:" + canon));
            case "Word_Break": return orRefused(Sets.named("wb:" + canon));
            case "Sentence_Break": return orRefused(Sets.named("sb:" + canon));
            case "Age": {
                List<int[]> parts = new ArrayList<>();
                for (String age : SynxPatternTables.AGES) {
                    parts.add(orRefused(Sets.named("age:" + age)));
                    if (age.equals(canon)) return union(parts);
                }
                throw new Refused();
            }
            default: throw new Refused();
        }
    }

    // ─── Syntax tree ──────────────────────────────────────────

    private enum Kind { EMPTY, LITERAL, CLASS, CONCAT, ALTERNATION, REPEAT, CAPTURE, ASSERTION }

    /**
     * The pattern as the crate's translator leaves it, before its own simplifications.
     * {@code height} is how deep the syntax is under the node, which the crate limits.
     */
    private static final class Node {
        final Kind kind;
        int height;
        int value; // the character of a literal, the kind of an assertion
        int[] set;
        List<Node> items;
        long min;
        long max; // -1: unbounded

        Node(Kind kind, int height) {
            this.kind = kind;
            this.height = height;
        }

        static Node of(Kind kind, int value) {
            Node n = new Node(kind, 0);
            n.value = value;
            return n;
        }

        static Node ofSet(int[] set, int height) {
            Node n = new Node(Kind.CLASS, height);
            n.set = set;
            return n;
        }

        Node sub() {
            return items.get(0);
        }
    }

    /** What the program can match only the empty string with. */
    private static boolean matchesOnlyEmpty(Node n) {
        switch (n.kind) {
            case LITERAL:
            case CLASS:
                return false;
            case REPEAT:
                return n.max == 0 || matchesOnlyEmpty(n.sub());
            case CAPTURE:
            case CONCAT:
            case ALTERNATION:
                for (Node item : n.items) if (!matchesOnlyEmpty(item)) return false;
                return true;
            default:
                return true;
        }
    }

    private static boolean startsAnchored(Node n) {
        switch (n.kind) {
            case ASSERTION: return n.value == TEXT_START;
            case CAPTURE: return startsAnchored(n.sub());
            case CONCAT: return !n.items.isEmpty() && startsAnchored(n.items.get(0));
            case REPEAT: return n.min > 0 && startsAnchored(n.sub());
            case ALTERNATION:
                for (Node item : n.items) if (!startsAnchored(item)) return false;
                return true;
            default: return false;
        }
    }

    // ─── Reader (regex-syntax 0.8 parser and translator) ──────

    /** Deepest nesting the crate reads ({@code nest_limit}). */
    private static final int NEST_LIMIT = 250;
    /** A repetition count is a {@code u32}. */
    private static final long MAX_COUNT = 0xFFFFFFFFL;

    private static int deep(int height) {
        if (height > NEST_LIMIT) throw new Refused();
        return height;
    }

    private static boolean isSpace(int c) {
        return c >= 0 && contains(Sets.SPACE, c);
    }

    private static final class Flags {
        boolean i, m, s, crlf, x;
        boolean u = true;

        Flags copy() {
            Flags f = new Flags();
            f.i = i;
            f.m = m;
            f.s = s;
            f.crlf = crlf;
            f.x = x;
            f.u = u;
            return f;
        }
    }

    /** What one primitive is: a character, a Perl or Unicode class, or an assertion. */
    private static final class Prim {
        static final int LITERAL = 0, PERL = 1, UNICODE = 2, ASSERTION = 3;

        final int type;
        /** The character, the Perl class (`d`, `s`, `w`), or the assertion. */
        final int value;
        boolean negated;
        /** Written {@code \xNN}: under {@code (?-u)} that byte, not a character. */
        boolean isByte;
        /** A word assertion, which {@code (?-u)} narrows to ASCII. */
        boolean isWord;
        int[] set;

        Prim(int type, int value) {
            this.type = type;
            this.value = value;
        }

        static Prim literal(int c) {
            return new Prim(LITERAL, c);
        }

        static Prim perl(int which, boolean negated) {
            Prim p = new Prim(PERL, which);
            p.negated = negated;
            return p;
        }

        static Prim assertion(int kind, boolean isWord) {
            Prim p = new Prim(ASSERTION, kind);
            p.isWord = isWord;
            return p;
        }
    }

    /** A class while it is read: the set, and how deep its syntax is. */
    private static final class ClassPart {
        final int[] set;
        final int height;

        ClassPart(int[] set, int height) {
            this.set = set;
            this.height = height;
        }
    }

    private static final class Parser {
        /** In a concatenation: flags on their own, which no quantifier can repeat. */
        private static final Node FLAGS = new Node(Kind.EMPTY, 0);

        private final int[] cps;
        private int pos;
        private Flags flags = new Flags();
        private final Set<String> names = new HashSet<>();
        private int groups;

        Parser(int[] cps) {
            this.cps = cps;
        }

        Node parse() {
            Node node = alternation();
            if (!eof()) throw new Refused(); // a `)` nothing opened
            return node;
        }

        // ── The cursor, as regex-syntax moves it ──

        private boolean eof() {
            return pos >= cps.length;
        }

        private int ch() {
            return pos < cps.length ? cps[pos] : -1;
        }

        private int peek() {
            return pos + 1 < cps.length ? cps[pos + 1] : -1;
        }

        /** Step over the current character; false when nothing follows. */
        private boolean bump() {
            if (eof()) return false;
            pos++;
            return !eof();
        }

        /** Under {@code (?x)}: step over whitespace and {@code #} comments. */
        private void bumpSpace() {
            if (!flags.x) return;
            while (!eof()) {
                int c = ch();
                if (isSpace(c)) {
                    pos++;
                } else if (c == '#') {
                    pos++;
                    while (!eof()) {
                        if (cps[pos++] == '\n') break;
                    }
                } else {
                    break;
                }
            }
        }

        private boolean bumpAndBumpSpace() {
            if (!bump()) return false;
            bumpSpace();
            return !eof();
        }

        private boolean bumpIf(String prefix) {
            for (int i = 0; i < prefix.length(); i++) {
                if (pos + i >= cps.length || cps[pos + i] != prefix.charAt(i)) return false;
            }
            pos += prefix.length();
            return true;
        }

        /**
         * The character after the current one, past whitespace under {@code (?x)}. As in the
         * crate, a {@code #} on the way is stepped over and what follows it is the answer, and
         * when only whitespace follows the answer is the character right after the current one.
         */
        private int peekSpace() {
            if (!flags.x) return peek();
            if (eof()) return -1;
            boolean inComment = false;
            for (int i = pos + 1; i < cps.length; i++) {
                int c = cps[i];
                if (isSpace(c)) continue;
                if (!inComment && c == '#') {
                    inComment = true;
                    continue;
                }
                return c;
            }
            return peek();
        }

        // ── Alternation and concatenation ──

        /** Everything up to the end of the pattern or the {@code )} that closes the group. */
        private Node alternation() {
            List<Node> branches = new ArrayList<>();
            List<Node> items = new ArrayList<>();
            while (true) {
                bumpSpace();
                if (eof()) break;
                int c = ch();
                if (c == ')') break;
                if (c == '|') {
                    branches.add(concat(items));
                    items = new ArrayList<>();
                    bump();
                } else if (c == '(') {
                    items.add(group());
                } else if (c == '[') {
                    ClassPart part = bracketed(0);
                    items.add(Node.ofSet(part.set, part.height));
                } else if (c == '?' || c == '*' || c == '+') {
                    uncounted(items, c);
                } else if (c == '{') {
                    counted(items);
                } else {
                    items.add(primitiveNode());
                }
            }
            if (branches.isEmpty()) return concat(items);
            branches.add(concat(items));
            int height = 0;
            for (Node branch : branches) height = Math.max(height, branch.height);
            Node n = new Node(Kind.ALTERNATION, deep(height + 1));
            n.items = branches;
            return n;
        }

        private static Node concat(List<Node> items) {
            if (items.isEmpty()) return new Node(Kind.EMPTY, 0);
            if (items.size() == 1) return items.get(0) == FLAGS ? new Node(Kind.EMPTY, 0) : items.get(0);
            int height = 0;
            for (Node item : items) height = Math.max(height, item.height);
            Node n = new Node(Kind.CONCAT, deep(height + 1));
            n.items = new ArrayList<>(items.size());
            for (Node item : items) if (item != FLAGS) n.items.add(item);
            return n;
        }

        /** The expression a quantifier repeats: the last one, and not a bare {@code (?i)}. */
        private static Node repeated(List<Node> items) {
            if (items.isEmpty() || items.get(items.size() - 1) == FLAGS) throw new Refused();
            return items.remove(items.size() - 1);
        }

        private static Node repeat(Node node, long min, long max) {
            Node n = new Node(Kind.REPEAT, deep(node.height + 1));
            n.items = List.of(node);
            n.min = min;
            n.max = max;
            return n;
        }

        private void uncounted(List<Node> items, int operator) {
            Node node = repeated(items);
            // A `?` after the operator makes it lazy, which a yes/no match does not see.
            if (bump() && ch() == '?') bump();
            items.add(repeat(node, operator == '+' ? 1 : 0, operator == '?' ? 1 : -1));
        }

        /** {@code {n}}, {@code {n,}}, {@code {n,m}}, with whitespace around the numbers. */
        private void counted(List<Node> items) {
            Node node = repeated(items);
            if (!bumpAndBumpSpace()) throw new Refused();
            long min = decimal();
            long max = min;
            if (eof()) throw new Refused();
            if (ch() == ',') {
                if (!bumpAndBumpSpace()) throw new Refused();
                max = ch() != '}' ? decimal() : -1;
            }
            if (eof() || ch() != '}') throw new Refused();
            if (bumpAndBumpSpace() && ch() == '?') bump();
            if (max != -1 && min > max) throw new Refused();
            items.add(repeat(node, min, max));
        }

        private long decimal() {
            while (!eof() && isSpace(ch())) pos++;
            int digits = 0;
            long value = 0;
            while (!eof() && isAsciiDigit(ch())) {
                if (value <= MAX_COUNT) value = value * 10 + (ch() - '0');
                digits++;
                bumpAndBumpSpace();
            }
            while (!eof() && isSpace(ch())) bumpAndBumpSpace();
            if (digits == 0 || value > MAX_COUNT) throw new Refused();
            return value;
        }

        // ── Groups and flags ──

        private Node group() {
            // safety: the reader recurses per group; the crate refuses this depth too.
            if (++groups > NEST_LIMIT) throw new Refused();
            bump();
            bumpSpace();
            // Look-around is not part of the dialect.
            if (bumpIf("?=") || bumpIf("?!") || bumpIf("?<=") || bumpIf("?<!")) throw new Refused();
            Flags saved = flags.copy();
            boolean capture = true;
            if (bumpIf("?P<") || bumpIf("?<")) {
                captureName();
            } else if (bumpIf("?")) {
                if (eof()) throw new Refused();
                String items = flagItems();
                int end = ch();
                bump();
                if (end == ')') {
                    // `(?)` sets nothing: the crate reads it as a quantifier with nothing to repeat.
                    if (items.isEmpty()) throw new Refused();
                    applyFlags(items);
                    groups--;
                    return FLAGS;
                }
                applyFlags(items);
                capture = false;
            }
            Node inner = alternation();
            if (ch() != ')') throw new Refused(); // unclosed
            bump();
            flags = saved;
            groups--;
            int height = deep(inner.height + 1);
            if (capture) {
                Node n = new Node(Kind.CAPTURE, height);
                n.items = List.of(inner);
                return n;
            }
            // A group is one expression, whatever is in it: a quantifier after it repeats the group.
            inner.height = height;
            return inner;
        }

        /** A letter or {@code _}, then letters, digits, {@code _ . [ ]}; no name twice. */
        private void captureName() {
            if (eof()) throw new Refused();
            int start = pos;
            while (ch() != '>') {
                int c = ch();
                boolean ok = c == '_' || (pos == start
                        ? contains(Sets.ALPHABETIC, c)
                        : c == '.' || c == '[' || c == ']' || contains(Sets.ALPHABETIC, c) || contains(Sets.NUMBER, c));
                if (!ok || !bump()) throw new Refused();
            }
            String name = new String(cps, start, pos - start);
            bump();
            if (name.isEmpty() || !names.add(name)) throw new Refused();
        }

        /** The flags between {@code (?} and {@code :} or {@code )}, a {@code -} among them. */
        private String flagItems() {
            StringBuilder items = new StringBuilder();
            boolean dangling = false;
            while (ch() != ':' && ch() != ')') {
                int c = ch();
                if (c < 0 || "-imsUuRx".indexOf(c) < 0) throw new Refused();
                if (items.indexOf(String.valueOf((char) c)) >= 0) throw new Refused(); // twice
                dangling = c == '-';
                items.append((char) c);
                if (!bump()) throw new Refused();
            }
            if (dangling) throw new Refused();
            return items.toString();
        }

        private void applyFlags(String items) {
            boolean on = true;
            for (int i = 0; i < items.length(); i++) {
                switch (items.charAt(i)) {
                    case '-': on = false; break;
                    case 'i': flags.i = on; break;
                    case 'm': flags.m = on; break;
                    case 's': flags.s = on; break;
                    case 'R': flags.crlf = on; break;
                    case 'u': flags.u = on; break;
                    case 'x': flags.x = on; break;
                    default: break; // `U` swaps greedy and lazy: no difference to a yes/no match
                }
            }
        }

        // ── Primitives ──

        private Node primitiveNode() {
            int c = ch();
            if (c == '\\') return primNode(escape());
            bump();
            if (c == '.') {
                // Without Unicode a dot is any byte, and a byte need not be a character.
                if (!flags.u) throw new Refused();
                return Node.ofSet(flags.s ? Sets.ANY : flags.crlf ? Sets.DOT_CRLF : Sets.DOT, 0);
            }
            if (c == '^') {
                return Node.of(Kind.ASSERTION, flags.m ? (flags.crlf ? LINE_START_CRLF : LINE_START) : TEXT_START);
            }
            if (c == '$') {
                return Node.of(Kind.ASSERTION, flags.m ? (flags.crlf ? LINE_END_CRLF : LINE_END) : TEXT_END);
            }
            return literalNode(c, false);
        }

        private Node primNode(Prim p) {
            switch (p.type) {
                case Prim.LITERAL: return literalNode(p.value, p.isByte);
                case Prim.ASSERTION:
                    return Node.of(Kind.ASSERTION, p.isWord && !flags.u ? p.value | ASCII : p.value);
                case Prim.PERL: return Node.ofSet(perlSet(p), 0);
                default: return Node.ofSet(unicodeSet(p), 0);
            }
        }

        private Node literalNode(int c, boolean isByte) {
            if (flags.u) {
                if (flags.i) {
                    int[] folded = SynxPattern.fold(new int[] {c, c});
                    if (folded.length > 2 || folded[0] != folded[1]) return Node.ofSet(folded, 0);
                }
                return Node.of(Kind.LITERAL, c);
            }
            // `(?-u)`: `\xNN` past 7F is a lone byte, which is not text.
            if (isByte && c > 0x7F) throw new Refused();
            if (flags.i && isAsciiLetter(c)) return Node.ofSet(foldAscii(new int[] {c, c}), 0);
            return Node.of(Kind.LITERAL, c);
        }

        /** The escape at the cursor (on its {@code \}), consumed. */
        private Prim escape() {
            if (!bump()) throw new Refused();
            int c = ch();
            // Back-references and octal escapes are not part of the dialect.
            if (isAsciiDigit(c)) throw new Refused();
            switch (c) {
                case 'x':
                case 'u':
                case 'U':
                    return hex(c);
                case 'p':
                case 'P':
                    return unicodeClass(c == 'P');
                default:
                    break;
            }
            bump();
            switch (c) {
                case 'd':
                case 's':
                case 'w':
                    return Prim.perl(c, false);
                case 'D':
                case 'S':
                case 'W':
                    return Prim.perl(c + 32, true);
                default:
                    break;
            }
            // Any ASCII character that is not a letter, a digit, `<` or `>` stands for itself.
            if (c < 128 && !isAsciiLetter(c) && c != '<' && c != '>') return Prim.literal(c);
            switch (c) {
                case 'a': return Prim.literal(7);
                case 'f': return Prim.literal(12);
                case 't': return Prim.literal(9);
                case 'n': return Prim.literal(10);
                case 'r': return Prim.literal(13);
                case 'v': return Prim.literal(11);
                case 'A': return Prim.assertion(TEXT_START, false);
                case 'z': return Prim.assertion(TEXT_END, false);
                case 'b': {
                    if (ch() == '{') {
                        int special = specialWordBoundary();
                        if (special != -1) return Prim.assertion(special, true);
                    }
                    return Prim.assertion(WORD, true);
                }
                case 'B': return Prim.assertion(NOT_WORD, true);
                case '<': return Prim.assertion(WORD_START, true);
                case '>': return Prim.assertion(WORD_END, true);
                default: throw new Refused();
            }
        }

        /** {@code {start}} and its kin after {@code \b}, or -1 back on the {@code {} of a count. */
        private int specialWordBoundary() {
            int start = pos;
            if (!bumpAndBumpSpace()) throw new Refused();
            if (!isAsciiLetter(ch()) && ch() != '-') {
                pos = start;
                return -1;
            }
            StringBuilder name = new StringBuilder();
            while (!eof() && (isAsciiLetter(ch()) || ch() == '-')) {
                name.append((char) ch());
                bumpAndBumpSpace();
            }
            if (eof() || ch() != '}') throw new Refused();
            bump();
            switch (name.toString()) {
                case "start": return WORD_START;
                case "end": return WORD_END;
                case "start-half": return WORD_START_HALF;
                case "end-half": return WORD_END_HALF;
                default: throw new Refused();
            }
        }

        /** {@code \xNN}, {@code \\uNNNN}, {@code \UNNNNNNNN} and their {@code {…}} forms. */
        private Prim hex(int kind) {
            if (!bumpAndBumpSpace()) throw new Refused();
            long value = 0;
            boolean fixed = false;
            if (ch() == '{') {
                int digits = 0;
                while (bumpAndBumpSpace() && ch() != '}') {
                    value = hexStep(value);
                    digits++;
                }
                if (eof()) throw new Refused();
                bumpAndBumpSpace();
                if (digits == 0) throw new Refused();
            } else {
                fixed = true;
                int count = kind == 'x' ? 2 : kind == 'u' ? 4 : 8;
                for (int i = 0; i < count; i++) {
                    if (i > 0 && !bumpAndBumpSpace()) throw new Refused();
                    value = hexStep(value);
                }
                bumpAndBumpSpace();
            }
            if (value > MAX_SCALAR || (value >= 0xD800 && value <= 0xDFFF)) throw new Refused();
            Prim p = Prim.literal((int) value);
            p.isByte = fixed && kind == 'x';
            return p;
        }

        private long hexStep(long value) {
            int c = ch();
            int d = isAsciiDigit(c) ? c - '0'
                    : c >= 'a' && c <= 'f' ? c - 'a' + 10
                    : c >= 'A' && c <= 'F' ? c - 'A' + 10 : -1;
            if (d < 0) throw new Refused();
            // Past the last code point the number is refused; its digits are read to the end all the same.
            return value <= MAX_SCALAR ? value * 16 + d : value;
        }

        /** {@code \p{…}}, {@code \pX} and their negations. */
        private Prim unicodeClass(boolean upper) {
            if (!bumpAndBumpSpace()) throw new Refused();
            boolean negated = upper;
            int[] set;
            if (ch() == '{') {
                StringBuilder body = new StringBuilder();
                while (bumpAndBumpSpace() && ch() != '}') body.appendCodePoint(ch());
                if (eof()) throw new Refused();
                bump();
                String s = body.toString();
                int at = s.indexOf("!=");
                if (at >= 0) {
                    set = valuedClass(s.substring(0, at), s.substring(at + 2));
                    negated = !upper;
                } else {
                    at = s.indexOf(':');
                    if (at < 0) at = s.indexOf('=');
                    set = at >= 0 ? valuedClass(s.substring(0, at), s.substring(at + 1)) : namedClass(s);
                }
            } else {
                int c = ch();
                if (c == '\\') throw new Refused();
                bumpAndBumpSpace();
                set = namedClass(new String(Character.toChars(c)));
            }
            Prim p = new Prim(Prim.UNICODE, 0);
            p.set = set;
            p.negated = negated;
            return p;
        }

        // ── Sets, in the Unicode world and in the world of bytes ──

        private int[] perlSet(Prim p) {
            int[] set;
            if (flags.u) {
                set = p.value == 'd' ? Sets.DIGIT : p.value == 's' ? Sets.SPACE : Sets.WORD;
                return p.negated ? complement(set) : set;
            }
            // Negated, any of the three takes in every byte past 7F.
            if (p.negated) throw new Refused();
            if (p.value == 'd') return new int[] {'0', '9'};
            if (p.value == 's') return new int[] {9, 13, 32, 32};
            return new int[] {'0', '9', 'A', 'Z', '_', '_', 'a', 'z'};
        }

        private int[] unicodeSet(Prim p) {
            // No Unicode classes without Unicode.
            if (!flags.u) throw new Refused();
            int[] set = flags.i ? SynxPattern.fold(p.set) : p.set;
            return p.negated ? complement(set) : set;
        }

        private int[] posixSet(int[] ranges, boolean negated) {
            if (flags.u) {
                int[] set = caseFold(ranges);
                return negated ? complement(set) : set;
            }
            // The complement of a set of bytes always has a byte past 7F.
            if (negated) throw new Refused();
            return caseFold(ranges);
        }

        /** A class member as a character: under {@code (?-u)} it has to be ASCII. */
        private int classChar(Prim p) {
            if (!flags.u && p.value > 0x7F) throw new Refused();
            return p.value;
        }

        private int[] caseFold(int[] set) {
            if (!flags.i) return set;
            return flags.u ? SynxPattern.fold(set) : foldAscii(set);
        }

        private int[] literalSet(int c) {
            return new int[] {c, c};
        }

        /** {@code […]} from its {@code [} through its {@code ]}: folded, then negated. */
        private ClassPart bracketed(int depth) {
            if (depth > NEST_LIMIT) throw new Refused();
            if (!bumpAndBumpSpace()) throw new Refused();
            boolean negated = false;
            if (ch() == '^') {
                negated = true;
                if (!bumpAndBumpSpace()) throw new Refused();
            }
            ClassBody body = new ClassBody();
            // Any number of leading `-`, then a leading `]`, are themselves.
            while (ch() == '-') {
                body.items.add(literalSet('-'));
                if (!bumpAndBumpSpace()) throw new Refused();
            }
            if (body.items.isEmpty() && ch() == ']') {
                body.items.add(literalSet(']'));
                if (!bumpAndBumpSpace()) throw new Refused();
            }
            while (true) {
                bumpSpace();
                if (eof()) throw new Refused();
                int c = ch();
                if (c == '[') { // a POSIX class, else a class inside this one
                    int[] posix = posixClass();
                    if (posix != null) {
                        body.items.add(posix);
                    } else {
                        ClassPart nested = bracketed(depth + 1);
                        body.items.add(nested.set);
                        body.height = Math.max(body.height, nested.height);
                    }
                } else if (c == ']') {
                    bump();
                    ClassPart whole = operand(body);
                    int[] set = caseFold(whole.set);
                    if (negated) {
                        if (!flags.u) throw new Refused();
                        set = complement(set);
                    }
                    if (!flags.u && set.length > 0 && set[set.length - 1] > 0x7F) throw new Refused();
                    return new ClassPart(set, deep(whole.height + 1));
                } else if ((c == '&' || c == '-' || c == '~') && peek() == c) {
                    // `a && b -- c` is `(a && b) -- c`: one precedence, left to right.
                    pos += 2;
                    body.lhs = operand(body);
                    body.operator = c;
                } else {
                    body.items.add(classRange());
                }
            }
        }

        private static final class ClassBody {
            final List<int[]> items = new ArrayList<>();
            /** The deepest of the items read since the last operator. */
            int height;
            ClassPart lhs;
            int operator;
        }

        /** What stands to the right of the last operator, combined with what stands left of it. */
        private ClassPart operand(ClassBody body) {
            // Several items make a union of their own; one item is just itself.
            int height = body.items.size() >= 2 ? body.height + 1 : body.height;
            int[] set = union(body.items);
            body.items.clear();
            body.height = 0;
            ClassPart lhs = body.lhs;
            if (lhs == null) return new ClassPart(set, height);
            // With case ignored each side is folded before the two are combined.
            int[] x = caseFold(lhs.set);
            int[] y = caseFold(set);
            int[] combined = body.operator == '&' ? intersect(x, y)
                    : body.operator == '-' ? subtract(x, y)
                    : union(subtract(x, y), subtract(y, x));
            return new ClassPart(combined, deep(Math.max(lhs.height, height) + 1));
        }

        /** {@code [:alpha:]} at the cursor, or null with the cursor where it was. */
        private int[] posixClass() {
            int start = pos;
            if (bump() && ch() == ':' && bump()) {
                boolean negated = false;
                boolean more = true;
                if (ch() == '^') {
                    negated = true;
                    more = bump();
                }
                if (more) {
                    int nameStart = pos;
                    while (ch() != ':' && bump()) {
                        // to the closing colon
                    }
                    if (!eof()) {
                        String name = new String(cps, nameStart, pos - nameStart);
                        if (bumpIf(":]")) {
                            int[] ranges = posixRanges(name);
                            if (ranges != null) return posixSet(ranges, negated);
                        }
                    }
                }
            }
            pos = start;
            return null;
        }

        private static int[] posixRanges(String name) {
            switch (name) {
                case "alnum": return new int[] {'0', '9', 'A', 'Z', 'a', 'z'};
                case "alpha": return new int[] {'A', 'Z', 'a', 'z'};
                case "ascii": return new int[] {0, 127};
                case "blank": return new int[] {9, 9, 32, 32};
                case "cntrl": return new int[] {0, 31, 127, 127};
                case "digit": return new int[] {'0', '9'};
                case "graph": return new int[] {'!', '~'};
                case "lower": return new int[] {'a', 'z'};
                case "print": return new int[] {' ', '~'};
                case "punct": return new int[] {'!', '/', ':', '@', '[', '`', '{', '~'};
                case "space": return new int[] {9, 13, 32, 32};
                case "upper": return new int[] {'A', 'Z'};
                case "word": return new int[] {'0', '9', 'A', 'Z', '_', '_', 'a', 'z'};
                case "xdigit": return new int[] {'0', '9', 'A', 'F', 'a', 'f'};
                default: return null;
            }
        }

        /** One member of a class: a character, a range, or an escape that is a class. */
        private int[] classRange() {
            Prim first = classItem();
            bumpSpace();
            if (eof()) throw new Refused();
            // A `-` before `]` is itself; before another `-` it begins the `--` operator.
            if (ch() != '-' || peekSpace() == ']' || peekSpace() == '-') {
                switch (first.type) {
                    case Prim.LITERAL: return literalSet(classChar(first));
                    case Prim.PERL: return perlSet(first);
                    case Prim.UNICODE: return unicodeSet(first);
                    default: throw new Refused(); // an assertion in a class
                }
            }
            if (!bumpAndBumpSpace()) throw new Refused();
            Prim last = classItem();
            // Both ends of a range are single characters.
            if (first.type != Prim.LITERAL || last.type != Prim.LITERAL) throw new Refused();
            int lo = classChar(first);
            int hi = classChar(last);
            if (lo > hi) throw new Refused();
            return new int[] {lo, hi};
        }

        private Prim classItem() {
            if (ch() == '\\') return escape();
            int c = ch();
            bump();
            return Prim.literal(c);
        }
    }

    // ─── Program ──────────────────────────────────────────────

    private static final class Program {
        int[] op = new int[32];
        int[] a = new int[32];
        int[] b = new int[32];
        int[][] sets = new int[32][];
        int size;

        int emit(int o, int x, int y, int[] set) {
            if (size >= MAX_PROGRAM) throw new Refused();
            if (size == op.length) {
                op = Arrays.copyOf(op, 2 * size);
                a = Arrays.copyOf(a, 2 * size);
                b = Arrays.copyOf(b, 2 * size);
                sets = Arrays.copyOf(sets, 2 * size);
            }
            op[size] = o;
            a[size] = x;
            b[size] = y;
            sets[size] = set;
            return size++;
        }

        void node(Node n) {
            switch (n.kind) {
                case LITERAL: emit(CHAR, n.value, 0, null); break;
                case CLASS: emit(SET, 0, 0, n.set); break;
                case ASSERTION: emit(ASSERT, n.value, 0, null); break;
                case CAPTURE: node(n.sub()); break;
                case CONCAT:
                    for (Node item : n.items) node(item);
                    break;
                case ALTERNATION: {
                    List<Integer> jumps = new ArrayList<>();
                    for (int i = 0; i < n.items.size(); i++) {
                        if (i < n.items.size() - 1) {
                            int split = emit(SPLIT, 0, 0, null);
                            a[split] = split + 1;
                            node(n.items.get(i));
                            jumps.add(emit(JMP, 0, 0, null));
                            b[split] = size;
                        } else {
                            node(n.items.get(i));
                        }
                    }
                    for (int j : jumps) a[j] = size;
                    break;
                }
                case REPEAT: repeat(n); break;
                default: break;
            }
        }

        private void repeat(Node n) {
            Node inner = n.sub();
            long min = n.min;
            long max = n.max;
            // spec: what can only match the empty string is repeated at most once, as the crate
            // rewrites it — `(?:){4000000000}` is one empty match and compiles there.
            if (matchesOnlyEmpty(inner)) {
                min = Math.min(min, 1);
                max = max == -1 ? 1 : Math.min(max, 1);
            }
            for (long i = 0; i < min; i++) node(inner);
            if (max == -1) {
                int split = emit(SPLIT, 0, 0, null);
                a[split] = split + 1;
                node(inner);
                emit(JMP, split, 0, null);
                b[split] = size;
            } else {
                List<Integer> exits = new ArrayList<>();
                for (long i = min; i < max; i++) {
                    int split = emit(SPLIT, 0, 0, null);
                    a[split] = split + 1;
                    exits.add(split);
                    node(inner);
                }
                for (int s : exits) b[s] = size;
            }
        }
    }

    // ─── The crate's size limit ───────────────────────────────
    // spec: the crate refuses a pattern whose automaton takes more than 10 MiB — `^\w{300}$` is
    // not compiled and goes unchecked. It builds one forward and one reversed; neither is built
    // here: the states its compiler (regex-automata 0.4, `nfa::thompson`) would add are counted,
    // in the order it adds them, with the bytes it accounts for each.

    private static final long SIZE_LIMIT = 10L << 20;
    private static final long STATE = 32;
    private static final long TRANSITION = 8;
    private static final long ALTERNATE = 4;
    /** What the crate adds around any pattern: the prefix, the outermost group, the match state. */
    private static final long AROUND = 8 * STATE;

    private static boolean exceedsSizeLimit(Node tree) {
        // perf: most patterns are far below the limit whatever their classes hold.
        if (ceiling(tree) + AROUND <= SIZE_LIMIT) return false;
        Hir hir = toHir(tree);
        new Counter(false).build(hir);
        new Counter(true).build(hir);
        return false;
    }

    /** Never less than the pattern costs either automaton; capped just past the limit. */
    private static long ceiling(Node n) {
        switch (n.kind) {
            case LITERAL: return 12 * STATE;
            case CLASS: {
                int[] r = n.set;
                if (r.length == 0 || r[r.length - 1] <= 0x7F) return 2 * STATE + r.length / 2 * TRANSITION;
                // A range of characters is at most 17 byte sequences of at most 4 states.
                return 2 * STATE + r.length / 2 * 3000L;
            }
            case CAPTURE: return 2 * STATE + ceiling(n.sub());
            case CONCAT:
            case ALTERNATION: {
                long sum = 2 * STATE;
                for (Node item : n.items) {
                    sum += ceiling(item) + 2 * ALTERNATE;
                    if (sum > SIZE_LIMIT) break;
                }
                return sum;
            }
            case REPEAT: {
                long copies = Math.max(Math.max(n.min, n.max), 1);
                long one = ceiling(n.sub()) + STATE + 4 * ALTERNATE;
                if (copies > SIZE_LIMIT / one) return SIZE_LIMIT + 1;
                return copies * one + 4 * STATE + 4 * ALTERNATE;
            }
            default: return STATE;
        }
    }

    /** The pattern as the crate simplifies it before compiling. */
    private static final class Hir {
        static final int EMPTY = 0, LITERAL = 1, CLASS = 2, LOOK = 3, REPEAT = 4, CAPTURE = 5, CONCAT = 6,
                ALTERNATION = 7;

        final int kind;
        byte[] bytes;
        int[] set;
        int look;
        long min;
        long max;
        List<Hir> subs;
        private List<byte[]> sequences;

        Hir(int kind) {
            this.kind = kind;
        }

        static Hir literal(byte[] bytes) {
            Hir h = new Hir(LITERAL);
            h.bytes = bytes;
            return h;
        }

        static Hir of(int kind, List<Hir> subs) {
            Hir h = new Hir(kind);
            h.subs = subs;
            return h;
        }

        Hir sub() {
            return subs.get(0);
        }

        /** The byte sequences of a class, worked out once however often it is repeated. */
        List<byte[]> sequences() {
            if (sequences == null) {
                sequences = new ArrayList<>();
                for (int i = 0; i < set.length; i += 2) utf8Sequences(set[i], set[i + 1], sequences);
            }
            return sequences;
        }
    }

    private static final Hir EMPTY = new Hir(Hir.EMPTY);
    /** The crate's {@code Hir::fail}: a class without members, and merged with classes as one. */
    private static final Hir FAIL = emptyClass();

    private static Hir emptyClass() {
        Hir h = new Hir(Hir.CLASS);
        h.set = new int[0];
        return h;
    }

    private static byte[] utf8(int c) {
        if (c < 0x80) return new byte[] {(byte) c};
        if (c < 0x800) return new byte[] {(byte) (0xC0 | c >> 6), (byte) (0x80 | c & 0x3F)};
        if (c < 0x10000) {
            return new byte[] {(byte) (0xE0 | c >> 12), (byte) (0x80 | c >> 6 & 0x3F), (byte) (0x80 | c & 0x3F)};
        }
        return new byte[] {(byte) (0xF0 | c >> 18), (byte) (0x80 | c >> 12 & 0x3F), (byte) (0x80 | c >> 6 & 0x3F),
                (byte) (0x80 | c & 0x3F)};
    }

    /** No member is a pattern that never matches, one member is that character. */
    private static Hir hirClass(int[] set) {
        if (set.length == 0) return FAIL;
        if (set.length == 2 && set[0] == set[1]) return Hir.literal(utf8(set[0]));
        Hir h = new Hir(Hir.CLASS);
        h.set = set;
        return h;
    }

    private static boolean onlyEmpty(Hir h) {
        switch (h.kind) {
            case Hir.EMPTY:
            case Hir.LOOK:
                return true;
            case Hir.REPEAT:
            case Hir.CAPTURE:
                return onlyEmpty(h.sub());
            case Hir.CONCAT:
            case Hir.ALTERNATION:
                for (Hir s : h.subs) if (!onlyEmpty(s)) return false;
                return true;
            default:
                return false;
        }
    }

    /** {@code Properties::minimum_len()}; -1 where the crate has {@code None}. */
    private static long minimumLength(Hir h) {
        switch (h.kind) {
            case Hir.LITERAL: return h.bytes.length;
            case Hir.CLASS: return h.set.length == 0 ? -1 : utf8(h.set[0]).length;
            case Hir.CAPTURE: return minimumLength(h.sub());
            case Hir.REPEAT: {
                long sub = minimumLength(h.sub());
                return sub < 0 ? -1 : Math.min(sub * Math.min(h.min, MAX_COUNT), MAX_COUNT);
            }
            case Hir.CONCAT: {
                long sum = 0;
                for (Hir s : h.subs) {
                    long length = minimumLength(s);
                    if (length < 0) return -1;
                    sum = Math.min(sum + length, MAX_COUNT);
                }
                return sum;
            }
            case Hir.ALTERNATION: {
                long least = -1;
                for (Hir s : h.subs) {
                    long length = minimumLength(s);
                    if (length < 0) return -1;
                    if (least < 0 || length < least) least = length;
                }
                return least;
            }
            default: return 0;
        }
    }

    /** Every match starts at the start of the text; {@code atEnd} asks the same of the end. */
    private static boolean anchored(Hir h, boolean atEnd) {
        switch (h.kind) {
            case Hir.LOOK: return h.look == (atEnd ? TEXT_END : TEXT_START);
            case Hir.CAPTURE: return anchored(h.sub(), atEnd);
            case Hir.REPEAT: return h.min > 0 && anchored(h.sub(), atEnd);
            case Hir.ALTERNATION:
                for (Hir s : h.subs) if (!anchored(s, atEnd)) return false;
                return true;
            case Hir.CONCAT: {
                int n = h.subs.size();
                for (int i = 0; i < n; i++) {
                    Hir s = h.subs.get(atEnd ? n - 1 - i : i);
                    if (anchored(s, atEnd)) return true;
                    if (!onlyEmpty(s)) return false;
                }
                return false;
            }
            default: return false;
        }
    }

    private static boolean sameHir(Hir x, Hir y) {
        if (x.kind != y.kind) return false;
        switch (x.kind) {
            case Hir.LITERAL: return Arrays.equals(x.bytes, y.bytes);
            case Hir.CLASS: return Arrays.equals(x.set, y.set);
            case Hir.LOOK: return x.look == y.look;
            case Hir.REPEAT: return x.min == y.min && x.max == y.max && sameHir(x.sub(), y.sub());
            // Every group has a number of its own.
            case Hir.CAPTURE: return false;
            case Hir.CONCAT:
            case Hir.ALTERNATION:
                if (x.subs.size() != y.subs.size()) return false;
                for (int i = 0; i < x.subs.size(); i++) if (!sameHir(x.subs.get(i), y.subs.get(i))) return false;
                return true;
            default: return true;
        }
    }

    /** {@code Hir::concat}: nested ones flattened, neighbouring literals joined, empty ones dropped. */
    private static Hir hirConcat(List<Hir> subs) {
        List<Hir> out = new ArrayList<>();
        java.io.ByteArrayOutputStream literal = new java.io.ByteArrayOutputStream();
        Runnable flush = () -> {
            if (literal.size() > 0) {
                out.add(Hir.literal(literal.toByteArray()));
                literal.reset();
            }
        };
        for (Hir sub : subs) {
            if (sub.kind == Hir.CONCAT) {
                // One level only, and an empty expression inside it stays: the crate does the same.
                for (Hir inner : sub.subs) {
                    if (inner.kind == Hir.LITERAL) {
                        literal.writeBytes(inner.bytes);
                    } else {
                        flush.run();
                        out.add(inner);
                    }
                }
            } else if (sub.kind == Hir.LITERAL) {
                literal.writeBytes(sub.bytes);
            } else if (sub.kind != Hir.EMPTY) {
                flush.run();
                out.add(sub);
            }
        }
        flush.run();
        if (out.isEmpty()) return EMPTY;
        return out.size() == 1 ? out.get(0) : Hir.of(Hir.CONCAT, out);
    }

    /** A literal that is one whole character, as that character; else -1. */
    private static int singleCharacter(byte[] bytes) {
        int first = bytes[0] & 0xFF;
        int n = first < 0x80 ? 1 : first < 0xE0 ? 2 : first < 0xF0 ? 3 : 4;
        if (bytes.length != n) return -1;
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8).codePointAt(0);
    }

    /**
     * {@code Hir::alternation}: nested ones flattened; single characters and classes become one
     * class; a prefix every branch starts with is taken out.
     */
    private static Hir hirAlternation(List<Hir> subs) {
        List<Hir> flat = new ArrayList<>();
        for (Hir sub : subs) {
            if (sub.kind == Hir.ALTERNATION) flat.addAll(sub.subs);
            else flat.add(sub);
        }
        if (flat.isEmpty()) return FAIL;
        if (flat.size() == 1) return flat.get(0);
        boolean characters = true;
        boolean classes = true;
        boolean concats = true;
        for (Hir h : flat) {
            characters &= h.kind == Hir.LITERAL && singleCharacter(h.bytes) >= 0;
            classes &= h.kind == Hir.CLASS;
            concats &= h.kind == Hir.CONCAT;
        }
        if (characters || classes) {
            List<int[]> parts = new ArrayList<>(flat.size());
            for (Hir h : flat) {
                if (classes) {
                    parts.add(h.set);
                } else {
                    int c = singleCharacter(h.bytes);
                    parts.add(new int[] {c, c});
                }
            }
            return hirClass(union(parts));
        }
        if (concats) {
            int common = flat.get(0).subs.size();
            for (int i = 1; i < flat.size() && common > 0; i++) {
                List<Hir> other = flat.get(i).subs;
                int same = 0;
                while (same < common && same < other.size() && sameHir(flat.get(0).subs.get(same), other.get(same))) {
                    same++;
                }
                common = same;
            }
            if (common > 0) {
                List<Hir> head = new ArrayList<>(flat.get(0).subs.subList(0, common));
                List<Hir> tails = new ArrayList<>(flat.size());
                for (Hir h : flat) tails.add(hirConcat(h.subs.subList(common, h.subs.size())));
                head.add(hirAlternation(tails));
                return hirConcat(head);
            }
        }
        return Hir.of(Hir.ALTERNATION, flat);
    }

    private static Hir toHir(Node n) {
        switch (n.kind) {
            case LITERAL: return Hir.literal(utf8(n.value));
            case CLASS: return hirClass(n.set);
            case ASSERTION: {
                Hir h = new Hir(Hir.LOOK);
                h.look = n.value;
                return h;
            }
            case CAPTURE: return Hir.of(Hir.CAPTURE, List.of(toHir(n.sub())));
            case REPEAT: {
                Hir sub = toHir(n.sub());
                long min = n.min;
                long max = n.max;
                if (onlyEmpty(sub)) {
                    min = Math.min(min, 1);
                    max = max == -1 ? 1 : Math.min(max, 1);
                }
                if (min == 0 && max == 0) return EMPTY;
                if (min == 1 && max == 1) return sub;
                Hir h = Hir.of(Hir.REPEAT, List.of(sub));
                h.min = min;
                h.max = max;
                return h;
            }
            case CONCAT:
            case ALTERNATION: {
                List<Hir> subs = new ArrayList<>(n.items.size());
                for (Node item : n.items) subs.add(toHir(item));
                return n.kind == Kind.CONCAT ? hirConcat(subs) : hirAlternation(subs);
            }
            default: return EMPTY;
        }
    }

    /** The byte sequences of {@code lo}–{@code hi} as {@code {s0, e0, s1, e1, …}} (`Utf8Sequences`). */
    private static void utf8Sequences(int lo, int hi, List<byte[]> out) {
        Ints stack = new Ints();
        stack.add(lo, hi);
        while (stack.n > 0) {
            int e = stack.v[--stack.n];
            int s = stack.v[--stack.n];
            split:
            while (true) {
                if (s < 0xE000 && e > 0xD7FF) {
                    stack.add(0xE000, e);
                    e = 0xD7FF;
                    continue;
                }
                if (s > e) break;
                for (int i = 1; i < 4; i++) {
                    int max = i == 1 ? 0x7F : i == 2 ? 0x7FF : 0xFFFF;
                    if (s <= max && max < e) {
                        stack.add(max + 1, e);
                        e = max;
                        continue split;
                    }
                }
                if (e > 0x7F) {
                    for (int i = 1; i < 4; i++) {
                        int m = (1 << (6 * i)) - 1;
                        if ((s & ~m) != (e & ~m)) {
                            if ((s & m) != 0) {
                                stack.add((s | m) + 1, e);
                                e = s | m;
                                continue split;
                            }
                            if ((e & m) != m) {
                                stack.add(e & ~m, e);
                                e = (e & ~m) - 1;
                                continue split;
                            }
                        }
                    }
                }
                byte[] from = utf8(s);
                byte[] to = utf8(e);
                byte[] sequence = new byte[2 * from.length];
                for (int i = 0; i < from.length; i++) {
                    sequence[2 * i] = from[i];
                    sequence[2 * i + 1] = to[i];
                }
                out.add(sequence);
                break;
            }
        }
    }

    /** Where an expression's states start and end. */
    private static final class Ref {
        final int start;
        final int end;

        Ref(int start, int end) {
            this.start = start;
            this.end = end;
        }
    }

    private static final class TrieState {
        final List<Integer> bytes = new ArrayList<>();
        final List<Integer> next = new ArrayList<>();
        final List<Integer> chunks = new ArrayList<>();
    }

    /** The crate's compiler, counting. Refuses as soon as the automaton passes the limit. */
    private static final class Counter {
        /** Slots of the suffix caches of the two UTF-8 compilers; the last writer wins. */
        private static final int FORWARD_SLOTS = 10_000;
        private static final int REVERSE_SLOTS = 1_000;

        private final boolean reverse;
        private int count;
        private long heap;
        /** Which states are unions: a later patch adds an alternate to one. */
        private final java.util.BitSet unions = new java.util.BitSet();

        private final int[][] forwardKeys = new int[FORWARD_SLOTS][];
        private final int[] forwardIds = new int[FORWARD_SLOTS];
        private final int[] forwardStamp = new int[FORWARD_SLOTS];
        private final int[] reverseFrom = new int[REVERSE_SLOTS];
        private final int[] reverseRange = new int[REVERSE_SLOTS];
        private final int[] reverseIds = new int[REVERSE_SLOTS];
        private final int[] reverseStamp = new int[REVERSE_SLOTS];
        private int stamp;

        Counter(boolean reverse) {
            this.reverse = reverse;
        }

        void build(Hir hir) {
            Ref prefix = anchored(hir, reverse) ? empty() : unanchoredPrefix();
            // Groups are recorded only by the forward automaton.
            Ref one;
            if (reverse) {
                one = c(hir);
            } else {
                one = capture(hir);
            }
            add(); // the match state
            patch(one.end);
            patch(prefix.end);
        }

        private void check() {
            if (count * STATE + heap > SIZE_LIMIT) throw new Refused();
        }

        private int add() {
            return add(0);
        }

        private int add(long extra) {
            heap += extra;
            count++;
            check();
            return count - 1;
        }

        private int addUnion(long extra) {
            int id = add(extra);
            unions.set(id);
            return id;
        }

        private void patch(int from) {
            if (!unions.get(from)) return;
            heap += ALTERNATE;
            check();
        }

        private Ref empty() {
            int id = add();
            return new Ref(id, id);
        }

        /** {@code (?s-u:.)*?} in front of a pattern that may start anywhere. */
        private Ref unanchoredPrefix() {
            int union = addUnion(0);
            int end = add();
            add(TRANSITION);
            patch(union);
            patch(end);
            return new Ref(union, union);
        }

        private Ref capture(Hir sub) {
            int start = add();
            Ref inner = c(sub);
            int end = add();
            patch(start);
            patch(inner.end);
            return new Ref(start, end);
        }

        private Ref c(Hir h) {
            switch (h.kind) {
                case Hir.LITERAL: {
                    int start = add();
                    int end = start;
                    for (int i = 1; i < h.bytes.length; i++) end = add();
                    return new Ref(start, end);
                }
                case Hir.CLASS: return classOf(h);
                case Hir.REPEAT: return repetition(h);
                case Hir.CAPTURE: return reverse ? c(h.sub()) : capture(h.sub());
                case Hir.CONCAT: {
                    int n = h.subs.size();
                    Ref first = c(h.subs.get(reverse ? n - 1 : 0));
                    int end = first.end;
                    for (int k = 1; k < n; k++) {
                        Ref next = c(h.subs.get(reverse ? n - 1 - k : k));
                        patch(end);
                        end = next.end;
                    }
                    return new Ref(first.start, end);
                }
                case Hir.ALTERNATION: return alternation(h.subs);
                default: return empty();
            }
        }

        /** {@code n} copies in a row. */
        private Ref copies(Hir sub, long n) {
            if (n == 0) return empty();
            Ref first = c(sub);
            int end = first.end;
            for (long k = 1; k < n; k++) {
                Ref next = c(sub);
                patch(end);
                end = next.end;
            }
            return new Ref(first.start, end);
        }

        private Ref alternation(List<Hir> subs) {
            boolean literals = true;
            for (Hir s : subs) literals &= s.kind == Hir.LITERAL;
            if (literals) return literalTrie(subs);
            Ref first = c(subs.get(0));
            Ref second = c(subs.get(1));
            int union = addUnion(0);
            int end = add();
            patch(union);
            patch(first.end);
            patch(union);
            patch(second.end);
            for (int i = 2; i < subs.size(); i++) {
                Ref next = c(subs.get(i));
                patch(union);
                patch(next.end);
            }
            return new Ref(union, end);
        }

        /** An alternation of literals: a trie of their bytes ({@code LiteralTrie}). */
        private Ref literalTrie(List<Hir> subs) {
            List<TrieState> states = new ArrayList<>();
            states.add(new TrieState());
            for (Hir sub : subs) {
                int at = 0;
                for (int k = 0; k < sub.bytes.length; k++) {
                    int value = sub.bytes[reverse ? sub.bytes.length - 1 - k : k] & 0xFF;
                    TrieState s = states.get(at);
                    int i = s.chunks.isEmpty() ? 0 : s.chunks.get(s.chunks.size() - 1);
                    while (i < s.bytes.size() && s.bytes.get(i) < value) i++;
                    if (i < s.bytes.size() && s.bytes.get(i) == value) {
                        at = s.next.get(i);
                    } else {
                        states.add(new TrieState());
                        s.bytes.add(i, value);
                        s.next.add(i, states.size() - 1);
                        at = states.size() - 1;
                    }
                }
                TrieState s = states.get(at);
                // A match closes the transitions added so far into a chunk of their own.
                if (!(s.bytes.isEmpty() && !s.chunks.isEmpty())) s.chunks.add(s.bytes.size());
            }
            int end = add();
            return new Ref(trieState(states, 0), end);
        }

        /** One trie state: its chunks in order, the last one (still open) included. */
        private int trieState(List<TrieState> states, int index) {
            TrieState s = states.get(index);
            int alternates = 0;
            int from = 0;
            for (int chunk = 0; chunk <= s.chunks.size(); chunk++) {
                if (chunk > 0) alternates++; // the end of a literal that stops here
                int to = chunk < s.chunks.size() ? s.chunks.get(chunk) : s.bytes.size();
                for (int i = from; i < to; i++) {
                    if (!states.get(s.next.get(i)).bytes.isEmpty()) trieState(states, s.next.get(i));
                }
                int width = to - from;
                if (width == 1) add();
                else if (width > 1) add(width * TRANSITION);
                if (width > 0) alternates++;
                from = to;
            }
            return addUnion(alternates * ALTERNATE);
        }

        private Ref repetition(Hir h) {
            Hir sub = h.sub();
            long min = h.min;
            long max = h.max;
            if (min == 0 && max == 1) {
                int union = addUnion(0);
                Ref inner = c(sub);
                int empty = add();
                patch(union);
                patch(union);
                patch(inner.end);
                return new Ref(union, empty);
            }
            if (max == -1) return atLeast(sub, min);
            Ref prefix = copies(sub, min);
            if (min == max) return prefix;
            int empty = add();
            int previous = prefix.end;
            for (long i = min; i < max; i++) {
                int union = addUnion(0);
                Ref inner = c(sub);
                patch(previous);
                patch(union);
                patch(union);
                previous = inner.end;
            }
            patch(previous);
            return new Ref(prefix.start, empty);
        }

        private Ref atLeast(Hir sub, long n) {
            if (n == 0) {
                if (minimumLength(sub) > 0) {
                    int union = addUnion(0);
                    Ref inner = c(sub);
                    patch(union);
                    patch(inner.end);
                    return new Ref(union, union);
                }
                Ref inner = c(sub);
                int plus = addUnion(0);
                patch(inner.end);
                patch(plus);
                int question = addUnion(0);
                int empty = add();
                patch(question);
                patch(question);
                patch(plus);
                return new Ref(question, empty);
            }
            if (n == 1) {
                Ref inner = c(sub);
                int union = addUnion(0);
                patch(inner.end);
                patch(union);
                return new Ref(inner.start, union);
            }
            Ref prefix = copies(sub, n - 1);
            Ref last = c(sub);
            int union = addUnion(0);
            patch(prefix.end);
            patch(last.end);
            patch(union);
            return new Ref(prefix.start, union);
        }

        private Ref classOf(Hir h) {
            int[] r = h.set;
            if (r.length == 0 || r[r.length - 1] <= 0x7F) {
                int end = add();
                return new Ref(add(r.length / 2 * TRANSITION), end);
            }
            return reverse ? classReversed(h.sequences()) : classForward(h.sequences());
        }

        private static long hashStep(long hash, long x) {
            return (hash ^ x) * 0x100000001B3L;
        }

        private static final long HASH_START = 0xcbf29ce484222325L;

        /** A state not built yet: its transitions, and the range of the one still open. */
        private static final class Pending {
            final Ints transitions = new Ints();
            int start = -1;
            int end = -1;

            Pending(int start, int end) {
                this.start = start;
                this.end = end;
            }

            void freeze(int next) {
                if (start == -1) return;
                transitions.add(start, end);
                transitions.add(next);
                start = -1;
            }
        }

        /** Daciuk's construction over the sorted byte sequences, with a bounded cache ({@code Utf8Compiler}). */
        private Ref classForward(List<byte[]> sequences) {
            int target = add();
            stamp++;
            List<Pending> open = new ArrayList<>();
            open.add(new Pending(-1, -1));
            for (byte[] sequence : sequences) {
                int length = sequence.length / 2;
                int shared = 0;
                while (shared < length && shared < open.size() && open.get(shared).start == (sequence[2 * shared] & 0xFF)
                        && open.get(shared).end == (sequence[2 * shared + 1] & 0xFF)) {
                    shared++;
                }
                compileFrom(open, shared, target);
                Pending top = open.get(open.size() - 1);
                top.start = sequence[2 * shared] & 0xFF;
                top.end = sequence[2 * shared + 1] & 0xFF;
                for (int i = shared + 1; i < length; i++) {
                    open.add(new Pending(sequence[2 * i] & 0xFF, sequence[2 * i + 1] & 0xFF));
                }
            }
            compileFrom(open, 0, target);
            return new Ref(compiled(open.get(0).transitions.toArray()), target);
        }

        private void compileFrom(List<Pending> open, int from, int target) {
            int next = target;
            while (from + 1 < open.size()) {
                Pending node = open.remove(open.size() - 1);
                node.freeze(next);
                next = compiled(node.transitions.toArray());
            }
            open.get(open.size() - 1).freeze(next);
        }

        private int compiled(int[] node) {
            long hash = HASH_START;
            for (int v : node) hash = hashStep(hash, v);
            int slot = (int) Long.remainderUnsigned(hash, FORWARD_SLOTS);
            if (forwardStamp[slot] == stamp && Arrays.equals(forwardKeys[slot], node)) return forwardIds[slot];
            int id = add(node.length / 3 * TRANSITION);
            forwardStamp[slot] = stamp;
            forwardKeys[slot] = node;
            forwardIds[slot] = id;
            return id;
        }

        /** One path a sequence, sharing what the cache of suffixes still remembers. */
        private Ref classReversed(List<byte[]> sequences) {
            stamp++;
            int union = addUnion(0);
            int end = add();
            for (byte[] sequence : sequences) {
                int from = end;
                for (int i = 0; i < sequence.length; i += 2) {
                    int lo = sequence[i] & 0xFF;
                    int hi = sequence[i + 1] & 0xFF;
                    long hash = hashStep(hashStep(hashStep(HASH_START, from), lo), hi);
                    int slot = (int) Long.remainderUnsigned(hash, REVERSE_SLOTS);
                    int range = lo << 8 | hi;
                    if (reverseStamp[slot] == stamp && reverseFrom[slot] == from && reverseRange[slot] == range) {
                        from = reverseIds[slot];
                        continue;
                    }
                    int id = add();
                    reverseStamp[slot] = stamp;
                    reverseFrom[slot] = from;
                    reverseRange[slot] = range;
                    reverseIds[slot] = id;
                    from = id;
                }
                patch(union);
            }
            return new Ref(union, end);
        }
    }
}
