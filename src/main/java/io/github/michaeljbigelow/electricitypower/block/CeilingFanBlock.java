package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Turns its blades, and faster with more power. It does not shine, but the network treats it like a light that can be dimmed:
 * {@link #LIT} means that it runs, and {@link #POWER} how fast.
 */
public class CeilingFanBlock extends CeilingBlock {
    /** The base, which is as big as a slab, and the motor. Nobody bumps into the blades. */
    private static final VoxelShape SHAPE = Shapes.or(Block.column(16, 8, 16), Block.column(6, 3, 8));

    public CeilingFanBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.ceilingFanLoad();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CeilingFanBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.CEILING_FAN.get() || !level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((CeilingFanBlockEntity) blockEntity).turn();
    }
}
