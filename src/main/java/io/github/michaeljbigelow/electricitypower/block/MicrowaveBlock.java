package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Cooks food. The outlet can be on any side except the one with the door. */
public class MicrowaveBlock extends FacingMachineBlock {
    public MicrowaveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.microwaveLoad() : 0;
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MicrowaveBlockEntity(pos, state);
    }
}
