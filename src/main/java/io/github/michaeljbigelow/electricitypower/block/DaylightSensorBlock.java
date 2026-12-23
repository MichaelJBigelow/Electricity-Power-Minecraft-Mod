package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.DaylightSensorMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Lets power through from the left to the right and back while the sun shines on it, or only while it does not. A right-click
 * opens a dialog to choose between the two.
 */
public class DaylightSensorBlock extends PowerNodeBlock implements EntityBlock {
    /** The side with the light. Power gets in and out on the left and on the right of it. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there is sunlight. */
    public static final BooleanProperty SUNLIGHT = BooleanProperty.create("sunlight");
    /** Whether power gets through while there is no sunlight, and not while there is. */
    public static final BooleanProperty INVERTED = BlockStateProperties.INVERTED;

    /** How many game ticks pass until the sensor looks at the sky again. The same as for a Solar Panel. */
    private static final int TICKS_BETWEEN_CHECKS = 20;

    private static final Map<Direction, NodeDescriptor> NODES_OPEN = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NODES_CLOSED = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            int ends = Faces.mask(front.getClockWise(), front.getCounterClockWise());
            NODES_OPEN.put(front, NodeDescriptor.conductor(ends, ends));
            NODES_CLOSED.put(front, new NodeDescriptor(ends, ends, false, false, false));
        }
    }

    /** The housing, and the glass dome with the sensor on top of it. The model has the same measures. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(
            Shapes.or(Block.box(0, 0, 2, 16, 12, 14), Block.box(5, 12, 5, 11, 15, 11)));

    public DaylightSensorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SUNLIGHT, false)
                .setValue(INVERTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SUNLIGHT, INVERTED);
    }

    /** Whether power gets through. */
    public static boolean isOpen(BlockState state) {
        return state.getValue(SUNLIGHT) != state.getValue(INVERTED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (isOpen(state) ? NODES_OPEN : NODES_CLOSED).get(state.getValue(FACING));
    }

    /**
     * Whether it is day, and nothing but air or glass is above the block. Rain only makes the light weaker, but it is dark
     * during a thunderstorm.
     */
    private static boolean hasSunlight(Level level, BlockPos pos) {
        return level.isBrightOutside() && level.canSeeSky(pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the toggle switch. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new DaylightSensorMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, findFront(context))
                .setValue(SUNLIGHT, hasSunlight(context.getLevel(), context.getClickedPos()));
    }

    /**
     * The front faces the player. It only turns to the side if a line would not be connected otherwise: the one that the player
     * clicked, or one in front of or behind the sensor while there is none on its left and right.
     */
    private static Direction findFront(BlockPlaceContext context) {
        Direction front = context.getHorizontalDirection().getOpposite();
        Direction clicked = context.replacingClickedOnBlock() ? null : context.getClickedFace().getOpposite();
        boolean turn;
        if (clicked != null && clicked.getAxis().isHorizontal() && connectsTo(context, clicked)) {
            turn = clicked.getAxis() == front.getAxis();
        } else {
            turn = !connectsTo(context, front.getClockWise()) && !connectsTo(context, front.getCounterClockWise())
                    && (connectsTo(context, front) || connectsTo(context, front.getOpposite()));
        }
        if (!turn) {
            return front;
        }
        // Of the two other directions, the one that the player sees better.
        for (Direction looking : WiringBlock.lookingDirections(context)) {
            if (looking.getAxis().isHorizontal() && looking.getAxis() != front.getAxis()) {
                return looking.getOpposite();
            }
        }
        return front.getClockWise();
    }

    private static boolean connectsTo(BlockPlaceContext context, Direction side) {
        return WiringBlock.canGivePower(context.getLevel(), context.getClickedPos(), side)
                || WiringBlock.canTakePower(context.getLevel(), context.getClickedPos(), side);
    }

    private static void tick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % TICKS_BETWEEN_CHECKS == 0) {
            BlockState correct = state.setValue(SUNLIGHT, hasSunlight(level, pos));
            if (state != correct) {
                level.setBlockAndUpdate(pos, correct);
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.POWER_NODE.get() || level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> tick(tickLevel, pos, tickState);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
