package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** What the blocks with a lower and an upper half have in common. */
final class TwoBlocksTall {
    static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private TwoBlocksTall() {
    }

    /** Whether there is room for the upper half above the place where a player puts the lower one. */
    static boolean hasRoom(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        return pos.getY() < level.getMaxY() && level.getBlockState(pos.above()).canBeReplaced(context);
    }

    static boolean isOtherHalf(BlockState state, BlockState neighbor) {
        return neighbor.is(state.getBlock()) && neighbor.getValue(HALF) != state.getValue(HALF);
    }

    /** Whether a change next to one half means that it has to go, because it does not stay without the other. */
    static boolean hasLostOtherHalf(BlockState state, Direction directionToNeighbor, BlockState neighborState) {
        return directionToNeighbor == state.getValue(HALF).getDirectionToOther() && !isOtherHalf(state, neighborState);
    }

    /**
     * Only the lower half drops the item. In creative mode, it must not do that if a player breaks the upper half, so this
     * takes the lower one away first.
     */
    static void preventCreativeDrop(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos lowerPos = pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(HALF) == DoubleBlockHalf.UPPER
                && isOtherHalf(state, lower)) {
            level.setBlock(lowerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, lowerPos, Block.getId(lower));
        }
    }
}
