package io.github.michaeljbigelow.electricitypower.power.core;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** What a player can choose for one face of a block with the Config Tool. */
public enum FaceSetting {
    DISABLED(false, false),
    INPUT(true, false),
    OUTPUT(false, true),
    BOTH(true, true);

    private static final FaceSetting[] VALUES = values();

    /** For a face that the player cannot change. */
    public static final Set<FaceSetting> LOCKED = Set.of();
    public static final Set<FaceSetting> ANY = Collections.unmodifiableSet(EnumSet.allOf(FaceSetting.class));
    /** For a face that can only take power. */
    public static final Set<FaceSetting> INPUT_ONLY = Collections.unmodifiableSet(EnumSet.of(DISABLED, INPUT));
    /** For a face that can only give power. */
    public static final Set<FaceSetting> OUTPUT_ONLY = Collections.unmodifiableSet(EnumSet.of(DISABLED, OUTPUT));

    private final boolean input;
    private final boolean output;

    FaceSetting(boolean input, boolean output) {
        this.input = input;
        this.output = output;
    }

    /** Whether power gets in. */
    public boolean isInput() {
        return input;
    }

    /** Whether power gets out. */
    public boolean isOutput() {
        return output;
    }

    /** What a face of a node does. */
    public static FaceSetting of(NodeDescriptor node, Face face) {
        boolean input = node.accepts(face);
        boolean output = (node.outputs() & face.bit()) != 0;
        return input ? output ? BOTH : INPUT : output ? OUTPUT : DISABLED;
    }

    /** Returns the setting with the given ordinal, or null if there is none. */
    public static @Nullable FaceSetting byIndex(int index) {
        return index < 0 || index >= VALUES.length ? null : VALUES[index];
    }

    /**
     * The next setting that is allowed after this one, starting again at the first after the last.
     *
     * @param step 1 to go forwards and -1 to go backwards
     */
    public FaceSetting next(Set<FaceSetting> allowed, int step) {
        FaceSetting next = this;
        do {
            next = VALUES[Math.floorMod(next.ordinal() + step, VALUES.length)];
        } while (next != this && !allowed.contains(next));
        return next;
    }
}
