package io.github.michaeljbigelow.electricitypower.power.core;

import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

/**
 * What a player has changed about the faces of one block with the Config Tool. Immutable.
 *
 * @param bits three bits for each face, in the order of {@link Face}: 0 if the face was not changed, or else the ordinal of its
 *     {@link FaceSetting} plus 1
 */
public record FaceWiring(int bits) {
    /** Nothing was changed. */
    public static final FaceWiring DEFAULT = new FaceWiring(0);

    private static final int BITS_PER_FACE = 3;
    private static final int FACE_BITS = (1 << BITS_PER_FACE) - 1;

    public FaceWiring {
        if (bits < 0 || bits >>> BITS_PER_FACE * Face.COUNT != 0) {
            throw new IllegalArgumentException("Not the settings of six faces: " + bits);
        }
    }

    public boolean isDefault() {
        return bits == 0;
    }

    /** What the player has chosen for a face, or null if the face does what it does by default. */
    public @Nullable FaceSetting get(Face face) {
        return FaceSetting.byIndex((bits >>> shift(face) & FACE_BITS) - 1);
    }

    /** The same, but with another setting for one face. Null means the default. */
    public FaceWiring with(Face face, @Nullable FaceSetting setting) {
        int value = setting == null ? 0 : setting.ordinal() + 1;
        return new FaceWiring(bits & ~(FACE_BITS << shift(face)) | value << shift(face));
    }

    /** The settings after the block was turned or mirrored. */
    public FaceWiring moved(UnaryOperator<Face> move) {
        FaceWiring moved = DEFAULT;
        for (int i = 0; i < Face.COUNT; i++) {
            Face face = Face.byIndex(i);
            moved = moved.with(move.apply(face), get(face));
        }
        return moved;
    }

    /** Only the settings that a rule allows. The others are as if the player had not changed them. */
    public FaceWiring onlyWhere(Function<Face, Set<FaceSetting>> allowed) {
        FaceWiring result = this;
        for (int i = 0; i < Face.COUNT; i++) {
            Face face = Face.byIndex(i);
            FaceSetting setting = get(face);
            if (setting != null && !allowed.apply(face).contains(setting)) {
                result = result.with(face, null);
            }
        }
        return result;
    }

    /**
     * What a block does with these settings.
     *
     * <p>Only the faces change, and not what the block is: a switch that is off still lets nothing through. The one exception is
     * a block that takes power and passes nothing on, such as a light. When it gets an output, it passes on what arrives, and it
     * still uses power itself, like an outlet does for its appliance.
     *
     * @param base what the block does by default
     */
    public NodeDescriptor applyTo(NodeDescriptor base) {
        if (isDefault()) {
            return base;
        }
        int inputs = base.inputs();
        int outputs = base.outputs();
        for (int i = 0; i < Face.COUNT; i++) {
            Face face = Face.byIndex(i);
            FaceSetting setting = get(face);
            if (setting != null) {
                inputs = setting.isInput() ? inputs | face.bit() : inputs & ~face.bit();
                outputs = setting.isOutput() ? outputs | face.bit() : outputs & ~face.bit();
            }
        }
        boolean isReceiver = base.outputs() == 0 && !base.emitting() && !base.conducting();
        if (isReceiver) {
            return outputs == 0 ? NodeDescriptor.receiver(inputs) : NodeDescriptor.consumer(inputs, outputs);
        }
        // Either all inputs belong to the circuit, also new ones, or only certain ones do, such as the supply of a logic gate.
        int circuitInputs = base.circuitInputs() == base.inputs() ? inputs : base.circuitInputs() & inputs;
        return new NodeDescriptor(inputs, outputs, base.emitting(), base.conducting(), base.boosting(), circuitInputs,
                base.isOutlet(), base.percent(), base.isStorage());
    }

    private static int shift(Face face) {
        return face.ordinal() * BITS_PER_FACE;
    }
}
