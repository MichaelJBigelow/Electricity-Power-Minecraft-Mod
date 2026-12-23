package io.github.michaeljbigelow.electricitypower.power;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by every block that uses power from an outlet, such as a lamp. The front of the outlet has to face it.
 * Appliances are not part of the network themselves. The outlet notices when one is placed, removed or changes its state.
 */
public interface Appliance {
    /**
     * The watts that the block uses. The answer must depend on nothing but the arguments. An appliance that wants to run
     * has to count even while it gets no power, or an overloaded circuit would turn on and off all the time.
     */
    int load(BlockState state, PowerSettings settings);

    /** Whether the block takes power from an outlet on this side of it, if the front of the outlet faces it. */
    default boolean plugsInto(BlockState state, Direction side) {
        return true;
    }
}
