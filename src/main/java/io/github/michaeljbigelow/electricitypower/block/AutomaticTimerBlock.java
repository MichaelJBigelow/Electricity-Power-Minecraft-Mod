package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.AutomaticTimerMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import org.jspecify.annotations.Nullable;

/**
 * A switch that turns itself on and off at two times of the day. A right-click opens a dialog to choose them. The {@link
 * AutomaticTimerBlockEntity} keeps them and looks at the clock.
 */
public class AutomaticTimerBlock extends PowerNodeBlock implements EntityBlock {
    /** The side with the clock. Power neither gets in nor out there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Whether power gets through at the moment. */
    public static final BooleanProperty ON = BooleanProperty.create("on");

    private static final Map<Direction, NodeDescriptor> NODES_ON = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NODES_OFF = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.values()) {
            int sides = Faces.allExcept(front);
            NODES_ON.put(front, NodeDescriptor.conductor(sides, sides));
            NODES_OFF.put(front, new NodeDescriptor(sides, sides, false, false, false));
        }
    }

    public AutomaticTimerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(ON) ? NODES_ON : NODES_OFF).get(state.getValue(FACING));
    }

    /** The time of the day in minutes. Where there is no day and night, such as in the Nether, it is that of the Overworld. */
    public static int minuteOfDay(Level level) {
        return TimerSchedule.minuteOfDay(
                level.dimensionType().hasFixedTime() ? level.getOverworldClockTime() : level.getDefaultClockTime());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the two times. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new AutomaticTimerMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == state.getValue(FACING) ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite())
                .setValue(ON, TimerSchedule.DEFAULT.isOnAt(minuteOfDay(context.getLevel())));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutomaticTimerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.AUTOMATIC_TIMER.get() || level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof AutomaticTimerBlockEntity timer) {
                timer.tick();
            }
        };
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
