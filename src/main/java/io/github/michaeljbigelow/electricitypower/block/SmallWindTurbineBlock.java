package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Makes a little power all the time, and twice as much during a thunderstorm. The power comes out at the bottom. */
public class SmallWindTurbineBlock extends PowerNodeBlock implements EntityBlock {
    /** The side that the blades are on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the block below takes the power. The blades only turn then. */
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");
    /** Whether there is a thunderstorm. */
    public static final BooleanProperty STORM = BooleanProperty.create("storm");
    private static final int STORM_FACTOR = 2;

    private static final NodeDescriptor NODE = NodeDescriptor.emitter(Faces.mask(Direction.DOWN));
    private static final VoxelShape SHAPE = Shapes.or(Block.column(8, 0, 2), Block.column(4, 2, 14));

    public SmallWindTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONNECTED, false)
                .setValue(STORM, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECTED, STORM);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return (long) settings.smallWindTurbineSupply() * (state.getValue(STORM) ? STORM_FACTOR : 1);
    }

    private static boolean takesPowerFromAbove(BlockGetter level, BlockPos below) {
        NodeDescriptor node = PowerNode.at(level, below);
        return node != null && node.accepts(Faces.face(Direction.UP));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(CONNECTED, takesPowerFromAbove(level, context.getClickedPos().below()))
                .setValue(STORM, level.isThundering());
    }

    /** Called when a block next to the turbine has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
        return directionToNeighbor == Direction.DOWN
                ? updated.setValue(CONNECTED, takesPowerFromAbove(level, neighborPos)) : updated;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmallWindTurbineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.SMALL_WIND_TURBINE.get()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((SmallWindTurbineBlockEntity) blockEntity).tick(tickLevel);
    }
}
