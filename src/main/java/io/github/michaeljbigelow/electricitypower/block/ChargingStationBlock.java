package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Charges a tool with a battery. It is as big as a slab and takes its power from an outlet below it. */
public class ChargingStationBlock extends MachineBlock {
    private static final VoxelShape SHAPE = Block.column(16, 0, 8);

    public ChargingStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.chargingStationLoad() : 0;
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side == Direction.DOWN;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The same as a slab: light gets past the upper half. */
    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargingStationBlockEntity(pos, state);
    }
}
