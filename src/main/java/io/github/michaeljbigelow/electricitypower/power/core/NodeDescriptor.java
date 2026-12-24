package io.github.michaeljbigelow.electricitypower.power.core;

/**
 * What a block does in the power network. Immutable, so blocks should create their descriptors once and reuse them.
 *
 * @param inputs the faces that accept power, as {@link Face#bit() bits}
 * @param outputs the faces that power leaves through, as {@link Face#bit() bits}; a face may be both
 * @param emitting whether the block pushes power out of its outputs no matter what it receives
 * @param conducting whether power received on any input leaves through all outputs
 * @param boosting whether the block restarts the range counter; only useful on a conducting block
 * @param circuitInputs the inputs through which the block belongs to the same circuit as the block that feeds it, as
 *     {@link Face#bit() bits}; see the rule about supply and load in {@code docs/power-network.md}
 * @param isOutlet whether the block supplies an appliance or uses power itself, which it does even if it is too far away to
 *     pass power on
 * @param percent how much of the power gets through a conducting block; less than {@link #ALL_POWER} only in a dimmer
 * @param isStorage whether the block stores the power that is left over in its circuit
 */
public record NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs,
        boolean isOutlet, int percent, boolean isStorage) {
    /** The percentage of a block that does not lower the power. */
    public static final int ALL_POWER = 100;

    public NodeDescriptor {
        if ((inputs & ~Face.ALL) != 0 || (outputs & ~Face.ALL) != 0) {
            throw new IllegalArgumentException("Not a set of faces: " + inputs + ", " + outputs);
        }
        if ((circuitInputs & ~inputs) != 0) {
            throw new IllegalArgumentException("Not a set of inputs: " + circuitInputs);
        }
        if (boosting && !conducting) {
            throw new IllegalArgumentException("Only a conducting node can boost");
        }
        if (percent < 1 || percent > ALL_POWER || percent < ALL_POWER && (!conducting || isOutlet)) {
            throw new IllegalArgumentException("Not a percentage of this node: " + percent);
        }
    }

    /** Every block that does not store power. */
    public NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs,
            boolean isOutlet, int percent) {
        this(inputs, outputs, emitting, conducting, boosting, circuitInputs, isOutlet, percent, false);
    }

    /** Every block but an outlet, a dimmer and a storage. */
    public NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs) {
        this(inputs, outputs, emitting, conducting, boosting, circuitInputs, false, ALL_POWER);
    }

    /** A block belongs to the circuit that feeds it if it passes the power on, or if it is where the power ends. */
    public NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting) {
        this(inputs, outputs, emitting, conducting, boosting, conducting || outputs == 0 ? inputs : 0);
    }

    /** A source of power, such as a burning generator. */
    public static NodeDescriptor emitter(int outputs) {
        return new NodeDescriptor(0, outputs, true, false, false);
    }

    /** A source of power that is switched off right now, such as a generator without fuel. */
    public static NodeDescriptor idleEmitter(int outputs) {
        return new NodeDescriptor(0, outputs, false, false, false);
    }

    /** Passes power on, such as a wire. */
    public static NodeDescriptor conductor(int inputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, false, true, false);
    }

    /** Passes power on in all directions between the given faces, but only a part of it: from 1 to 100 percent. */
    public static NodeDescriptor dimmer(int sides, int percent) {
        return new NodeDescriptor(sides, sides, false, true, false, sides, false, percent);
    }

    /** Passes power on and restarts the range counter. */
    public static NodeDescriptor booster(int inputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, false, true, true);
    }

    /** Takes power but never passes it on, such as a Charging Station. */
    public static NodeDescriptor receiver(int inputs) {
        return new NodeDescriptor(inputs, 0, false, false, false);
    }

    /** Uses power itself and also passes it on, such as a Recessed Light. */
    public static NodeDescriptor consumer(int inputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, false, true, false, inputs, true, ALL_POWER);
    }

    /**
     * A block that emits power which it takes from the circuit at {@code supplyInputs}, such as a logic gate with an
     * output. Both sides are one circuit then. The other inputs only control the block.
     */
    public static NodeDescriptor relay(int inputs, int supplyInputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, true, false, false, supplyInputs);
    }

    /**
     * Supplies the appliance in front of it, and passes power on in all directions. Only the front is not an input.
     */
    public static NodeDescriptor outlet(Face front) {
        int inputs = Face.allExcept(front);
        return new NodeDescriptor(inputs, Face.ALL, false, true, false, inputs, true, ALL_POWER);
    }

    /**
     * Stores the power that is left over in its circuit, and passes power on in all directions between the given faces. While
     * it has power, it is a source as well. The range starts again behind it in both cases, so that running out of power does
     * not change how far that of the generators gets.
     */
    public static NodeDescriptor storage(int sides, boolean hasPower) {
        return new NodeDescriptor(sides, sides, hasPower, true, true, sides, false, ALL_POWER, true);
    }

    /** Whether the block emits power of its own, and not that of the circuit in front of it as a {@link #relay} does. */
    public boolean isSource() {
        return emitting && (circuitInputs == 0 || isStorage);
    }

    /** Whether power can get in through the given face. */
    public boolean accepts(Face face) {
        return (inputs & face.bit()) != 0;
    }
}
