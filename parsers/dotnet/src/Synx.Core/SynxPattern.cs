// `[pattern:…]`: the dialect of the `regex` crate synx-core checks patterns with,
// matched in time linear in the value.
//
// spec: a pattern the crate does not compile — for its syntax or for its 10 MiB
// size limit — is not checked there, so any gap in dialect was a value accepted by
// one implementation and refused by the other. `System.Text.RegularExpressions`
// reads another dialect (`{` is a literal, `\d` and `(?i)` differ, no scripts),
// so the pattern is read the way `regex-syntax` reads it, over the crate's own
// Unicode tables, and run as a Pike VM over code points.

using System.Text;

namespace Synx;

/// <summary>A <c>[pattern]</c> compiled once.</summary>
internal sealed class SynxPattern
{
    /// <summary>
    /// safety: the crate's size limit stops at some 330 000 states; a program past
    /// this means the size count let something through, and the pattern is refused.
    /// </summary>
    private const int MaxProgram = 1_000_000;
    private const int MaxCached = 256;
    private const int MaxCachedInstructions = 1_000_000;

    private static readonly Dictionary<string, SynxPattern?> Cache = new(StringComparer.Ordinal);
    private static int _cachedInstructions;

    private readonly byte[] _op;
    private readonly int[] _arg;
    private readonly int[] _alt;
    private readonly CharSet[] _sets;
    private readonly (int Min, int Max)[] _runs;
    private readonly bool _anchored;

    private SynxPattern(byte[] op, int[] arg, int[] alt, CharSet[] sets, (int, int)[] runs)
    {
        _runs = runs;
        _op = op;
        _arg = arg;
        _alt = alt;
        _sets = sets;
        _anchored = op[0] == OpAssert && arg[0] == Parser.TextStart;
    }

    /// <summary>
    /// <see cref="Compile"/> behind a cache shared by all threads.
    /// safety: bounded twice — by the number of patterns and by the instructions they hold.
    /// </summary>
    internal static SynxPattern? Cached(string source)
    {
        lock (Cache)
        {
            if (Cache.TryGetValue(source, out var known)) return known;
        }
        var made = Compile(source);
        var size = made?._op.Length ?? 1;
        lock (Cache)
        {
            if (Cache.TryGetValue(source, out var known)) return known;
            if (Cache.Count >= MaxCached || _cachedInstructions + size > MaxCachedInstructions)
            {
                Cache.Clear();
                _cachedInstructions = 0;
            }
            Cache[source] = made;
            _cachedInstructions += size;
        }
        return made;
    }

    /// <summary>The compiled pattern, or null when the <c>regex</c> crate would refuse it.</summary>
    internal static SynxPattern? Compile(string source)
    {
        try
        {
            var tree = new Parser(CodePoints(source)).Parse();
            if (SizeLimit.Exceeds(tree)) return null;
            var draft = new Builder();
            draft.Emit(tree);
            draft.Add(OpMatch);
            return new SynxPattern(draft.Op.ToArray(), draft.Arg.ToArray(), draft.Alt.ToArray(), draft.Sets.ToArray(), draft.Runs.ToArray());
        }
        catch (Refused)
        {
            return null;
        }
    }

    private static int[] CodePoints(string s)
    {
        var list = new List<int>(s.Length);
        for (var i = 0; i < s.Length; i++)
        {
            if (char.IsHighSurrogate(s[i]) && i + 1 < s.Length && char.IsLowSurrogate(s[i + 1]))
                list.Add(char.ConvertToUtf32(s[i], s[++i]));
            else
                list.Add(s[i]);
        }
        return list.ToArray();
    }

    // ── the matcher ──

    private const byte OpChar = 0, OpSplit = 1, OpJmp = 2, OpAssert = 3, OpMatch = 4, OpRun = 5;

    /// <summary>A counted repetition of one character set at least this long is one <c>OpRun</c>.</summary>
    private const int RunFrom = 32;

    /// <summary>Whether the pattern matches anywhere in <paramref name="value"/> (Rust <c>Regex::is_match</c>).</summary>
    internal bool IsMatch(string value)
    {
        var n = _op.Length;
        var mark = new int[n];
        var clist = new int[2 * n];
        var nlist = new int[n];
        var stack = new int[2 * n + 2];
        var ccount = 0;
        var gen = 0;
        var prev = -1;
        var i = 0;
        var matched = false;
        // Per `OpRun`: the positions its threads entered at, oldest first; `live` holds those with any.
        var entries = _runs.Length == 0 ? null : new Queue<int>?[_runs.Length];
        var live = new List<int>();
        var position = 0;
        while (true)
        {
            var next = -1;
            var width = 0;
            if (i < value.Length)
            {
                next = value[i];
                width = 1;
                if (char.IsHighSurrogate(value[i]) && i + 1 < value.Length && char.IsLowSurrogate(value[i + 1]))
                {
                    next = char.ConvertToUtf32(value[i], value[i + 1]);
                    width = 2;
                }
            }
            gen++;
            var ncount = 0;
            for (var k = 0; k < ccount; k++) Follow(clist[k]);
            // Unanchored: a thread starts at every position; behind `^` only at the first.
            if (i == 0 || !_anchored) Follow(0);
            if (matched || next < 0 || (ncount == 0 && live.Count == 0 && _anchored)) return matched;
            ccount = 0;
            for (var k = 0; k < ncount; k++)
            {
                var at = nlist[k];
                if (_sets[_arg[at]].Has(next)) clist[ccount++] = at + 1;
            }
            position++;
            // perf: the threads inside a repetition read the same set, so they move or die
            // together — one step for all of them, where `a{100000}` took 100 000.
            for (var k = live.Count - 1; k >= 0; k--)
            {
                var at = live[k];
                var queue = entries![_alt[at]]!;
                var (min, max) = _runs[_alt[at]];
                if (!_sets[_arg[at]].Has(next)) queue.Clear();
                while (max >= 0 && queue.Count > 0 && position - queue.Peek() > max) queue.Dequeue();
                if (queue.Count == 0)
                {
                    live[k] = live[^1];
                    live.RemoveAt(live.Count - 1);
                }
                else if (position - queue.Peek() >= min) clist[ccount++] = at + 1;
            }
            prev = next;
            i += width;

            // Every instruction reachable from `start` without reading a character.
            void Follow(int start)
            {
                var sp = 0;
                stack[sp++] = start;
                while (sp > 0)
                {
                    var at = stack[--sp];
                    if (mark[at] == gen) continue;
                    mark[at] = gen;
                    switch (_op[at])
                    {
                        case OpChar: nlist[ncount++] = at; break;
                        case OpRun:
                            var queue = entries![_alt[at]] ??= new Queue<int>();
                            var (min, max) = _runs[_alt[at]];
                            if (queue.Count == 0) live.Add(at);
                            // Without an upper bound the oldest thread does all the others can.
                            if (max >= 0 || queue.Count == 0) queue.Enqueue(position);
                            if (min == 0) stack[sp++] = at + 1;
                            break;
                        case OpJmp: stack[sp++] = _arg[at]; break;
                        case OpSplit: stack[sp++] = _alt[at]; stack[sp++] = _arg[at]; break;
                        case OpAssert:
                            if (Holds(_arg[at], prev, next)) stack[sp++] = at + 1;
                            break;
                        default: matched = true; break;
                    }
                }
            }
        }
    }

    private static bool IsAsciiWord(int c) =>
        c is (>= '0' and <= '9') or (>= 'A' and <= 'Z') or (>= 'a' and <= 'z') or '_';

    private static bool Holds(int kind, int prev, int next)
    {
        switch (kind)
        {
            case Parser.TextStart: return prev < 0;
            case Parser.TextEnd: return next < 0;
            case Parser.LineStart: return prev < 0 || prev == '\n';
            case Parser.LineEnd: return next < 0 || next == '\n';
            // `\r\n` is one line break: nothing starts or ends inside it.
            case Parser.LineStartCrlf: return prev < 0 || prev == '\n' || (prev == '\r' && next != '\n');
            case Parser.LineEndCrlf: return next < 0 || next == '\r' || (next == '\n' && prev != '\r');
        }
        var ascii = (kind & Parser.Ascii) != 0;
        var wp = prev >= 0 && (ascii ? IsAsciiWord(prev) : Unicode.Word.Has(prev));
        var wn = next >= 0 && (ascii ? IsAsciiWord(next) : Unicode.Word.Has(next));
        return (kind & ~Parser.Ascii) switch
        {
            Parser.WordBoundary => wp != wn,
            Parser.NotWordBoundary => wp == wn,
            Parser.WordStart => !wp && wn,
            Parser.WordEnd => wp && !wn,
            Parser.WordStartHalf => !wp,
            Parser.WordEndHalf => !wn,
            _ => false,
        };
    }

    private sealed class Refused : Exception;

    // ── sets of code points ──

    /// <summary>Normalized inclusive ranges <c>[lo0, hi0, lo1, hi1, …]</c>.</summary>
    private sealed class CharSet
    {
        internal readonly int[] R;
        private readonly ulong _low, _high;

        internal CharSet(int[] normalized)
        {
            R = normalized;
            for (var c = 0; c < 128; c++)
            {
                if (!Search(c)) continue;
                if (c < 64) _low |= 1UL << c;
                else _high |= 1UL << (c - 64);
            }
        }

        internal bool Has(int c)
        {
            if (c < 64) return (_low & (1UL << c)) != 0;
            return c < 128 ? (_high & (1UL << (c - 64))) != 0 : Search(c);
        }

        private bool Search(int c)
        {
            int lo = 0, hi = (R.Length >> 1) - 1;
            while (lo <= hi)
            {
                var mid = (lo + hi) >> 1;
                if (c < R[2 * mid]) hi = mid - 1;
                else if (c > R[2 * mid + 1]) lo = mid + 1;
                else return true;
            }
            return false;
        }
    }

    private const int MaxScalar = 0x10FFFF;

    private static class Ranges
    {
        internal static int[] Normalize(List<int> pairs)
        {
            var n = pairs.Count / 2;
            var sorted = new (int Lo, int Hi)[n];
            for (var i = 0; i < n; i++) sorted[i] = (pairs[2 * i], pairs[2 * i + 1]);
            Array.Sort(sorted);
            var result = new List<int>(pairs.Count);
            foreach (var (lo, hi) in sorted)
            {
                if (result.Count > 0 && lo <= result[^1] + 1)
                {
                    if (hi > result[^1]) result[^1] = hi;
                }
                else
                {
                    result.Add(lo);
                    result.Add(hi);
                }
            }
            return result.ToArray();
        }

        internal static int[] Of(params int[] pairs) => Normalize(new List<int>(pairs));

        internal static int[] Union(IEnumerable<int[]> parts)
        {
            var all = new List<int>();
            foreach (var p in parts) all.AddRange(p);
            return Normalize(all);
        }

        /// <summary>Every scalar value outside <paramref name="r"/>: surrogates belong to neither side.</summary>
        internal static int[] Complement(int[] r)
        {
            var result = new List<int>(r.Length + 2);
            void Gap(int lo, int hi)
            {
                if (lo > hi) return;
                if (lo < 0xD800) { result.Add(lo); result.Add(Math.Min(hi, 0xD7FF)); }
                if (hi > 0xDFFF) { result.Add(Math.Max(lo, 0xE000)); result.Add(hi); }
            }
            var next = 0;
            for (var i = 0; i < r.Length; i += 2)
            {
                Gap(next, r[i] - 1);
                next = r[i + 1] + 1;
            }
            Gap(next, MaxScalar);
            return result.ToArray();
        }

        internal static int[] Intersect(int[] a, int[] b)
        {
            var result = new List<int>();
            int i = 0, j = 0;
            while (i < a.Length && j < b.Length)
            {
                var lo = Math.Max(a[i], b[j]);
                var hi = Math.Min(a[i + 1], b[j + 1]);
                if (lo <= hi) { result.Add(lo); result.Add(hi); }
                if (a[i + 1] < b[j + 1]) i += 2;
                else j += 2;
            }
            return result.ToArray();
        }

        internal static int[] Minus(int[] a, int[] b) => Intersect(a, Complement(b));
    }

    // ── Unicode tables ──

    private static class Unicode
    {
        private const string Digits = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz+/";

        private static readonly (int Code, int[] Others)[] Folding = ReadFolding();
        private static readonly Dictionary<string, string> Names = Unpack(SynxPatternTables.PropertyNames);
        private static readonly Dictionary<string, Dictionary<string, string>> Values =
            SynxPatternTables.PropertyValues.ToDictionary(p => p.Key, p => Unpack(p.Value), StringComparer.Ordinal);

        internal static readonly CharSet Word = new(Table("perl_word"));
        internal static readonly CharSet Digit = new(Table("gc:Decimal_Number"));
        internal static readonly CharSet Space = new(Table("bool:White_Space"));
        private static readonly CharSet Alphabetic = new(Table("bool:Alphabetic"));
        private static readonly CharSet Number = new(Table("gc:Number"));

        internal static bool IsAlphabetic(int c) => Alphabetic.Has(c);
        internal static bool IsAlphanumeric(int c) => Alphabetic.Has(c) || Number.Has(c);

        private static Dictionary<string, string> Unpack(string packed)
        {
            var map = new Dictionary<string, string>(StringComparer.Ordinal);
            foreach (var pair in packed.Split(';'))
            {
                var eq = pair.IndexOf('=');
                map[pair[..eq]] = pair[(eq + 1)..];
            }
            return map;
        }

        private static int Varint(string s, ref int pos)
        {
            int v = 0, shift = 0, d;
            do
            {
                d = Digits.IndexOf(s[pos++]);
                v |= (d & 31) << shift;
                shift += 5;
            } while ((d & 32) != 0);
            return v;
        }

        private static (int, int[])[] ReadFolding()
        {
            var s = SynxPatternTables.CaseFolding;
            var list = new List<(int, int[])>();
            int pos = 0, code = 0;
            while (pos < s.Length)
            {
                code += Varint(s, ref pos);
                var others = new int[Varint(s, ref pos)];
                for (var i = 0; i < others.Length; i++) others[i] = Varint(s, ref pos);
                list.Add((code, others));
            }
            return list.ToArray();
        }

        /// <summary>A table by name; a name the crate has no table for is a pattern it refuses.</summary>
        private static int[] Table(string name)
        {
            if (!SynxPatternTables.Sets.TryGetValue(name, out var s)) throw new Refused();
            var result = new List<int>();
            int pos = 0, next = 0;
            while (pos < s.Length)
            {
                var lo = next + Varint(s, ref pos);
                var hi = lo + Varint(s, ref pos);
                result.Add(lo);
                result.Add(hi);
                next = hi + 1;
            }
            return result.ToArray();
        }

        /// <summary>The members of <paramref name="r"/> and every character equal to one when case is ignored.</summary>
        internal static int[] Fold(int[] r)
        {
            var result = new List<int>(r);
            var j = 0;
            for (var i = 0; i < r.Length; i += 2)
            {
                // The first folding entry at or past the start of the range.
                var hi = Folding.Length;
                while (j < hi)
                {
                    var mid = (j + hi) >> 1;
                    if (Folding[mid].Code < r[i]) j = mid + 1;
                    else hi = mid;
                }
                for (; j < Folding.Length && Folding[j].Code <= r[i + 1]; j++)
                    foreach (var o in Folding[j].Others) { result.Add(o); result.Add(o); }
            }
            return result.Count == r.Length ? r : Ranges.Normalize(result);
        }

        /// <summary>UAX44-LM3 as the crate applies it: no <c>is</c>, space, <c>_</c>, <c>-</c> or non-ASCII; lower case.</summary>
        private static string Normalize(string name)
        {
            var isPrefix = name.Length >= 2 && (name[0] | 0x20) == 'i' && (name[1] | 0x20) == 's'
                && name[0] < 128 && name[1] < 128;
            var sb = new StringBuilder();
            for (var i = isPrefix ? 2 : 0; i < name.Length; i++)
            {
                var c = name[i];
                if (c is ' ' or '_' or '-' || c > 0x7F) continue;
                sb.Append(char.ToLowerInvariant(c));
            }
            var result = sb.ToString();
            // `isc` is an abbreviation of its own, not `is` + `c`.
            return isPrefix && result == "c" ? "isc" : result;
        }

        private static int[]? GeneralCategory(string norm)
        {
            var canon = norm switch
            {
                "any" => "Any",
                "assigned" => "Assigned",
                "ascii" => "ASCII",
                _ => Values["General_Category"].GetValueOrDefault(norm),
            };
            return canon switch
            {
                null => null,
                "Any" => new[] { 0, MaxScalar },
                "ASCII" => new[] { 0, 0x7F },
                "Assigned" => Ranges.Complement(Table("gc:Unassigned")),
                _ => Table("gc:" + canon),
            };
        }

        /// <summary><c>\pL</c>, <c>\p{Greek}</c>: a binary property, then a general category, then a script.</summary>
        internal static int[] Named(string name)
        {
            var norm = Normalize(name);
            // `cf`, `sc` and `lc` are categories here, though each also abbreviates a property.
            if (norm is not ("cf" or "sc" or "lc") && Names.TryGetValue(norm, out var prop))
                return Table("bool:" + prop);
            if (GeneralCategory(norm) is { } gc) return gc;
            return Values["Script"].TryGetValue(norm, out var sc) ? Table("sc:" + sc) : throw new Refused();
        }

        /// <summary><c>\p{name=value}</c> and its <c>:</c> and <c>!=</c> forms.</summary>
        internal static int[] Valued(string name, string value)
        {
            if (!Names.TryGetValue(Normalize(name), out var prop)) throw new Refused();
            var norm = Normalize(value);
            if (prop == "General_Category") return GeneralCategory(norm) ?? throw new Refused();
            if (!Values.TryGetValue(prop, out var values) || !values.TryGetValue(norm, out var canon))
                throw new Refused();
            switch (prop)
            {
                case "Script": return Table("sc:" + canon);
                case "Script_Extensions": return Table("scx:" + canon);
                case "Grapheme_Cluster_Break": return Table("gcb:" + canon);
                case "Word_Break": return Table("wb:" + canon);
                case "Sentence_Break": return Table("sb:" + canon);
                case "Age":
                    // An age takes in every version before it; the table lists them oldest first.
                    var all = new List<int[]>();
                    var found = false;
                    foreach (var key in SynxPatternTables.Sets.Keys
                                 .Where(k => k.StartsWith("age:", StringComparison.Ordinal))
                                 .OrderBy(k => Version.Parse(k[5..].Replace('_', '.'))))
                    {
                        all.Add(Table(key));
                        if (key == "age:" + canon) { found = true; break; }
                    }
                    return found ? Ranges.Union(all) : throw new Refused();
                default: throw new Refused();
            }
        }
    }

    // ── the syntax tree ──

    private enum Kind { Empty, Lit, Set, Cat, Alt, Rep, Cap, Assert }

    /// <summary>
    /// The pattern as the crate's translator leaves it, before its simplifications.
    /// <c>H</c> is how deep the crate's syntax tree is under the node.
    /// </summary>
    private sealed class Node
    {
        internal Kind K;
        internal int H;
        /// <summary>The character of a literal, or the kind of an assertion.</summary>
        internal int C;
        internal int[] Set = Array.Empty<int>();
        internal List<Node> Items = new();
        internal long Min;
        /// <summary>-1: unbounded.</summary>
        internal long Max;
    }

    // ── the parser (regex-syntax 0.8, step for step) ──

    private sealed class Parser
    {
        internal const int TextStart = 0, TextEnd = 1, LineStart = 2, LineEnd = 3, LineStartCrlf = 4, LineEndCrlf = 5;
        internal const int WordBoundary = 6, NotWordBoundary = 7, WordStart = 8, WordEnd = 9;
        internal const int WordStartHalf = 10, WordEndHalf = 11;
        /// <summary>Added to a word assertion under <c>(?-u)</c>.</summary>
        internal const int Ascii = 16;

        private const int NestLimit = 250;
        private const long MaxCount = uint.MaxValue;
        private const int SetAnd = 1, SetMinus = 2, SetXor = 3;

        private struct Flags { internal bool I, M, S, R, U, X; }

        /// <summary>Flags on their own (<c>(?i)</c>): nothing a quantifier can repeat.</summary>
        private static readonly Node FlagsOnly = new() { K = Kind.Empty };

        private enum P { Lit, Perl, Uni, Assert }

        /// <summary>One primitive: a literal, a class or an assertion.</summary>
        private record struct Prim(P K, int C = 0, bool Byte = false, bool Negated = false, int[]? Set = null, bool Word = false);

        private readonly int[] _cps;
        private int _pos;
        private Flags _flags = new() { U = true };
        private readonly HashSet<string> _names = new(StringComparer.Ordinal);
        private int _depth;

        internal Parser(int[] cps) => _cps = cps;

        internal Node Parse()
        {
            var node = Alternation();
            if (!Eof) throw new Refused(); // a `)` nothing opened
            return node;
        }

        // The cursor, as regex-syntax moves it.
        private bool Eof => _pos >= _cps.Length;
        private int Char => _pos < _cps.Length ? _cps[_pos] : -1;
        private int Peek => _pos + 1 < _cps.Length ? _cps[_pos + 1] : -1;

        private bool Bump()
        {
            if (Eof) return false;
            _pos++;
            return !Eof;
        }

        private static bool IsSpace(int c) => c >= 0 && Unicode.Space.Has(c);
        private static bool IsAsciiDigit(int c) => c is >= '0' and <= '9';
        private static bool IsAsciiLetter(int c) => c is (>= 'a' and <= 'z') or (>= 'A' and <= 'Z');

        private void BumpSpace()
        {
            if (!_flags.X) return;
            while (!Eof)
            {
                if (IsSpace(Char)) _pos++;
                else if (Char == '#')
                {
                    _pos++;
                    while (!Eof)
                        if (_cps[_pos++] == '\n') break;
                }
                else break;
            }
        }

        private bool BumpAndBumpSpace()
        {
            if (!Bump()) return false;
            BumpSpace();
            return !Eof;
        }

        private bool BumpIf(string prefix)
        {
            for (var i = 0; i < prefix.Length; i++)
                if (_pos + i >= _cps.Length || _cps[_pos + i] != prefix[i]) return false;
            _pos += prefix.Length;
            return true;
        }

        /// <summary>
        /// The character after the current one, past whitespace under <c>(?x)</c>, with the
        /// crate's quirk: a <c>#</c> on the way is stepped over and what follows it answers.
        /// </summary>
        private int PeekSpace()
        {
            if (!_flags.X) return Peek;
            if (Eof) return -1;
            var inComment = false;
            for (var i = _pos + 1; i < _cps.Length; i++)
            {
                var c = _cps[i];
                if (IsSpace(c)) continue;
                if (!inComment && c == '#') { inComment = true; continue; }
                return c;
            }
            return Peek;
        }

        private static int Deep(int h) => h > NestLimit ? throw new Refused() : h;

        private static Node Concat(List<Node> items)
        {
            if (items.Count == 0) return new Node { K = Kind.Empty };
            if (items.Count == 1) return items[0] == FlagsOnly ? new Node { K = Kind.Empty } : items[0];
            var h = items.Max(n => n.H);
            return new Node { K = Kind.Cat, Items = items.Where(n => n != FlagsOnly).ToList(), H = Deep(h + 1) };
        }

        private Node Alternation()
        {
            // safety: the recursion is cut where the crate would refuse the nesting anyway.
            if (++_depth > 2 * NestLimit) throw new Refused();
            var branches = new List<Node>();
            var items = new List<Node>();
            while (true)
            {
                BumpSpace();
                if (Eof) break;
                var c = Char;
                if (c == ')') break;
                if (c == '|') { branches.Add(Concat(items)); items = new(); Bump(); }
                else if (c == '(') items.Add(Group());
                else if (c == '[') items.Add(Bracketed());
                else if (c is '?' or '*' or '+') Uncounted(items, c);
                else if (c == '{') Counted(items);
                else items.Add(PrimitiveNode());
            }
            _depth--;
            if (branches.Count == 0) return Concat(items);
            branches.Add(Concat(items));
            return new Node { K = Kind.Alt, Items = branches, H = Deep(branches.Max(b => b.H) + 1) };
        }

        /// <summary>The expression a quantifier repeats: the last one, and not a bare <c>(?i)</c>.</summary>
        private static Node Repeated(List<Node> items)
        {
            if (items.Count == 0 || items[^1] == FlagsOnly) throw new Refused();
            var last = items[^1];
            items.RemoveAt(items.Count - 1);
            return last;
        }

        private static Node Rep(Node node, long min, long max) =>
            new() { K = Kind.Rep, Items = new() { node }, Min = min, Max = max, H = Deep(node.H + 1) };

        private void Uncounted(List<Node> items, int op)
        {
            var node = Repeated(items);
            // A `?` after the operator makes it lazy, which a yes/no match does not see.
            if (Bump() && Char == '?') Bump();
            items.Add(Rep(node, op == '+' ? 1 : 0, op == '?' ? 1 : -1));
        }

        private void Counted(List<Node> items)
        {
            var node = Repeated(items);
            if (!BumpAndBumpSpace()) throw new Refused();
            var min = Decimal();
            var max = min;
            if (Eof) throw new Refused();
            if (Char == ',')
            {
                if (!BumpAndBumpSpace()) throw new Refused();
                max = Char != '}' ? Decimal() : -1;
            }
            if (Eof || Char != '}') throw new Refused();
            if (BumpAndBumpSpace() && Char == '?') Bump();
            if (max != -1 && min > max) throw new Refused();
            items.Add(Rep(node, min, max));
        }

        private long Decimal()
        {
            while (!Eof && IsSpace(Char)) _pos++;
            var digits = 0;
            long value = 0;
            while (!Eof && IsAsciiDigit(Char))
            {
                if (value <= MaxCount) value = value * 10 + (Char - '0');
                digits++;
                BumpAndBumpSpace();
            }
            while (!Eof && IsSpace(Char)) BumpAndBumpSpace();
            if (digits == 0 || value > MaxCount) throw new Refused();
            return value;
        }

        private Node Group()
        {
            Bump();
            BumpSpace();
            if (BumpIf("?=") || BumpIf("?!") || BumpIf("?<=") || BumpIf("?<!")) throw new Refused(); // look-around
            var saved = _flags;
            var capture = true;
            if (BumpIf("?P<") || BumpIf("?<")) CaptureName();
            else if (BumpIf("?"))
            {
                if (Eof) throw new Refused();
                var (on, off, count) = FlagItems();
                var end = Char;
                Bump();
                if (end == ')')
                {
                    // `(?)` sets nothing: the crate reads a quantifier with nothing to repeat.
                    if (count == 0) throw new Refused();
                    ApplyFlags(on, off);
                    return FlagsOnly;
                }
                ApplyFlags(on, off);
                capture = false;
            }
            var inner = Alternation();
            if (Char != ')') throw new Refused();
            Bump();
            _flags = saved;
            var h = Deep(inner.H + 1);
            if (capture) return new Node { K = Kind.Cap, Items = new() { inner }, H = h };
            // A group is one expression: a quantifier after it repeats all of it.
            return new Node
            {
                K = inner.K, H = h, C = inner.C, Set = inner.Set, Items = inner.Items, Min = inner.Min, Max = inner.Max,
            };
        }

        private void CaptureName()
        {
            if (Eof) throw new Refused();
            var start = _pos;
            while (Char != '>')
            {
                var c = Char;
                var ok = c == '_' || (_pos == start
                    ? Unicode.IsAlphabetic(c)
                    : c is '.' or '[' or ']' || Unicode.IsAlphanumeric(c));
                if (!ok || !Bump()) throw new Refused();
            }
            var name = new StringBuilder();
            for (var i = start; i < _pos; i++) name.Append(char.ConvertFromUtf32(_cps[i]));
            Bump();
            if (name.Length == 0 || !_names.Add(name.ToString())) throw new Refused();
        }

        private (string On, string Off, int Count) FlagItems()
        {
            var on = "";
            var off = "";
            bool negated = false, dangling = false;
            var count = 0;
            while (Char != ':' && Char != ')')
            {
                var c = Char;
                if (c == '-')
                {
                    if (negated) throw new Refused();
                    negated = true;
                    dangling = true;
                }
                else
                {
                    if (c is not ('i' or 'm' or 's' or 'U' or 'u' or 'R' or 'x')) throw new Refused();
                    var flag = (char)c;
                    if (on.Contains(flag) || off.Contains(flag)) throw new Refused();
                    if (negated) off += flag;
                    else on += flag;
                    dangling = false;
                }
                count++;
                if (!Bump()) throw new Refused();
            }
            if (dangling) throw new Refused();
            return (on, off, count);
        }

        private void ApplyFlags(string on, string off)
        {
            foreach (var (letters, value) in new[] { (on, true), (off, false) })
                foreach (var f in letters)
                    switch (f)
                    {
                        case 'i': _flags.I = value; break;
                        case 'm': _flags.M = value; break;
                        case 's': _flags.S = value; break;
                        case 'R': _flags.R = value; break;
                        case 'u': _flags.U = value; break;
                        case 'x': _flags.X = value; break;
                        // `U` swaps greedy and lazy: no difference to a yes/no match.
                    }
        }

        private static Node SetNode(int[] set, int h = 0) => new() { K = Kind.Set, Set = set, H = h };
        private static Node Assertion(int kind) => new() { K = Kind.Assert, C = kind };

        private Node PrimitiveNode()
        {
            var c = Char;
            if (c == '\\') return PrimNode(Escape());
            Bump();
            if (c == '.')
            {
                // Without Unicode a dot is any byte, and a byte need not be a character.
                if (!_flags.U) throw new Refused();
                if (_flags.S) return SetNode(Ranges.Of(0, 0xD7FF, 0xE000, MaxScalar));
                return SetNode(_flags.R
                    ? Ranges.Of(0, 9, 11, 12, 14, 0xD7FF, 0xE000, MaxScalar)
                    : Ranges.Of(0, 9, 11, 0xD7FF, 0xE000, MaxScalar));
            }
            if (c == '^') return Assertion(_flags.M ? (_flags.R ? LineStartCrlf : LineStart) : TextStart);
            if (c == '$') return Assertion(_flags.M ? (_flags.R ? LineEndCrlf : LineEnd) : TextEnd);
            return LiteralNode(c, false);
        }

        private Node PrimNode(Prim p) => p.K switch
        {
            P.Lit => LiteralNode(p.C, p.Byte),
            P.Assert => Assertion(p.Word && !_flags.U ? p.C | Ascii : p.C),
            P.Perl => SetNode(PerlSet(p.C, p.Negated)),
            _ => SetNode(UnicodeSet(p.Set!, p.Negated)),
        };

        private Node LiteralNode(int c, bool isByte)
        {
            var lit = new Node { K = Kind.Lit, C = c };
            if (_flags.U)
            {
                if (!_flags.I) return lit;
                var folded = Unicode.Fold(new[] { c, c });
                return folded.Length == 2 && folded[0] == folded[1] ? lit : SetNode(folded);
            }
            // `(?-u)`: `\xNN` past 7F is a lone byte, which is not text.
            if (isByte && c > 0x7F) throw new Refused();
            return _flags.I && IsAsciiLetter(c) ? SetNode(Ranges.Of(c, c, c ^ 0x20, c ^ 0x20)) : lit;
        }

        /// <summary>The escape at the cursor (on its <c>\</c>), consumed.</summary>
        private Prim Escape()
        {
            if (!Bump()) throw new Refused();
            var c = Char;
            // Back-references and octal escapes are not part of the dialect.
            if (IsAsciiDigit(c)) throw new Refused();
            if (c is 'x' or 'u' or 'U') return Hex(c);
            if (c is 'p' or 'P') return UnicodeClass(c == 'P');
            Bump();
            switch (c)
            {
                case 'd' or 'D': return new Prim(P.Perl, 0, Negated: c == 'D');
                case 's' or 'S': return new Prim(P.Perl, 1, Negated: c == 'S');
                case 'w' or 'W': return new Prim(P.Perl, 2, Negated: c == 'W');
                case 'a': return new Prim(P.Lit, 7);
                case 'f': return new Prim(P.Lit, 12);
                case 't': return new Prim(P.Lit, 9);
                case 'n': return new Prim(P.Lit, 10);
                case 'r': return new Prim(P.Lit, 13);
                case 'v': return new Prim(P.Lit, 11);
                case 'A': return new Prim(P.Assert, TextStart);
                case 'z': return new Prim(P.Assert, TextEnd);
                case 'B': return new Prim(P.Assert, NotWordBoundary, Word: true);
                case '<': return new Prim(P.Assert, WordStart, Word: true);
                case '>': return new Prim(P.Assert, WordEnd, Word: true);
                case 'b':
                    var special = !Eof && Char == '{' ? SpecialWordBoundary() : -1;
                    return new Prim(P.Assert, special != -1 ? special : WordBoundary, Word: true);
            }
            // Any other ASCII character that is not a letter or a digit stands for itself.
            if (c < 128 && !IsAsciiLetter(c)) return new Prim(P.Lit, c);
            throw new Refused();
        }

        /// <summary><c>{start}</c> and its kin after <c>\b</c>, or -1 when a repetition count follows.</summary>
        private int SpecialWordBoundary()
        {
            var start = _pos;
            static bool IsNameChar(int c) => IsAsciiLetter(c) || c == '-';
            if (!BumpAndBumpSpace()) throw new Refused();
            if (!IsNameChar(Char))
            {
                _pos = start;
                return -1;
            }
            var name = new StringBuilder();
            while (!Eof && IsNameChar(Char))
            {
                name.Append((char)Char);
                BumpAndBumpSpace();
            }
            if (Eof || Char != '}') throw new Refused();
            Bump();
            return name.ToString() switch
            {
                "start" => WordStart,
                "end" => WordEnd,
                "start-half" => WordStartHalf,
                "end-half" => WordEndHalf,
                _ => throw new Refused(),
            };
        }

        private Prim Hex(int kind)
        {
            if (!BumpAndBumpSpace()) throw new Refused();
            var value = 0;
            var digits = 0;
            var isFixed = false;
            void Digit()
            {
                var d = Char;
                if (d is not ((>= '0' and <= '9') or (>= 'a' and <= 'f') or (>= 'A' and <= 'F'))) throw new Refused();
                if (value <= MaxScalar) value = value * 16 + (d <= '9' ? d - '0' : (d | 0x20) - 'a' + 10);
                digits++;
            }
            if (Char == '{')
            {
                while (BumpAndBumpSpace() && Char != '}') Digit();
                if (Eof) throw new Refused();
                BumpAndBumpSpace();
                if (digits == 0) throw new Refused();
            }
            else
            {
                isFixed = true;
                var count = kind == 'x' ? 2 : kind == 'u' ? 4 : 8;
                for (var i = 0; i < count; i++)
                {
                    if (i > 0 && !BumpAndBumpSpace()) throw new Refused();
                    Digit();
                }
                BumpAndBumpSpace();
            }
            if (value > MaxScalar || value is >= 0xD800 and <= 0xDFFF) throw new Refused();
            return new Prim(P.Lit, value, Byte: isFixed && kind == 'x');
        }

        private Prim UnicodeClass(bool upper)
        {
            if (!BumpAndBumpSpace()) throw new Refused();
            var negated = upper;
            int[] set;
            if (Char == '{')
            {
                var sb = new StringBuilder();
                while (BumpAndBumpSpace() && Char != '}') sb.Append(Text(Char));
                if (Eof) throw new Refused();
                Bump();
                var body = sb.ToString();
                var at = body.IndexOf("!=", StringComparison.Ordinal);
                if (at >= 0)
                {
                    set = Unicode.Valued(body[..at], body[(at + 2)..]);
                    negated = !upper;
                }
                else if ((at = body.IndexOf(':')) >= 0 || (at = body.IndexOf('=')) >= 0)
                    set = Unicode.Valued(body[..at], body[(at + 1)..]);
                else
                    set = Unicode.Named(body);
            }
            else
            {
                var c = Char;
                if (c == '\\') throw new Refused();
                BumpAndBumpSpace();
                set = Unicode.Named(Text(c));
            }
            // No Unicode classes without Unicode.
            return new Prim(P.Uni, Negated: negated, Set: set);

            static string Text(int cp) => cp is >= 0xD800 and <= 0xDFFF ? "\uFFFD" : char.ConvertFromUtf32(cp);
        }

        private int[] PerlSet(int which, bool negated)
        {
            if (_flags.U)
            {
                var set = (which == 0 ? Unicode.Digit : which == 1 ? Unicode.Space : Unicode.Word).R;
                return negated ? Ranges.Complement(set) : set;
            }
            // Negated, any of the three takes in bytes past 7F.
            if (negated) throw new Refused();
            return which == 0 ? Ranges.Of('0', '9')
                : which == 1 ? Ranges.Of(9, 13, 32, 32)
                : Ranges.Of('0', '9', 'A', 'Z', '_', '_', 'a', 'z');
        }

        private int[] UnicodeSet(int[] set, bool negated)
        {
            if (!_flags.U) throw new Refused();
            // Folded before it is negated, as the crate does.
            if (_flags.I) set = Unicode.Fold(set);
            return negated ? Ranges.Complement(set) : set;
        }

        /// <summary>All <c>(?i-u)</c> folds: ASCII letters.</summary>
        private static int[] FoldAscii(int[] set)
        {
            var letters = Ranges.Intersect(set, new[] { 'A', 'Z', 'a', (int)'z' });
            var all = new List<int>(set);
            for (var i = 0; i < letters.Length; i += 2)
                for (var c = letters[i]; c <= letters[i + 1]; c++) { all.Add(c ^ 0x20); all.Add(c ^ 0x20); }
            return Ranges.Normalize(all);
        }

        private int[] Fold(int[] set) => !_flags.I ? set : _flags.U ? Unicode.Fold(set) : FoldAscii(set);

        private static int[]? PosixRanges(string name) => name switch
        {
            "alnum" => new[] { 48, 57, 65, 90, 97, 122 },
            "alpha" => new[] { 65, 90, 97, 122 },
            "ascii" => new[] { 0, 127 },
            "blank" => new[] { 9, 9, 32, 32 },
            "cntrl" => new[] { 0, 31, 127, 127 },
            "digit" => new[] { 48, 57 },
            "graph" => new[] { 33, 126 },
            "lower" => new[] { 97, 122 },
            "print" => new[] { 32, 126 },
            "punct" => new[] { 33, 47, 58, 64, 91, 96, 123, 126 },
            "space" => new[] { 9, 13, 32, 32 },
            "upper" => new[] { 65, 90 },
            "word" => new[] { 48, 57, 65, 90, 95, 95, 97, 122 },
            "xdigit" => new[] { 48, 57, 65, 70, 97, 102 },
            _ => null,
        };

        private int ClassByte(Prim p) => _flags.U || p.C <= 0x7F ? p.C : throw new Refused();

        private static int[] Single(int c) => new[] { c, c };

        /// <summary><c>[…]</c> through its <c>]</c>: folded when case is ignored, then negated.</summary>
        private Node Bracketed()
        {
            if (++_depth > 2 * NestLimit) throw new Refused();
            if (!BumpAndBumpSpace()) throw new Refused();
            var negated = false;
            if (Char == '^')
            {
                negated = true;
                if (!BumpAndBumpSpace()) throw new Refused();
            }
            var items = new List<int[]>();
            var itemsH = 0;
            // Any number of leading `-`, then a leading `]`, are themselves.
            while (Char == '-')
            {
                items.Add(Single('-'));
                if (!BumpAndBumpSpace()) throw new Refused();
            }
            if (items.Count == 0 && Char == ']')
            {
                items.Add(Single(']'));
                if (!BumpAndBumpSpace()) throw new Refused();
            }
            // `a && b -- c` is `(a && b) -- c`: one precedence, left to right.
            int[]? lhs = null;
            var lhsH = 0;
            var op = 0;

            (int[] Set, int H) Operand()
            {
                var rhs = items.Count == 1 ? items[0] : Ranges.Union(items);
                var h = items.Count >= 2 ? itemsH + 1 : itemsH;
                items = new();
                itemsH = 0;
                if (lhs is null) return (rhs, h);
                // With case ignored each side is folded before the two are combined.
                int[] a = Fold(lhs), b = Fold(rhs);
                var set = op == SetAnd ? Ranges.Intersect(a, b)
                    : op == SetMinus ? Ranges.Minus(a, b)
                    : Ranges.Union(new[] { Ranges.Minus(a, b), Ranges.Minus(b, a) });
                return (set, Deep(Math.Max(lhsH, h) + 1));
            }

            while (true)
            {
                BumpSpace();
                if (Eof) throw new Refused();
                var c = Char;
                if (c == '[')
                {
                    if (PosixClass() is { } posix) items.Add(posix);
                    else
                    {
                        var nested = Bracketed();
                        items.Add(nested.Set);
                        itemsH = Math.Max(itemsH, nested.H);
                    }
                }
                else if (c == ']')
                {
                    Bump();
                    var (whole, h) = Operand();
                    var set = Fold(whole);
                    if (negated)
                    {
                        if (!_flags.U) throw new Refused();
                        set = Ranges.Complement(set);
                    }
                    if (!_flags.U && set.Length > 0 && set[^1] > 0x7F) throw new Refused();
                    _depth--;
                    return SetNode(set, Deep(h + 1));
                }
                else if ((c is '&' or '-' or '~') && Peek == c)
                {
                    _pos += 2;
                    (lhs, lhsH) = Operand();
                    op = c == '&' ? SetAnd : c == '-' ? SetMinus : SetXor;
                }
                else items.Add(ClassRange());
            }
        }

        /// <summary><c>[:alpha:]</c> at the cursor, or null with the cursor where it was.</summary>
        private int[]? PosixClass()
        {
            var start = _pos;
            int[]? Back() { _pos = start; return null; }
            if (!Bump() || Char != ':') return Back();
            if (!Bump()) return Back();
            var negated = false;
            if (Char == '^')
            {
                negated = true;
                if (!Bump()) return Back();
            }
            var nameStart = _pos;
            while (Char != ':' && Bump()) { }
            if (Eof) return Back();
            var name = new StringBuilder();
            for (var i = nameStart; i < _pos; i++) name.Append(_cps[i] < 128 ? (char)_cps[i] : '?');
            if (!BumpIf(":]")) return Back();
            var ranges = PosixRanges(name.ToString());
            if (ranges is null) return Back();
            if (_flags.U)
            {
                var folded = Fold(ranges);
                return negated ? Ranges.Complement(folded) : folded;
            }
            // The complement of a set of bytes always has a byte past 7F.
            if (negated) throw new Refused();
            return Fold(ranges);
        }

        /// <summary>One member of a class: a character, a range, or an escape that is a class.</summary>
        private int[] ClassRange()
        {
            var first = ClassItem();
            BumpSpace();
            if (Eof) throw new Refused();
            // A `-` before `]` is itself; before another `-` it begins the `--` operator.
            if (Char != '-' || PeekSpace() == ']' || PeekSpace() == '-')
            {
                return first.K switch
                {
                    P.Lit => Single(ClassByte(first)),
                    P.Perl => PerlSet(first.C, first.Negated),
                    P.Uni => UnicodeSet(first.Set!, first.Negated),
                    _ => throw new Refused(), // an assertion in a class
                };
            }
            if (!BumpAndBumpSpace()) throw new Refused();
            var last = ClassItem();
            if (first.K != P.Lit || last.K != P.Lit) throw new Refused();
            int lo = ClassByte(first), hi = ClassByte(last);
            if (lo > hi) throw new Refused();
            return Ranges.Of(lo, hi);
        }

        private Prim ClassItem()
        {
            if (Char == '\\') return Escape();
            var c = Char;
            Bump();
            return new Prim(P.Lit, c);
        }
    }

    // ── the program ──

    private static bool OnlyEmpty(Node n) => n.K switch
    {
        Kind.Lit or Kind.Set => false,
        Kind.Rep => n.Max == 0 || OnlyEmpty(n.Items[0]),
        _ => n.Items.All(OnlyEmpty),
    };

    private sealed class Builder
    {
        internal readonly List<byte> Op = new();
        internal readonly List<int> Arg = new();
        internal readonly List<int> Alt = new();
        internal readonly List<CharSet> Sets = new();
        internal readonly List<(int Min, int Max)> Runs = new();
        /// <summary>One set per node, however often a repetition writes it.</summary>
        private readonly Dictionary<Node, int> _ids = new(ReferenceEqualityComparer.Instance);

        internal int Add(byte op, int arg = 0, int alt = 0)
        {
            if (Op.Count >= MaxProgram) throw new Refused();
            Op.Add(op);
            Arg.Add(arg);
            Alt.Add(alt);
            return Op.Count - 1;
        }

        private int SetOf(Node n, int[] ranges)
        {
            if (_ids.TryGetValue(n, out var id)) return id;
            Sets.Add(new CharSet(ranges));
            return _ids[n] = Sets.Count - 1;
        }

        /// <summary>The set a node reads exactly one character of, or null when it is more than that.</summary>
        private static int[]? OneCharacter(Node n)
        {
            switch (n.K)
            {
                case Kind.Lit: return new[] { n.C, n.C };
                case Kind.Set: return n.Set;
                case Kind.Cap: return OneCharacter(n.Items[0]);
                case Kind.Cat: return n.Items.Count == 1 ? OneCharacter(n.Items[0]) : null;
                case Kind.Alt:
                    var parts = n.Items.Select(OneCharacter).ToList();
                    return parts.Any(x => x is null) ? null : Ranges.Union(parts!);
                default: return null;
            }
        }

        internal void Emit(Node n)
        {
            switch (n.K)
            {
                case Kind.Empty:
                    return;
                case Kind.Lit:
                case Kind.Set:
                    Add(OpChar, SetOf(n, OneCharacter(n)!));
                    return;
                case Kind.Assert:
                    Add(OpAssert, n.C);
                    return;
                case Kind.Cap:
                case Kind.Cat:
                    foreach (var item in n.Items) Emit(item);
                    return;
                case Kind.Alt:
                    var jumps = new List<int>();
                    for (var i = 0; i < n.Items.Count - 1; i++)
                    {
                        var split = Add(OpSplit);
                        Arg[split] = Op.Count;
                        Emit(n.Items[i]);
                        jumps.Add(Add(OpJmp));
                        Alt[split] = Op.Count;
                    }
                    Emit(n.Items[^1]);
                    foreach (var j in jumps) Arg[j] = Op.Count;
                    return;
                case Kind.Rep:
                    var inner = n.Items[0];
                    long min = n.Min, max = n.Max;
                    // spec: what can only match the empty string is repeated at most once, as the
                    // crate rewrites it — `^(?:^){4000000000}a` compiles there and is checked.
                    if (OnlyEmpty(inner))
                    {
                        min = Math.Min(min, 1);
                        max = max == -1 ? 1 : Math.Min(max, 1);
                    }
                    if (Math.Max(min, max) >= RunFrom && OneCharacter(inner) is { } one)
                    {
                        // Past `MaxProgram` characters the crate's size limit has refused the pattern.
                        Add(OpRun, SetOf(inner, one), Runs.Count);
                        Runs.Add(((int)Math.Min(min, int.MaxValue), (int)Math.Min(max, int.MaxValue)));
                        return;
                    }
                    for (long i = 0; i < min; i++) Emit(inner);
                    if (max == -1)
                    {
                        var split = Add(OpSplit);
                        Arg[split] = Op.Count;
                        Emit(inner);
                        Add(OpJmp, split);
                        Alt[split] = Op.Count;
                    }
                    else
                    {
                        var exits = new List<int>();
                        for (var i = min; i < max; i++)
                        {
                            var split = Add(OpSplit);
                            Arg[split] = Op.Count;
                            exits.Add(split);
                            Emit(inner);
                        }
                        foreach (var s in exits) Alt[s] = Op.Count;
                    }
                    return;
            }
        }
    }

    // ── the size limit ──

    /// <summary>
    /// Would <c>Regex::new</c> refuse the pattern for its size? The automaton is not built:
    /// the states regex-automata's Thompson compiler would add are counted, in its order,
    /// with the bytes it accounts for each — forward and reversed, either one over the limit.
    /// </summary>
    private static class SizeLimit
    {
        private const long Limit = 10 * (1 << 20);
        private const int State = 32, Transition = 8, Alternate = 4;

        internal static bool Exceeds(Node tree)
        {
            // perf: almost every pattern is far below the limit, answered from the tree alone.
            if (Ceiling(tree) + 8 * State <= Limit) return false;
            var hir = ToHir(tree);
            try
            {
                new Compiler(false).Build(hir);
                new Compiler(true).Build(hir);
                return false;
            }
            catch (TooBig)
            {
                return true;
            }
        }

        private sealed class TooBig : Exception;

        /// <summary>Never less than what the pattern costs the crate; capped just past the limit.</summary>
        private static long Ceiling(Node n)
        {
            switch (n.K)
            {
                case Kind.Empty or Kind.Assert: return State;
                case Kind.Lit: return 12 * State;
                case Kind.Set:
                    var ascii = n.Set.Length == 0 || n.Set[^1] <= 0x7F;
                    return 2 * State + (long)(n.Set.Length >> 1) * (ascii ? Transition : 3000);
                case Kind.Cap: return 2 * State + Ceiling(n.Items[0]);
                case Kind.Cat or Kind.Alt:
                    long sum = 2 * State;
                    foreach (var item in n.Items)
                    {
                        sum += Ceiling(item) + 2 * Alternate;
                        if (sum > Limit) break;
                    }
                    return sum;
                default:
                    var copies = Math.Max(Math.Max(n.Min, n.Max), 1);
                    var one = Ceiling(n.Items[0]) + State + 4 * Alternate;
                    // `copies` < 2^32 and `one` is a few times the limit at most: no overflow.
                    return Math.Min(copies * Math.Min(one, Limit) + 4 * State + 4 * Alternate, 2 * Limit + 1);
            }
        }

        // The pattern as the crate simplifies it (`hir`).

        private enum H { Empty, Fail, Lit, Class, Look, Rep, Cap, Cat, Alt }

        private sealed class Hir
        {
            internal H K;
            internal byte[] Bytes = Array.Empty<byte>();
            internal int[] Ranges = Array.Empty<int>();
            internal List<int[]>? Sequences;
            internal List<Hir> Subs = new();
            internal int Look;
            internal long Min, Max;
        }

        private static readonly Hir Empty = new() { K = H.Empty };
        private static readonly Hir Fail = new() { K = H.Fail };

        private static byte[] Utf8(int c) =>
            c < 0x80 ? new[] { (byte)c }
            : c < 0x800 ? new[] { (byte)(0xC0 | (c >> 6)), (byte)(0x80 | (c & 0x3F)) }
            : c < 0x10000 ? new[] { (byte)(0xE0 | (c >> 12)), (byte)(0x80 | ((c >> 6) & 0x3F)), (byte)(0x80 | (c & 0x3F)) }
            : new[]
            {
                (byte)(0xF0 | (c >> 18)), (byte)(0x80 | ((c >> 12) & 0x3F)),
                (byte)(0x80 | ((c >> 6) & 0x3F)), (byte)(0x80 | (c & 0x3F)),
            };

        private static Hir Class(int[] ranges)
        {
            if (ranges.Length == 0) return Fail;
            if (ranges.Length == 2 && ranges[0] == ranges[1]) return new Hir { K = H.Lit, Bytes = Utf8(ranges[0]) };
            return new Hir { K = H.Class, Ranges = ranges };
        }

        private static bool MatchesOnlyEmpty(Hir h) => h.K switch
        {
            H.Empty or H.Look => true,
            H.Lit or H.Class or H.Fail => false,
            _ => h.Subs.All(MatchesOnlyEmpty),
        };

        private static long? MinimumLength(Hir h)
        {
            switch (h.K)
            {
                case H.Empty or H.Look: return 0;
                case H.Fail: return null;
                case H.Lit: return h.Bytes.Length;
                case H.Class: return Utf8(h.Ranges[0]).Length;
                case H.Cap: return MinimumLength(h.Subs[0]);
                case H.Rep:
                    // Only its being zero or not matters, so the product may saturate.
                    return MinimumLength(h.Subs[0]) is { } sub ? Math.Min(sub, int.MaxValue) * Math.Min(h.Min, int.MaxValue) : null;
                default:
                    long? total = null;
                    foreach (var s in h.Subs)
                    {
                        if (MinimumLength(s) is not { } len) return null;
                        total = total is not { } t ? len
                            : h.K == H.Cat ? Math.Min(t + len, long.MaxValue / 2)
                            : Math.Min(t, len);
                    }
                    return total ?? 0;
            }
        }

        private static bool Anchored(Hir h, bool atEnd)
        {
            switch (h.K)
            {
                case H.Look: return h.Look == (atEnd ? Parser.TextEnd : Parser.TextStart);
                case H.Cap: return Anchored(h.Subs[0], atEnd);
                case H.Rep: return h.Min > 0 && Anchored(h.Subs[0], atEnd);
                case H.Alt: return h.Subs.All(s => Anchored(s, atEnd));
                case H.Cat:
                    for (var i = 0; i < h.Subs.Count; i++)
                    {
                        var sub = h.Subs[atEnd ? h.Subs.Count - 1 - i : i];
                        if (Anchored(sub, atEnd)) return true;
                        if (!MatchesOnlyEmpty(sub)) return false;
                    }
                    return false;
                default: return false;
            }
        }

        private static bool Same(Hir a, Hir b) => a.K == b.K && a.K switch
        {
            H.Empty or H.Fail => true,
            H.Lit => a.Bytes.AsSpan().SequenceEqual(b.Bytes),
            H.Class => a.Ranges.AsSpan().SequenceEqual(b.Ranges),
            H.Look => a.Look == b.Look,
            H.Rep => a.Min == b.Min && a.Max == b.Max && Same(a.Subs[0], b.Subs[0]),
            // Every group has a number of its own.
            H.Cap => false,
            _ => a.Subs.Count == b.Subs.Count && a.Subs.Zip(b.Subs).All(p => Same(p.First, p.Second)),
        };

        /// <summary><c>Hir::concat</c>: flattened one level, neighbouring literals joined, empty ones dropped.</summary>
        private static Hir Concat(IEnumerable<Hir> subs)
        {
            var result = new List<Hir>();
            List<byte>? literal = null;
            void Flush()
            {
                if (literal is null) return;
                result.Add(new Hir { K = H.Lit, Bytes = literal.ToArray() });
                literal = null;
            }
            void Take(Hir h)
            {
                if (h.K == H.Lit) (literal ??= new()).AddRange(h.Bytes);
                else if (h.K != H.Empty) { Flush(); result.Add(h); }
            }
            foreach (var sub in subs)
            {
                if (sub.K != H.Cat) { Take(sub); continue; }
                foreach (var inner in sub.Subs)
                {
                    // One level only, and an empty expression inside it stays: the crate does the same.
                    if (inner.K == H.Lit) Take(inner);
                    else { Flush(); result.Add(inner); }
                }
            }
            Flush();
            return result.Count == 0 ? Empty : result.Count == 1 ? result[0] : new Hir { K = H.Cat, Subs = result };
        }

        private static int SingleCharacter(byte[] b)
        {
            var n = b[0] < 0x80 ? 1 : b[0] < 0xE0 ? 2 : b[0] < 0xF0 ? 3 : 4;
            if (b.Length != n) return -1;
            return n switch
            {
                1 => b[0],
                2 => ((b[0] & 0x1F) << 6) | (b[1] & 0x3F),
                3 => ((b[0] & 0x0F) << 12) | ((b[1] & 0x3F) << 6) | (b[2] & 0x3F),
                _ => ((b[0] & 0x07) << 18) | ((b[1] & 0x3F) << 12) | ((b[2] & 0x3F) << 6) | (b[3] & 0x3F),
            };
        }

        /// <summary><c>Hir::alternation</c>: flattened; characters and classes merged; a shared prefix taken out.</summary>
        private static Hir Alternation(IEnumerable<Hir> subs)
        {
            var flat = new List<Hir>();
            foreach (var sub in subs)
            {
                if (sub.K == H.Alt) flat.AddRange(sub.Subs);
                else flat.Add(sub);
            }
            if (flat.Count == 0) return Fail;
            if (flat.Count == 1) return flat[0];
            if (flat.All(h => h.K == H.Lit && SingleCharacter(h.Bytes) != -1))
                return Class(Ranges.Union(flat.Select(h => Single(SingleCharacter(h.Bytes)))));
            if (flat.All(h => h.K == H.Class)) return Class(Ranges.Union(flat.Select(h => h.Ranges)));
            if (flat.All(h => h.K == H.Cat))
            {
                var common = flat[0].Subs.Count;
                for (var i = 1; i < flat.Count && common > 0; i++)
                {
                    var same = 0;
                    while (same < common && same < flat[i].Subs.Count && Same(flat[0].Subs[same], flat[i].Subs[same])) same++;
                    common = same;
                }
                if (common > 0)
                {
                    var head = flat[0].Subs.GetRange(0, common);
                    head.Add(Alternation(flat.Select(b => Concat(b.Subs.Skip(common)))));
                    return Concat(head);
                }
            }
            return new Hir { K = H.Alt, Subs = flat };

            static int[] Single(int c) => new[] { c, c };
        }

        private static Hir ToHir(Node n)
        {
            switch (n.K)
            {
                case Kind.Empty: return Empty;
                case Kind.Lit: return new Hir { K = H.Lit, Bytes = Utf8(n.C) };
                case Kind.Set: return Class(n.Set);
                case Kind.Assert: return new Hir { K = H.Look, Look = n.C };
                case Kind.Cap: return new Hir { K = H.Cap, Subs = new() { ToHir(n.Items[0]) } };
                case Kind.Cat: return Concat(n.Items.Select(ToHir).ToList());
                case Kind.Alt: return Alternation(n.Items.Select(ToHir).ToList());
                default:
                    var sub = ToHir(n.Items[0]);
                    long min = n.Min, max = n.Max;
                    if (MatchesOnlyEmpty(sub))
                    {
                        min = Math.Min(min, 1);
                        max = max == -1 ? 1 : Math.Min(max, 1);
                    }
                    if (min == 0 && max == 0) return Empty;
                    if (min == 1 && max == 1) return sub;
                    return new Hir { K = H.Rep, Min = min, Max = max, Subs = new() { sub } };
            }
        }

        /// <summary>The byte-range sequences of <c>lo</c>–<c>hi</c>, in order (<c>Utf8Sequences</c>).</summary>
        private static void Utf8Sequences(int lo, int hi, List<int[]> result)
        {
            var stack = new Stack<(int, int)>();
            stack.Push((lo, hi));
            while (stack.Count > 0)
            {
                var (s, e) = stack.Pop();
                while (true)
                {
                    if (s < 0xE000 && e > 0xD7FF)
                    {
                        stack.Push((0xE000, e));
                        e = 0xD7FF;
                        continue;
                    }
                    if (s > e) break;
                    var split = false;
                    for (var i = 1; i < 4 && !split; i++)
                    {
                        var max = i == 1 ? 0x7F : i == 2 ? 0x7FF : 0xFFFF;
                        if (s <= max && max < e)
                        {
                            stack.Push((max + 1, e));
                            e = max;
                            split = true;
                        }
                    }
                    if (split) continue;
                    if (e <= 0x7F)
                    {
                        result.Add(new[] { s, e });
                        break;
                    }
                    for (var i = 1; i < 4 && !split; i++)
                    {
                        var m = (1 << (6 * i)) - 1;
                        if ((s & ~m) == (e & ~m)) continue;
                        if ((s & m) != 0)
                        {
                            stack.Push(((s | m) + 1, e));
                            e = s | m;
                            split = true;
                        }
                        else if ((e & m) != m)
                        {
                            stack.Push((e & ~m, e));
                            e = (e & ~m) - 1;
                            split = true;
                        }
                    }
                    if (split) continue;
                    var from = Utf8(s);
                    var to = Utf8(e);
                    var seq = new int[2 * from.Length];
                    for (var i = 0; i < from.Length; i++)
                    {
                        seq[2 * i] = from[i];
                        seq[2 * i + 1] = to[i];
                    }
                    result.Add(seq);
                    break;
                }
            }
        }

        private record struct Ref(int Start, int End);

        private sealed class TrieState
        {
            internal readonly List<int> Bytes = new();
            internal readonly List<int> Next = new();
            internal readonly List<int> Chunks = new();
        }

        private sealed class Compiler
        {
            private const int ForwardSlots = 10_000, ReverseSlots = 1_000;

            private readonly bool _reverse;
            private long _count, _heap;
            /// <summary>The states that are unions: a later patch adds an alternate to one.</summary>
            private readonly HashSet<int> _unions = new();
            private readonly (int Stamp, List<int> Key, int Id)[] _forward = new (int, List<int>, int)[ForwardSlots];
            private readonly (int Stamp, int From, int Range, int Id)[] _backward = new (int, int, int, int)[ReverseSlots];
            private int _stamp;

            internal Compiler(bool reverse) => _reverse = reverse;

            internal void Build(Hir hir)
            {
                var prefix = Anchored(hir, _reverse) ? Single() : UnanchoredPrefix();
                Ref one;
                // Groups are recorded only by the forward automaton.
                if (_reverse) one = C(hir);
                else
                {
                    var start = Add();
                    var inner = C(hir);
                    var end = Add();
                    Patch(start);
                    Patch(inner.End);
                    one = new Ref(start, end);
                }
                Add();
                Patch(one.End);
                Patch(prefix.End);
            }

            private void Check()
            {
                if (_count * State + _heap > Limit) throw new TooBig();
            }

            private int Add(long heap = 0, bool union = false)
            {
                var id = (int)_count++;
                if (union) _unions.Add(id);
                _heap += heap;
                Check();
                return id;
            }

            private void Patch(int from)
            {
                if (!_unions.Contains(from)) return;
                _heap += Alternate;
                Check();
            }

            private Ref Single()
            {
                var id = Add();
                return new Ref(id, id);
            }

            /// <summary><c>(?s-u:.)*?</c> in front of a pattern that may start anywhere.</summary>
            private Ref UnanchoredPrefix()
            {
                var union = Add(union: true);
                var end = Add();
                Add(Transition);
                Patch(union);
                Patch(end);
                return new Ref(union, union);
            }

            private Ref C(Hir h)
            {
                switch (h.K)
                {
                    case H.Lit:
                        var first = Add();
                        var last = first;
                        for (var i = 1; i < h.Bytes.Length; i++) last = Add();
                        return new Ref(first, last);
                    case H.Class: return Class(h);
                    case H.Rep: return Repetition(h);
                    case H.Cap:
                        if (_reverse) return C(h.Subs[0]);
                        var start = Add();
                        var inner = C(h.Subs[0]);
                        var end = Add();
                        Patch(start);
                        Patch(inner.End);
                        return new Ref(start, end);
                    case H.Cat: return Concat(h.Subs.Count, i => C(h.Subs[i]));
                    case H.Alt: return Alternation(h.Subs);
                    default: return Single();
                }
            }

            private Ref Concat(long n, Func<int, Ref> piece)
            {
                if (n == 0) return Single();
                // safety: every piece adds a state, so the limit ends the loop long before `n` does.
                var first = piece(_reverse ? (int)(n - 1) : 0);
                var end = first.End;
                for (long k = 1; k < n; k++)
                {
                    var next = piece(_reverse ? (int)(n - 1 - k) : (int)k);
                    Patch(end);
                    end = next.End;
                }
                return new Ref(first.Start, end);
            }

            private Ref Alternation(List<Hir> subs)
            {
                if (subs.All(s => s.K == H.Lit)) return LiteralTrie(subs);
                var first = C(subs[0]);
                var second = C(subs[1]);
                var union = Add(union: true);
                var end = Add();
                Patch(union);
                Patch(first.End);
                Patch(union);
                Patch(second.End);
                for (var i = 2; i < subs.Count; i++)
                {
                    var next = C(subs[i]);
                    Patch(union);
                    Patch(next.End);
                }
                return new Ref(union, end);
            }

            /// <summary>An alternation of literals: a trie of their bytes (<c>LiteralTrie</c>).</summary>
            private Ref LiteralTrie(List<Hir> subs)
            {
                var states = new List<TrieState> { new() };
                foreach (var sub in subs)
                {
                    var at = 0;
                    var bytes = sub.Bytes;
                    for (var k = 0; k < bytes.Length; k++)
                    {
                        int b = bytes[_reverse ? bytes.Length - 1 - k : k];
                        var s = states[at];
                        var i = s.Chunks.Count == 0 ? 0 : s.Chunks[^1];
                        while (i < s.Bytes.Count && s.Bytes[i] < b) i++;
                        if (i < s.Bytes.Count && s.Bytes[i] == b) at = s.Next[i];
                        else
                        {
                            states.Add(new TrieState());
                            s.Bytes.Insert(i, b);
                            s.Next.Insert(i, states.Count - 1);
                            at = states.Count - 1;
                        }
                    }
                    var last = states[at];
                    // A match closes the transitions added so far into a chunk of their own.
                    if (!(last.Bytes.Count == 0 && last.Chunks.Count > 0)) last.Chunks.Add(last.Bytes.Count);
                }
                var end = Add();
                int Walk(int index)
                {
                    var s = states[index];
                    int alternates = 0, from = 0;
                    for (var chunk = 0; chunk <= s.Chunks.Count; chunk++)
                    {
                        if (chunk > 0) alternates++; // the end of a literal that stops here
                        var to = chunk < s.Chunks.Count ? s.Chunks[chunk] : s.Bytes.Count;
                        for (var i = from; i < to; i++)
                            if (states[s.Next[i]].Bytes.Count > 0) Walk(s.Next[i]);
                        var width = to - from;
                        if (width > 0)
                        {
                            Add(width > 1 ? width * Transition : 0);
                            alternates++;
                        }
                        from = to;
                    }
                    return Add(alternates * Alternate, union: true);
                }
                return new Ref(Walk(0), end);
            }

            private Ref Repetition(Hir h)
            {
                var sub = h.Subs[0];
                if (h.Min == 0 && h.Max == 1)
                {
                    var union = Add(union: true);
                    var inner = C(sub);
                    var empty = Add();
                    Patch(union);
                    Patch(union);
                    Patch(inner.End);
                    return new Ref(union, empty);
                }
                if (h.Max == -1) return AtLeast(sub, h.Min);
                var prefix = Concat(h.Min, _ => C(sub));
                if (h.Min == h.Max) return prefix;
                var exit = Add();
                var previous = prefix.End;
                for (var i = h.Min; i < h.Max; i++)
                {
                    var union = Add(union: true);
                    var inner = C(sub);
                    Patch(previous);
                    Patch(union);
                    Patch(union);
                    previous = inner.End;
                }
                Patch(previous);
                return new Ref(prefix.Start, exit);
            }

            private Ref AtLeast(Hir sub, long n)
            {
                if (n == 0)
                {
                    if (MinimumLength(sub) is > 0)
                    {
                        var loop = Add(union: true);
                        var body = C(sub);
                        Patch(loop);
                        Patch(body.End);
                        return new Ref(loop, loop);
                    }
                    var inner = C(sub);
                    var plus = Add(union: true);
                    Patch(inner.End);
                    Patch(plus);
                    var question = Add(union: true);
                    var empty = Add();
                    Patch(question);
                    Patch(question);
                    Patch(plus);
                    return new Ref(question, empty);
                }
                if (n == 1)
                {
                    var inner = C(sub);
                    var union = Add(union: true);
                    Patch(inner.End);
                    Patch(union);
                    return new Ref(inner.Start, union);
                }
                var prefix = Concat(n - 1, _ => C(sub));
                var last = C(sub);
                var again = Add(union: true);
                Patch(prefix.End);
                Patch(last.End);
                Patch(again);
                return new Ref(prefix.Start, again);
            }

            private Ref Class(Hir h)
            {
                var ranges = h.Ranges;
                if (ranges[^1] <= 0x7F)
                {
                    var end = Add();
                    return new Ref(Add((ranges.Length >> 1) * Transition), end);
                }
                // perf: a class under `{1000}` is compiled a thousand times from the same sequences.
                if (h.Sequences is null)
                {
                    h.Sequences = new();
                    for (var i = 0; i < ranges.Length; i += 2) Utf8Sequences(ranges[i], ranges[i + 1], h.Sequences);
                }
                return _reverse ? ClassReversed(h.Sequences) : ClassForward(h.Sequences);
            }

            private static ulong Hash(ulong h, int x) => unchecked((h ^ (ulong)x) * 0x100000001B3UL);
            private const ulong HashStart = 0xcbf29ce484222325UL;

            /// <summary>Daciuk's construction with a bounded cache of built states (<c>Utf8Compiler</c>).</summary>
            private Ref ClassForward(List<int[]> sequences)
            {
                var target = Add();
                var stamp = ++_stamp;
                // A state not built yet: its transitions, and the range of the one still open.
                var trans = new List<List<int>> { new() };
                var open = new List<(int Lo, int Hi)> { (-1, -1) };

                int Make(List<int> node)
                {
                    var hash = HashStart;
                    foreach (var x in node) hash = Hash(hash, x);
                    ref var slot = ref _forward[(int)(hash % ForwardSlots)];
                    if (slot.Stamp == stamp && slot.Key.SequenceEqual(node)) return slot.Id;
                    var id = Add(node.Count / 3 * Transition);
                    slot = (stamp, node, id);
                    return id;
                }
                void Freeze(int at, int next)
                {
                    if (open[at].Lo == -1) return;
                    trans[at].Add(open[at].Lo);
                    trans[at].Add(open[at].Hi);
                    trans[at].Add(next);
                    open[at] = (-1, -1);
                }
                void MakeFrom(int from)
                {
                    var next = target;
                    while (from + 1 < trans.Count)
                    {
                        Freeze(trans.Count - 1, next);
                        var node = trans[^1];
                        trans.RemoveAt(trans.Count - 1);
                        open.RemoveAt(open.Count - 1);
                        next = Make(node);
                    }
                    Freeze(trans.Count - 1, next);
                }

                foreach (var seq in sequences)
                {
                    var length = seq.Length >> 1;
                    var shared = 0;
                    while (shared < length && shared < trans.Count
                           && open[shared] == (seq[2 * shared], seq[2 * shared + 1])) shared++;
                    MakeFrom(shared);
                    open[^1] = (seq[2 * shared], seq[2 * shared + 1]);
                    for (var i = shared + 1; i < length; i++)
                    {
                        trans.Add(new());
                        open.Add((seq[2 * i], seq[2 * i + 1]));
                    }
                }
                MakeFrom(0);
                return new Ref(Make(trans[0]), target);
            }

            /// <summary>One path a sequence, sharing what a cache of 1 000 suffixes remembers.</summary>
            private Ref ClassReversed(List<int[]> sequences)
            {
                var stamp = ++_stamp;
                var union = Add(union: true);
                var end = Add();
                foreach (var seq in sequences)
                {
                    var from = end;
                    for (var i = 0; i < seq.Length; i += 2)
                    {
                        var hash = Hash(Hash(Hash(HashStart, from), seq[i]), seq[i + 1]);
                        ref var slot = ref _backward[(int)(hash % ReverseSlots)];
                        var range = (seq[i] << 8) | seq[i + 1];
                        if (slot.Stamp == stamp && slot.From == from && slot.Range == range)
                        {
                            from = slot.Id;
                            continue;
                        }
                        var id = Add();
                        slot = (stamp, from, range, id);
                        from = id;
                    }
                    Patch(union);
                }
                return new Ref(union, end);
            }
        }
    }
}
