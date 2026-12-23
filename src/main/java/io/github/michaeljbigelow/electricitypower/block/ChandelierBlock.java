package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Four electric candles that hang from the ceiling. The more power they get, the brighter they shine. */
public class ChandelierBlock extends CeilingBlock {
    /** As bright as a {@link LampBlock}, because it is for a whole room too. */
    public static final int LIGHT = 15;

    /** The plate at the ceiling, the rod, the hub, the arms and the candles. The model has the same measures. */
    private static final VoxelShape SHAPE = Shapes.or(Block.column(8, 15, 16), Block.column(2, 7, 15), Block.column(4, 2, 7),
            Block.box(1, 5, 7, 15, 6, 9), Block.box(7, 5, 1, 9, 6, 15),
            Block.box(1, 6, 6, 5, 13, 10), Block.box(11, 6, 6, 15, 13, 10),
            Block.box(6, 6, 1, 10, 13, 5), Block.box(6, 6, 11, 10, 13, 15));

    public ChandelierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.chandelierLoad();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
