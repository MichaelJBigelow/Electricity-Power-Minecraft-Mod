package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base class for the blocks of the power network. It tells the network when such a block is gone.
 *
 * <p>Only commands and structure blocks in {@code strict} mode are not noticed. They skip all reactions to a change on
 * purpose, so the network keeps its old state until something else changes, just like redstone.
 */
public abstract class PowerNodeBlock extends Block implements PowerNode {
    protected PowerNodeBlock(Properties properties) {
        super(properties);
    }

    /** Whether a click on a generator with this item places it, without sneaking. */
    protected static boolean isPlacedAtGenerators(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item
                && (item.getBlock() instanceof WiringBlock || item.getBlock() instanceof ChargingStationBlock);
    }

    /** Called when this block was replaced by a different one, in the ways that also notify the blocks around it. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        PowerNetwork.get(level).markDirty();
        FaceWirings.blockReplaced(level, pos, state, level.getBlockState(pos));
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    /**
     * Called when the block next to this one changed. Structure blocks, for example, replace blocks without the call
     * above, so notice here that the block that delivered power is gone.
     */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (level instanceof ServerLevel serverLevel && !(neighborState.getBlock() instanceof PowerNode)) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (network.isInputPowered(pos, directionToNeighbor)) {
                network.markDirty();
            }
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
    }
}
