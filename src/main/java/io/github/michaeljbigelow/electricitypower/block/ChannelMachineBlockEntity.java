package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A TV or a radio. Every channel starts at the beginning when somebody goes to it. */
public abstract class ChannelMachineBlockEntity extends PlayingBlockEntity {
    protected ChannelMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean startsAgain(BlockState old, BlockState state) {
        return super.startsAgain(old, state)
                || !state.getValue(ChannelMachineBlock.CHANNEL).equals(old.getValue(ChannelMachineBlock.CHANNEL));
    }
}
