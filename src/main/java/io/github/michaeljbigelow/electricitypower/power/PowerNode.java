package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;

/**
 * Implemented by every block that takes part in the power network. See {@code docs/power-network.md}.
 *
 * <p>Placing the block or changing its state updates the network automatically. Removing it does too if the block
 * extends {@link io.github.michaeljbigelow.electricitypower.block.ConductorBlock} or has a {@link PowerNodeBlockEntity}.
 */
public interface PowerNode extends IBlockExtension {
    /**
     * Returns what the block does in the network. The answer must depend on nothing but the state. This is called often,
     * so return a descriptor that was created before instead of a new one.
     */
    NodeDescriptor describeNode(BlockState state);

    @Override
    default void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        boolean sameNode = oldState.is(newState.getBlock()) && describeNode(oldState).equals(describeNode(newState));
        if (!sameNode && level instanceof ServerLevel serverLevel) {
            PowerNetwork.get(serverLevel).markDirty();
        }
    }
}
