package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A {@link WindTurbineBlock} that is two blocks tall and makes twice as much power. The lower half does all the work: the
 * power comes out at its bottom, and its block entity turns the blades. The upper half only takes up the room.
 */
public class LargeWindTurbineBlock extends WindTurbineBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = TwoBlocksTall.HALF;

    private static final NodeDescriptor NO_POWER = NodeDescriptor.idleEmitter(0);
    /** The foot and the pole. */
    private static final VoxelShape LOWER_SHAPE = Shapes.or(Block.column(10, 0, 3), Block.column(4, 3, 16));
    /** The end of the pole, and the housing. */
    private static final VoxelShape UPPER_SHAPE = Shapes.or(Block.column(4, 0, 8), Block.column(6, 8, 14));

    public LargeWindTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HALF);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? super.describeNode(state) : NO_POWER;
    }

    @Override
    protected int normalSupply(PowerSettings settings) {
        return settings.largeWindTurbineSupply();
    }

    @Override
    public BlockEntityType<WindTurbineBlockEntity> blockEntityType() {
        return ModBlockEntityTypes.LARGE_WIND_TURBINE.get();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? super.newBlockEntity(pos, state) : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? UPPER_SHAPE : LOWER_SHAPE;
    }

    /** There has to be room for both halves. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return TwoBlocksTall.hasRoom(context) ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
        level.setBlockAndUpdate(pos.above(),
                defaultBlockState().setValue(FACING, state.getValue(FACING)).setValue(HALF, DoubleBlockHalf.UPPER));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return TwoBlocksTall.hasLostOtherHalf(state, directionToNeighbor, neighborState) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        TwoBlocksTall.preventCreativeDrop(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
