package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Passes power on in both directions like a wire, and shows how many watts flow through it.
 *
 * <p>It connects to the first two blocks that have a connection on any side of it except the front. As long as there are
 * fewer, power can get in and out on all five sides, so that wires and the Wire Tool find them. After that, only the two
 * connected sides are open.
 */
public class PowerMeterBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** The side with the display. Nothing connects there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<MeterConnections> CONNECTIONS =
            EnumProperty.create("connections", MeterConnections.class);

    private static final Map<Direction, Map<MeterConnections, NodeDescriptor>> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            Map<MeterConnections, NodeDescriptor> nodes = new EnumMap<>(MeterConnections.class);
            for (MeterConnections connections : MeterConnections.values()) {
                int sides = connections.isFull()
                        ? Faces.mask(connections.directions(front).toArray(Direction[]::new)) : Faces.allExcept(front);
                nodes.put(connections, NodeDescriptor.conductor(sides, sides));
            }
            NODES.put(front, nodes);
        }
    }

    private final Function<BlockState, VoxelShape> shapes;

    public PowerMeterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(CONNECTIONS, MeterConnections.NONE));
        shapes = makeShapes();
    }

    /** The box, the glass in front of it and a pipe to every connected side. The model has the same measures. */
    private Function<BlockState, VoxelShape> makeShapes() {
        Map<Direction, VoxelShape> bodies = Shapes.rotateHorizontal(
                Shapes.or(Block.box(2, 2, 5, 14, 14, 16), Block.box(2.5, 2.5, 0.75, 13.5, 13.5, 5)));
        Map<Direction, VoxelShape> pipes = Shapes.rotateAll(Block.box(6, 6, 0, 10, 10, 2));
        return getShapeForEachState(state -> {
            Direction front = state.getValue(FACING);
            VoxelShape shape = bodies.get(front);
            for (Direction side : state.getValue(CONNECTIONS).directions(front)) {
                shape = Shapes.or(shape, pipes.get(side));
            }
            return shape;
        });
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECTIONS);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING)).get(state.getValue(CONNECTIONS));
    }

    /** Whether the block next to the given side has an input or an output there. */
    private static boolean canConnect(LevelReader level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        if (!(neighbor.getBlock() instanceof PowerNode block)) {
            return false;
        }
        NodeDescriptor node = block.describeNode(neighbor);
        return ((node.inputs() | node.outputs()) & Faces.mask(side.getOpposite())) != 0;
    }

    /**
     * Drops the connections to blocks that are gone, and connects to others while there is room. Never touches a block that is
     * not loaded.
     *
     * @param preferred the side that is connected first, if possible
     */
    private static BlockState connect(BlockState state, LevelReader level, BlockPos pos, @Nullable Direction preferred) {
        Direction front = state.getValue(FACING);
        Set<Direction> connected = state.getValue(CONNECTIONS).directions(front);
        connected.removeIf(side -> level.hasChunkAt(pos.relative(side)) && !canConnect(level, pos, side));

        Set<Direction> others = EnumSet.allOf(Direction.class);
        others.removeIf(side -> side == front || connected.contains(side) || !level.hasChunkAt(pos.relative(side))
                || !canConnect(level, pos, side));
        if (preferred != null && others.remove(preferred) && connected.size() < MeterConnections.MAX) {
            connected.add(preferred);
        }
        others.stream().limit(MeterConnections.MAX - connected.size()).toList().forEach(connected::add);
        return state.setValue(CONNECTIONS, MeterConnections.of(front, connected));
    }

    /** The display faces the player. The block that they clicked is connected before all others. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        Direction clicked = context.replacingClickedOnBlock() ? null : context.getClickedFace().getOpposite();
        return connect(state, context.getLevel(), context.getClickedPos(), clicked);
    }

    /** Commands, for example, place the block without looking at what is around it. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        BlockState connected = connect(state, level, pos, null);
        if (connected != state) {
            level.setBlockAndUpdate(pos, connected);
        }
    }

    /** Called when a block next to the meter has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
        return connect(updated, level, pos, directionToNeighbor);
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        if (level.getBlockEntity(pos) instanceof PowerMeterBlockEntity meter) {
            meter.read(level);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction front = state.getValue(FACING);
        Direction mirroredFront = mirror.mirror(front);
        Set<Direction> mirrored = EnumSet.noneOf(Direction.class);
        state.getValue(CONNECTIONS).directions(front).forEach(side -> mirrored.add(mirror.mirror(side)));
        return state.setValue(FACING, mirroredFront).setValue(CONNECTIONS, MeterConnections.of(mirroredFront, mirrored));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerMeterBlockEntity(pos, state);
    }
}
