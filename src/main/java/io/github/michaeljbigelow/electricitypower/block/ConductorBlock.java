package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A block without a block entity that passes power on. */
public abstract class ConductorBlock extends Block implements PowerNode {
    protected ConductorBlock(Properties properties) {
        super(properties);
    }

    /**
     * Called when the block was replaced by a different one. Commands with {@code strict} skip this on purpose, so the
     * network keeps its old state until something else changes, just like redstone.
     */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        PowerNetwork.get(level).markDirty();
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
