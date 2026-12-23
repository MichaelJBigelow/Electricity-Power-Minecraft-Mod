package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A lantern at a wall. It takes its power from the block behind it, such as a wire or a wired copy of a vanilla block, and not
 * from the front of an outlet like {@link LampBlock}. It is therefore a part of the power network.
 */
public class ExteriorWallLampBlock extends PowerNodeBlock implements PowerListener, EntityBlock, DimmableLight {
    /** The side that is turned away from the wall. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Enough to keep the ground in front of a door safe, but weaker than a {@link LampBlock}, which lights up a room. */
    public static final int LIGHT = 12;

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            NODES.put(front, NodeDescriptor.receiver(Faces.mask(front.getOpposite())));
        }
    }

    /** The plate at the wall, the lantern, its two roofs and the bracket. The model has the same measures. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
            Block.box(4.5, 2, 14.5, 11.5, 13, 16), Block.box(4, 1, 4, 12, 10, 12), Block.box(2.5, 10, 2.5, 13.5, 11, 13.5),
            Block.box(5, 11, 5, 11, 12.5, 11), Block.box(7, 11, 7, 9, 16, 14.5)));

    public ExteriorWallLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false)
                .setValue(POWER, PowerLevel.STEPS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWER);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.exteriorWallLampLoad();
    }

    /**
     * The back is at a block that power can come from, if there is one. The block that the player clicked comes first, and then
     * the others, in the order in which the player looks at them. Without any, the lamp hangs at the block that was clicked.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, findWall(context).getOpposite());
    }

    private static Direction findWall(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction clicked = context.replacingClickedOnBlock() ? null : context.getClickedFace().getOpposite();
        boolean clickedWall = clicked != null && clicked.getAxis().isHorizontal();
        if (clickedWall && WiringBlock.canGivePower(level, pos, clicked)) {
            return clicked;
        }
        for (Direction looking : WiringBlock.lookingDirections(context)) {
            if (looking.getAxis().isHorizontal() && WiringBlock.canGivePower(level, pos, looking)) {
                return looking;
            }
        }
        return clickedWall ? clicked : context.getHorizontalDirection();
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = correctState(PowerNetwork.get(level), pos, state);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    private static BlockState correctState(PowerNetwork network, BlockPos pos, BlockState state) {
        boolean lit = network.canSupplyAppliances(pos);
        return state.setValue(LIT, lit).setValue(POWER, lit ? network.powerLevel(pos) : PowerLevel.STEPS);
    }

    /** Asks the network again if something other than the network has changed the state, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        PowerListener.super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel && newState.is(this)) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState != correctState(network, pos, newState)) {
                network.tellAgain(pos);
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }
}
