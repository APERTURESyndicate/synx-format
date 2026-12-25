package com.aperturesyndicate.synx;

import java.util.Map;

/**
 * The most the markers of one top-level resolve may add to a document: copies made by
 * {@code :alias}, {@code :ref}, {@code :spam} and {@code :inherit}, and text built by
 * <code>{…}</code>, {@code :replace}, {@code :join}, {@code :format} and {@code :prompt}.
 *
 * <p>spec: the prices and the order of the checks are synx-core's, so both stop on the same value.
 *
 * <p>safety: each of them can multiply what it reads; 413 bytes of templates grew to 503 MiB, and
 * a chain of 2000 {@code :inherit} to 18 MB of output.
 */
final class SynxBudget {

    static final long MAX_EXPANSION_BYTES = 64L * 1024 * 1024;

    /** What one copied value costs, text aside. */
    static final int VALUE_COST = 128;

    static final String LIMIT_ERR = "LIMIT_ERR: resolution budget exceeded";
    static final String NESTING_ERR = "NESTING_ERR: maximum object nesting depth exceeded";

    private long spent;

    void reset() { spent = 0; }

    long room() { return MAX_EXPANSION_BYTES - spent; }

    /** Takes {@code bytes} from the budget; false once it is spent. */
    boolean charge(long bytes) {
        if (bytes <= room()) {
            spent += bytes;
            return true;
        }
        spent = MAX_EXPANSION_BYTES;
        return false;
    }

    /** Marks the budget as used up. */
    void spend() { spent = MAX_EXPANSION_BYTES; }

    static long textBytes(String s) { return SynxParser.utf8Len(s, 0, s.length()); }

    /** What a copy of a value costs and how many levels of objects and lists it nests. */
    record Cost(long bytes, int nesting) {}

    /**
     * The cost of copying {@code v}, or {@code null} as soon as it passes {@code room}.
     *
     * <p>perf: the rest is not measured; every further copy of a large group used to be walked
     * whole only to learn that it does not fit.
     */
    static Cost costWithin(SynxValue v, long room) {
        long[] left = { room };
        int nesting = walk(v, left);
        return nesting < 0 ? null : new Cost(room - left[0], nesting);
    }

    /** Levels nested by {@code v}, taking its cost from {@code left}; -1 when it does not fit. */
    private static int walk(SynxValue v, long[] left) {
        long own = VALUE_COST;
        if (v instanceof SynxValue.Str s) own += textBytes(s.value());
        else if (v instanceof SynxValue.Secret s) own += textBytes(s.value());
        if (own > left[0]) return -1;
        left[0] -= own;
        int depth = 0;
        if (v instanceof SynxValue.Arr a) {
            for (SynxValue item : a.values()) {
                int d = walk(item, left);
                if (d < 0) return -1;
                depth = Math.max(depth, d);
            }
            return depth + 1;
        }
        if (v instanceof SynxValue.Obj o) {
            for (var e : o.map()) {
                long key = textBytes(e.getKey());
                if (key > left[0]) return -1;
                left[0] -= key;
                int d = walk(e.getValue(), left);
                if (d < 0) return -1;
                depth = Math.max(depth, d);
            }
            return depth + 1;
        }
        return 0;
    }

    /**
     * A copy of {@code v} for a marker to place in an object {@code depth} levels below the root,
     * or the error it leaves instead. The budget is asked before the depth.
     */
    SynxValue copy(SynxValue v, int depth) {
        Cost cost = costWithin(v, room());
        if (cost == null) {
            spend();
            return SynxValue.ofString(LIMIT_ERR);
        }
        if (depth + cost.nesting() >= SynxEngine.MAX_RESOLVE_DEPTH) return SynxValue.ofString(NESTING_ERR);
        if (!charge(cost.bytes())) return SynxValue.ofString(LIMIT_ERR);
        return SynxObject.deepCopy(v);
    }

    /**
     * A value read from a file, ready for an object {@code depth} levels below the root: refused
     * when it would nest past the depth cap, and under {@code :secret} masked leaf by leaf.
     */
    static SynxValue placed(SynxValue v, int depth, boolean secret) {
        if (depth + costWithin(v, Long.MAX_VALUE).nesting() >= SynxEngine.MAX_RESOLVE_DEPTH) {
            return SynxValue.ofString(NESTING_ERR);
        }
        return secret ? SynxEngine.maskSecretValue(v) : v;
    }

    /** What copying one key's declarations costs. */
    static long metaCost(String key, SynxMeta m) {
        long cost = 2L * VALUE_COST + textBytes(key);
        for (String s : m.markers) cost += 24 + textBytes(s);
        for (String s : m.args) cost += 24 + textBytes(s);
        if (m.typeHint != null) cost += textBytes(m.typeHint);
        SynxConstraints c = m.constraints;
        if (c != null) {
            if (c.typeName != null) cost += 24 + textBytes(c.typeName);
            if (c.pattern != null) cost += 24 + textBytes(c.pattern);
            if (c.enumValues != null) {
                for (String s : c.enumValues) cost += 24 + textBytes(s);
            }
        }
        return cost;
    }

    /** What copying one object's declarations costs. */
    static long metaMapCost(Map<String, SynxMeta> mm) {
        long cost = VALUE_COST;
        for (var e : mm.entrySet()) cost += metaCost(e.getKey(), e.getValue());
        return cost;
    }
}
