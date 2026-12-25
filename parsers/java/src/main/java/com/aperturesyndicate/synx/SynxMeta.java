package com.aperturesyndicate.synx;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Metadata attached to one key (markers, args, optional type hint, optional constraints). */
public final class SynxMeta {
    public List<String> markers = new ArrayList<>();
    /** Positional arguments: the weights of {@code :random}, the parent of {@code :inherit name}. */
    public List<String> args = new ArrayList<>();
    public String typeHint;          // nullable; "" for an empty {@code key()}
    public SynxConstraints constraints; // nullable

    public SynxMeta() {}

    public boolean hasMarker(String name) {
        for (var m : markers) if (m.equals(name)) return true;
        return false;
    }

    /** Index of marker {@code name} in the chain, or {@code -1}. */
    public int markerIndex(String name) {
        for (int i = 0; i < markers.size(); i++) {
            if (markers.get(i).equals(name)) return i;
        }
        return -1;
    }

    /** Does the key ask for its value to be hidden? */
    boolean isSecret() {
        for (var m : markers) if (namesSecret(m)) return true;
        return false;
    }

    /** {@code :secret} and nothing else, a misplaced {@code […]} aside: the chain gives the key no value. */
    boolean isOnlySecret() {
        if (markers.isEmpty()) return false;
        String first = markers.get(0);
        // The segments after `secret[enum` are pieces of the brackets.
        return namesSecret(first) && (markers.size() == 1 || !first.equals("secret"));
    }

    /**
     * Is a marker of a chain {@code :secret}?
     *
     * <p>safety: a chain runs to the first space, so in {@code key:secret[required] v} the marker
     * is {@code secret[required]}; nothing knew it, and the value was printed.
     */
    static boolean namesSecret(String marker) {
        if (!marker.startsWith("secret")) return false;
        return marker.length() == 6 || marker.charAt(6) == '[' || marker.charAt(6) == '(';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SynxMeta m)) return false;
        return Objects.equals(markers, m.markers)
            && Objects.equals(args, m.args)
            && Objects.equals(typeHint, m.typeHint)
            && Objects.equals(constraints, m.constraints);
    }

    @Override
    public int hashCode() {
        return Objects.hash(markers, args, typeHint, constraints);
    }
}
