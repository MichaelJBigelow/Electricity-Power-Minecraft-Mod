package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Appliance;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Supplies the appliance in front of it. It takes power on every side except the front and passes it on to all other sides,
 * like a Wire Junction.
 */
public class OutletBlock extends FacadeBlock implements PowerListener, EntityBlock {
    /** The side with the socket. It is always an output, and the only side that appliances can be plugged into. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Whether the appliance in front of the outlet gets power. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether power arrives, but the circuit has too little of it. {@link #POWERED} is false then. */
    public static final BooleanProperty OVERLOADED = BooleanProperty.create("overloaded");

    public static final String NO_POWER_KEY = "block.electricitypower.outlet.no_power";
    public static final String NO_LIMITS_KEY = "block.electricitypower.outlet.no_limits";
    public static final String UNLIMITED_KEY = "block.electricitypower.outlet.unlimited";
    public static final String CIRCUIT_KEY = "block.electricitypower.outlet.circuit";
    public static final String OVERLOADED_KEY = "block.electricitypower.outlet.overloaded";

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.values()) {
            NODES.put(front, NodeDescriptor.outlet(Faces.face(front)));
        }
    }

    /** The one with a look of its own. */
    public OutletBlock(Properties properties) {
        this(null, properties);
    }

    public OutletBlock(@Nullable BlockState original, Properties properties) {
        super(original, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false)
                .setValue(OVERLOADED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, OVERLOADED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }

    /**
     * Whether an appliance is plugged into the front of at least one outlet that has the given property, which is
     * {@link #POWERED} or {@link #OVERLOADED}.
     */
    static boolean isPluggedIn(BlockGetter level, BlockPos pos, BlockState state, Appliance appliance, BooleanProperty property) {
        for (Direction side : Direction.values()) {
            if (appliance.plugsInto(state, side) && isSupplying(level.getBlockState(pos.relative(side)), side, property)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The highest {@link PowerNetwork#powerLevel} of all outlets that an appliance is plugged into and that supply it. 0 if the
     * network has not been worked out yet.
     */
    static int suppliedPower(ServerLevel level, BlockPos pos, BlockState state, Appliance appliance) {
        int power = 0;
        for (Direction side : Direction.values()) {
            if (appliance.plugsInto(state, side) && isSupplying(level.getBlockState(pos.relative(side)), side, POWERED)) {
                power = Math.max(power, PowerNetwork.get(level).powerLevel(pos.relative(side)));
            }
        }
        return power;
    }

    /** Whether a block is an outlet that has the given property and whose front faces the appliance on the opposite side. */
    private static boolean isSupplying(BlockState neighbor, Direction side, BooleanProperty property) {
        return neighbor.getBlock() instanceof OutletBlock && neighbor.getValue(FACING) == side.getOpposite()
                && neighbor.getValue(property);
    }

    /**
     * The appliance in front of the outlet notices by itself when the state of the outlet changes. A lamp also has to know when
     * only the {@linkplain PowerNetwork#powerLevel level} of the power is different.
     */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = correctState(PowerNetwork.get(level), pos, state);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
        BlockPos front = pos.relative(state.getValue(FACING));
        BlockState appliance = level.getBlockState(front);
        if (appliance.getBlock() instanceof LampBlock lamp) {
            lamp.updatePower(level, front, appliance);
        }
    }

    private static BlockState correctState(PowerNetwork network, BlockPos pos, BlockState state) {
        return state.setValue(POWERED, network.canSupplyAppliances(pos)).setValue(OVERLOADED, network.isOverloaded(pos));
    }

    /** Corrects the state if something other than the network has changed it, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState != correctState(network, pos, newState)) {
                network.tellAgain(pos);
            }
        }
    }

    /** Called when a block next to the outlet has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (level instanceof ServerLevel serverLevel && directionToNeighbor == state.getValue(FACING)) {
            PowerNetwork.get(serverLevel).blockInFrontOfOutletChanged(pos, directionToNeighbor, neighborState);
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
    }

    /** Shows how much power the circuit has and needs. Only with empty hands, so that a lamp can still be placed. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.sendOverlayMessage(describeCircuit(PowerNetwork.get(serverLevel), pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** What a player sees after a right-click. */
    public static Component describeCircuit(PowerNetwork network, BlockPos pos) {
        Circuit circuit = network.circuit(pos);
        if (circuit == null) {
            return Component.translatable(network.poweredInputs(pos).isEmpty() ? NO_POWER_KEY : NO_LIMITS_KEY);
        }
        if (!circuit.hasSource()) {
            return Component.translatable(NO_POWER_KEY);
        }
        if (circuit.isUnlimited()) {
            return Component.translatable(UNLIMITED_KEY, circuit.load());
        }
        return Component.translatable(circuit.isOverloaded() ? OVERLOADED_KEY : CIRCUIT_KEY, circuit.supply(), circuit.load());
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
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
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
