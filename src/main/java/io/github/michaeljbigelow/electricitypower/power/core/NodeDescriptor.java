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
 */
public record NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs) {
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

    /** Passes power on and restarts the range counter. */
    public static NodeDescriptor booster(int inputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, false, true, true);
    }

    /** Takes power but never passes it on, such as an outlet. */
    public static NodeDescriptor receiver(int inputs) {
        return new NodeDescriptor(inputs, 0, false, false, false);
    }

    /**
     * A block that emits power which it takes from the circuit at {@code supplyInputs}, such as a logic gate with an
     * output. Both sides are one circuit then. The other inputs only control the block.
     */
    public static NodeDescriptor relay(int inputs, int supplyInputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, true, false, false, supplyInputs);
    }

    /** Whether power can get in through the given face. */
    public boolean accepts(Face face) {
        return (inputs & face.bit()) != 0;
    }
}
