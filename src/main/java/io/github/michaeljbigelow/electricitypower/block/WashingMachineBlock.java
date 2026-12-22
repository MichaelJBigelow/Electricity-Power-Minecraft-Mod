package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Repairs armor by washing it. It has to be plugged in at the back. */
public class WashingMachineBlock extends FacingMachineBlock {
    public WashingMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.washingMachineLoad() : 0;
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WashingMachineBlockEntity(pos, state);
    }
}
