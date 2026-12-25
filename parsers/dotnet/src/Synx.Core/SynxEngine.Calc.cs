namespace Synx;

/// <summary>
/// <c>:calc</c> among keys that a token lookup cannot find (<c>a-1</c>, <c>10</c>): the sequential
/// replacement, driven by what stands in the expression — synx-core <c>substitute_by_place</c>.
/// </summary>
public static partial class SynxEngine
{
    /// <summary>What is known of one object's keys; an object's keys are fixed while it is resolved.</summary>
    private sealed class CalcKeys
    {
        public required int Count { get; init; }
        public required string[] Names { get; init; }
        public required Dictionary<string, int> Places { get; init; }
        /// <summary>The keys a token lookup cannot find.</summary>
        public required List<string> Special { get; init; }
        /// <summary>The lengths they have, ascending.</summary>
        public required int[] Lengths { get; init; }

        public static CalcKeys Of(Dictionary<Dictionary<string, SynxValue>, CalcKeys> cache, Dictionary<string, SynxValue> map)
        {
            if (cache.TryGetValue(map, out var known) && known.Count == map.Count) return known;
            var names = map.Keys.ToArray();
            var places = new Dictionary<string, int>(names.Length, StringComparer.Ordinal);
            for (var i = 0; i < names.Length; i++) places[names[i]] = i;
            var special = names.Where(IsCalcSpecialKey).ToList();
            return cache[map] = new CalcKeys
            {
                Count = map.Count,
                Names = names,
                Places = places,
                Special = special,
                Lengths = [.. special.Select(k => k.Length).Distinct().Order()],
            };
        }
    }

    /// <summary>
    /// Of the keys found in the expression as whole words, the first in document order is
    /// replaced, then the first after that one, and so on; the object before the root.
    /// Null when the result is too long.
    /// </summary>
    private static string? SubstituteByPlace(string expr, Dictionary<string, SynxValue> local, CalcKeys localKeys,
        string selfKey, Dictionary<string, SynxValue>? outer, CalcKeys? outerKeys)
    {
        var resolved = expr;
        for (var pass = 0; pass < 2; pass++)
        {
            var map = pass == 0 ? local : outer;
            var keys = pass == 0 ? localKeys : outerKeys;
            if (map == null || keys == null) continue;
            var from = 0;
            while (FirstKeyIn(resolved, map, keys, from, pass == 0 ? selfKey : null) is var (at, n))
            {
                // An empty name matches everywhere: the expression only grows past the cap.
                if (keys.Names[at].Length == 0) return null;
                resolved = ReplaceWord(resolved, keys.Names[at], SynxNum.FormatNumber(n));
                if (SynxNum.Utf8Len(resolved) > MaxCalcResolvedLen) return null;
                from = at + 1;
            }
        }
        return resolved;
    }

    /// <summary>The first key at <paramref name="from"/> or later that holds a number and stands in the text as a word.</summary>
    private static (int At, double N)? FirstKeyIn(string text, Dictionary<string, SynxValue> map, CalcKeys keys, int from, string? but)
    {
        (int At, double N)? best = null;
        void Consider(int start, int length)
        {
            var word = text.Substring(start, length);
            if (!keys.Places.TryGetValue(word, out var at) || at < from || best is { } b && b.At <= at || word == but) return;
            if (map.TryGetValue(word, out var value) && ValueAsNumber(value) is { } n) best = (at, n);
        }
        for (var start = 0; start < text.Length; start++)
        {
            if (start > 0 && IsWordChar(text[start - 1])) continue;
            // An ordinary key is a run of word characters, whole.
            var run = 0;
            while (start + run < text.Length && IsWordChar(text[start + run])) run++;
            if (run > 0) Consider(start, run);
            foreach (var length in keys.Lengths)
            {
                var end = start + length;
                if (end > text.Length) break;
                if (length > 0 && length != run && (end == text.Length || !IsWordChar(text[end]))) Consider(start, length);
            }
        }
        // The empty key stands everywhere.
        if (from <= (keys.Places.GetValueOrDefault("", -1)) && "" != but && map.TryGetValue("", out var empty)
            && ValueAsNumber(empty) is { } en && (best is null || keys.Places[""] < best.Value.At))
            best = (keys.Places[""], en);
        return best;
    }
}
