package io.github.michaeljbigelow.electricitypower.power.core;

import org.jspecify.annotations.Nullable;

/**
 * What a block does in the power network. Immutable, so blocks should create their descriptors once and reuse them.
 *
 * @param inputs the faces that accept power, as {@link Face#bit() bits}
 * @param outputs the faces that power leaves through, as {@link Face#bit() bits}; a face may be both
 * @param emitting whether the block pushes power out of its outputs no matter what it receives
 * @param conducting whether power received on any input leaves through all outputs, except in
 *     an outlet, see {@link #outputsFor}
 * @param boosting whether the block restarts the range counter; only useful on a conducting block
 * @param circuitInputs the inputs through which the block belongs to the same circuit as the block that feeds it, as
 *     {@link Face#bit() bits}; see the rule about supply and load in {@code docs/power-network.md}
 * @param outletFront the front of an outlet, or null for every other block
 * @param percent how much of the power gets through a conducting block; less than {@link #ALL_POWER} only in a dimmer
 */
public record NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs,
        @Nullable Face outletFront, int percent) {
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
        if (percent < 1 || percent > ALL_POWER || percent < ALL_POWER && (!conducting || outletFront != null)) {
            throw new IllegalArgumentException("Not a percentage of this node: " + percent);
        }
    }

    /** Every block but an outlet and a dimmer. */
    public NodeDescriptor(int inputs, int outputs, boolean emitting, boolean conducting, boolean boosting, int circuitInputs) {
        this(inputs, outputs, emitting, conducting, boosting, circuitInputs, null, ALL_POWER);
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
        return new NodeDescriptor(sides, sides, false, true, false, sides, null, percent);
    }

    /** Passes power on and restarts the range counter. */
    public static NodeDescriptor booster(int inputs, int outputs) {
        return new NodeDescriptor(inputs, outputs, false, true, true);
    }

    /** Takes power but never passes it on, such as a Charging Station. */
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

    /**
     * Supplies the appliance in front of it, and passes power on to the side opposite to the one where it arrives. See
     * {@link #outputsFor}.
     */
    public static NodeDescriptor outlet(Face front) {
        int inputs = Face.allExcept(front);
        return new NodeDescriptor(inputs, Face.ALL, false, true, false, inputs, front, ALL_POWER);
    }

    public boolean isOutlet() {
        return outletFront != null;
    }

    /**
     * The outputs that power leaves through if it arrives at the given input of a conducting block.
     *
     * <p>In an outlet, that is always the front. Power from one of the four sides also leaves on the opposite side and at
     * the back.
     */
    public int outputsFor(Face input) {
        if (outletFront == null) {
            return outputs;
        }
        Face back = outletFront.opposite();
        return input == back ? outletFront.bit() : Face.mask(input.opposite(), outletFront, back);
    }

    /** The same for a set of inputs. */
    public int outputsFor(int poweredInputs) {
        int result = 0;
        for (int i = 0; i < Face.COUNT; i++) {
            Face input = Face.byIndex(i);
            if ((poweredInputs & input.bit()) != 0) {
                result |= outputsFor(input);
            }
        }
        return result;
    }

    /** Whether power can get in through the given face. */
    public boolean accepts(Face face) {
        return (inputs & face.bit()) != 0;
    }
}
