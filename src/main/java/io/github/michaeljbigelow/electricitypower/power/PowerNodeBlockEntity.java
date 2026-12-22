package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tells the power network where a block is that makes power or reacts to it.
 *
 * <p>The network finds wires by following them, but it has to know where to start. Blocks that emit power and blocks
 * that implement {@link PowerListener} therefore need this block entity. It can be used as it is, or extended by blocks
 * that store data of their own.
 */
public class PowerNodeBlockEntity extends BlockEntity {
    public PowerNodeBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntityTypes.POWER_NODE.get(), pos, state);
    }

    protected PowerNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Called when the block was placed and when its chunk was loaded. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.get(serverLevel).track(this);
        }
    }

    /** Called when the block was removed and when its chunk was unloaded. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.untrack(serverLevel, this);
        }
    }
}
