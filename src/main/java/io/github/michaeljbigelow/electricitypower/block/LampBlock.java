package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Appliance;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shines while it is next to an outlet that has power. It is not part of the power network itself. */
public class LampBlock extends Block implements Appliance {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** The foot, the neck, the shade and its lid. */
    private static final VoxelShape SHAPE = Shapes.or(Block.column(10, 0, 2), Block.column(6, 2, 3), Block.column(2, 3, 5),
            Block.column(8, 5, 14), Block.column(10, 14, 15), Block.column(2, 15, 16));

    public LampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.lampLoad();
    }

    /** The rule for when a lamp shines. It does not matter which side of the outlet the lamp is on. */
    private static boolean isNextToPoweredOutlet(BlockGetter level, BlockPos lamp) {
        for (Direction direction : Direction.values()) {
            BlockState neighbor = level.getBlockState(lamp.relative(direction));
            if (neighbor.getBlock() instanceof OutletBlock && neighbor.getValue(OutletBlock.POWERED)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LIT, isNextToPoweredOutlet(context.getLevel(), context.getClickedPos()));
    }

    /** Called when a block next to the lamp has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return state.setValue(LIT, isNextToPoweredOutlet(level, pos));
    }
}
