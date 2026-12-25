namespace Synx;

// The resolution budget: the prices and the order of synx-core, so both stop on the same value.
public static partial class SynxEngine
{
    /// <summary>
    /// Most bytes the markers of one top-level resolve may add to a document: copies made by
    /// <c>:alias</c>, <c>:ref</c>, <c>:spam</c> and <c>:inherit</c>, and text built by
    /// <c>{…}</c>, <c>:replace</c>, <c>:join</c>, <c>:format</c> and <c>:prompt</c>.
    /// safety: each of them can multiply what it reads; 413 bytes of templates grew to
    /// 503 MiB, and a chain of 2000 <c>:inherit</c> to 18 MB of output.
    /// </summary>
    private const long MaxResolveExpansionBytes = 64 * 1024 * 1024;

    /// <summary>What one copied value costs, text aside.</summary>
    private const long ValueCost = 128;

    private const string LimitErr = "LIMIT_ERR: resolution budget exceeded";
    private const string NestingErr = "NESTING_ERR: maximum object nesting depth exceeded";

    [ThreadStatic]
    private static long t_expansion;

    /// <summary>Takes <paramref name="bytes"/> from the budget; false once it is spent.</summary>
    private static bool Charge(long bytes)
    {
        if (bytes <= MaxResolveExpansionBytes - t_expansion)
        {
            t_expansion += bytes;
            return true;
        }
        t_expansion = MaxResolveExpansionBytes;
        return false;
    }

    private static void Spend() => t_expansion = MaxResolveExpansionBytes;

    private static long Room => MaxResolveExpansionBytes - t_expansion;

    /// <summary>
    /// What copying <paramref name="v"/> costs and how many levels of objects and lists it
    /// nests; false as soon as the cost passes <paramref name="room"/>.
    /// perf: the rest is not measured, or every further copy of a large group walked all of it.
    /// </summary>
    private static bool TryValueCost(SynxValue v, long room, out long cost, out int nesting)
    {
        var left = room;
        var fits = Walk(v, ref left, out nesting);
        cost = room - left;
        return fits;

        static bool Walk(SynxValue v, ref long left, out int depth)
        {
            depth = 0;
            var own = ValueCost + v switch
            {
                SynxValue.Str s => SynxNum.Utf8Len(s.Value),
                SynxValue.Secret s => SynxNum.Utf8Len(s.Value),
                _ => 0,
            };
            if (own > left) return false;
            left -= own;
            switch (v)
            {
                case SynxValue.Arr a:
                    foreach (var item in a.Items)
                    {
                        if (!Walk(item, ref left, out var d)) return false;
                        depth = Math.Max(depth, d);
                    }
                    depth++;
                    break;
                case SynxValue.Obj o:
                    foreach (var (k, x) in o.Map)
                    {
                        long key = SynxNum.Utf8Len(k);
                        if (key > left) return false;
                        left -= key;
                        if (!Walk(x, ref left, out var d)) return false;
                        depth = Math.Max(depth, d);
                    }
                    depth++;
                    break;
            }
            return true;
        }
    }

    /// <summary>
    /// A copy of <paramref name="v"/> for a marker to place in an object <paramref name="depth"/>
    /// levels below the root, or the error it leaves instead. The budget is asked before the
    /// depth, as in the reference.
    /// </summary>
    private static SynxValue BudgetedCopy(SynxValue v, int depth)
    {
        if (!TryValueCost(v, Room, out var cost, out var nesting))
        {
            Spend();
            return new SynxValue.Str(LimitErr);
        }
        if (depth + nesting >= MaxResolveDepth) return new SynxValue.Str(NestingErr);
        return Charge(cost) ? CloneValue(v) : new SynxValue.Str(LimitErr);
    }

    /// <summary>
    /// A value read from a file, ready for an object <paramref name="depth"/> levels below the
    /// root: refused when it would nest past <see cref="MaxResolveDepth"/>, and under
    /// <c>:secret</c> a copy masked leaf by leaf (the tree is also what <c>{key:alias}</c> reads).
    /// </summary>
    private static SynxValue PlacedDocument(SynxValue v, int depth, bool secret)
    {
        TryValueCost(v, long.MaxValue, out _, out var nesting);
        if (depth + nesting >= MaxResolveDepth) return new SynxValue.Str(NestingErr);
        return secret ? MaskSecretValue(CloneValue(v)) : v;
    }

    /// <summary>What copying one key's declarations costs.</summary>
    private static long MetaCost(string key, SynxMeta m)
    {
        var cost = 2 * ValueCost + SynxNum.Utf8Len(key);
        if (m.TypeHint is { } hint) cost += SynxNum.Utf8Len(hint);
        foreach (var s in m.Markers) cost += 24 + SynxNum.Utf8Len(s);
        foreach (var s in m.Args) cost += 24 + SynxNum.Utf8Len(s);
        if (m.Constraints is { } c)
        {
            if (c.TypeName is { } t) cost += 24 + SynxNum.Utf8Len(t);
            if (c.Pattern is { } p) cost += 24 + SynxNum.Utf8Len(p);
            foreach (var s in c.EnumValues ?? []) cost += 24 + SynxNum.Utf8Len(s);
        }
        return cost;
    }

    /// <summary>What copying one object's declarations costs.</summary>
    private static long MetaMapCost(Dictionary<string, SynxMeta> mm)
    {
        var cost = ValueCost;
        foreach (var (key, m) in mm) cost += MetaCost(key, m);
        return cost;
    }
}
