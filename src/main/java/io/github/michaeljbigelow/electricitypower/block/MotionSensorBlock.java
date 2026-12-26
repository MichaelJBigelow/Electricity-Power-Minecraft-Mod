package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.MotionSensorMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A switch that turns itself on when something moves in front of it, and off again some time after the last movement. It needs
 * power at its back to work. While it is on, that power and the power at the four sides leaves through the four sides. A
 * right-click opens a dialog for the time and the range. The {@link MotionSensorBlockEntity} keeps them and looks around.
 */
public class MotionSensorBlock extends PowerNodeBlock implements EntityBlock, PowerListener {
    /** The side with the lens. Power neither gets in nor out there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether power gets through at the moment. */
    public static final BooleanProperty ON = BooleanProperty.create("on");
    /** {@link SensorSettings#reach()}, because the network has to see from the state how much power the sensor uses. */
    public static final IntegerProperty REACH = IntegerProperty.create("reach", SensorSettings.MIN_REACH, SensorSettings.MAX_REACH);

    private static final Map<Direction, NodeDescriptor> NODES_ON = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NODES_OFF = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            int back = Faces.mask(front.getOpposite());
            int inputs = Faces.allExcept(front);
            int sides = inputs & ~back;
            NODES_ON.put(front, NodeDescriptor.consumer(inputs, sides));
            // While it is off, it still uses power from its back, but has nothing to do with the lines at its sides.
            NODES_OFF.put(front, new NodeDescriptor(inputs, sides, false, false, false, back, true, NodeDescriptor.ALL_POWER));
        }
    }

    public MotionSensorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false)
                .setValue(REACH, SensorSettings.DEFAULT.reach()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON, REACH);
    }

    /** The side where the sensor gets the power that it uses itself. */
    public static Direction back(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(ON) ? NODES_ON : NODES_OFF).get(state.getValue(FACING));
    }

    /** It counts all the time and not only while something moves, because the sensor has to look for it. */
    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(REACH) * settings.motionSensorLoadPerBlock();
    }

    /** Without power at the back, it turns off right away. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        if (!poweredInputs.contains(back(state)) && level.getBlockEntity(pos) instanceof MotionSensorBlockEntity sensor) {
            sensor.turnOff();
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the time and the range. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new MotionSensorMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    /** The back always takes power, and the lens is always at the front. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(FACING).getAxis() ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MotionSensorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.MOTION_SENSOR.get() || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof MotionSensorBlockEntity sensor) {
                sensor.tick(serverLevel);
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
