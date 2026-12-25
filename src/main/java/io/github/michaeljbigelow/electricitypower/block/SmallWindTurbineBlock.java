package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A {@link WindTurbineBlock} that fits into one block and makes a little power. */
public class SmallWindTurbineBlock extends WindTurbineBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.column(8, 0, 2), Block.column(4, 2, 14));

    public SmallWindTurbineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected int normalSupply(PowerSettings settings) {
        return settings.smallWindTurbineSupply();
    }

    @Override
    public BlockEntityType<WindTurbineBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.SMALL_WIND_TURBINE.get();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
