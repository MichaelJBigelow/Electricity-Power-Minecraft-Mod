package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;

/**
 * Implemented by every block that takes part in the power network. See {@code docs/power-network.md}.
 *
 * <p>Placing the block or changing its state updates the network automatically. Extend {@link
 * io.github.michaeljbigelow.electricitypower.block.PowerNodeBlock} so that removing it does too.
 */
public interface PowerNode extends IBlockExtension {
    /**
     * Returns what the block does in the network. The answer must depend on nothing but the state. This is called often,
     * so return a descriptor that was created before instead of a new one.
     */
    NodeDescriptor describeNode(BlockState state);

    /**
     * Returns the watts that the block adds to its circuit while it emits power. A block that only passes on what it
     * gets, such as a logic gate, returns 0. Like the descriptor, the answer must depend on nothing but the arguments.
     */
    default long supply(BlockState state, PowerSettings settings) {
        return Circuit.UNLIMITED;
    }

    /**
     * Returns the watts that the block uses itself. Only counts for a receiver, which takes its power from the wire next
     * to it and not from an outlet. It has to count even while it gets no power, like the load of an {@link Appliance}.
     */
    default int load(BlockState state, PowerSettings settings) {
        return 0;
    }

    /**
     * Returns the most watts that the block can store right now, or 0 if it is full. Only counts for a {@linkplain
     * NodeDescriptor#storage storage}, whose {@link #supply} is the most that it can give.
     */
    default long intake(BlockState state, PowerSettings settings) {
        return 0;
    }

    @Override
    default void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            boolean sameNode = oldState.is(newState.getBlock()) && describeNode(oldState).equals(describeNode(newState))
                    && supply(oldState, network.settings()) == supply(newState, network.settings())
                    && load(oldState, network.settings()) == load(newState, network.settings())
                    && intake(oldState, network.settings()) == intake(newState, network.settings());
            if (!sameNode) {
                network.markDirty();
            }
        }
    }
}
