package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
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

/**
 * Combines two signals into one. The signals arrive on the left and on the right, and the result leaves at the front.
 * The gate also needs power at the back: without it, there is never an output.
 *
 * <p>The output follows the inputs with a delay. That makes loops through gates harmless: a gate that is connected to
 * itself changes every few ticks instead of being worked out forever.
 */
public class LogicGateBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** What a gate makes of its two signals. */
    @FunctionalInterface
    public interface Rule {
        boolean output(boolean left, boolean right);
    }

    /** The side that the output is on. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether power leaves at the front. */
    public static final BooleanProperty OUTPUT = BooleanProperty.create("output");
    /** Game ticks between a change of the inputs and the change of the output. */
    public static final int DELAY = 2;

    private static final Map<Direction, NodeDescriptor> NODES_ON = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NODES_OFF = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            int inputs = Faces.mask(front.getOpposite(), front.getCounterClockWise(), front.getClockWise());
            NODES_ON.put(front, NodeDescriptor.relay(inputs, Faces.mask(front.getOpposite()), Faces.mask(front)));
            NODES_OFF.put(front, new NodeDescriptor(inputs, Faces.mask(front), false, false, false));
        }
    }

    private final Rule rule;

    public LogicGateBlock(Rule rule, Properties properties) {
        super(properties);
        this.rule = rule;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OUTPUT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OUTPUT);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(OUTPUT) ? NODES_ON : NODES_OFF).get(state.getValue(FACING));
    }

    /** The power comes from the circuit at the back. */
    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return 0;
    }

    /** The output that the gate should have with these inputs. */
    private boolean outputFor(BlockState state, Set<Direction> poweredInputs) {
        Direction front = state.getValue(FACING);
        return poweredInputs.contains(front.getOpposite())
                && rule.output(poweredInputs.contains(front.getCounterClockWise()), poweredInputs.contains(front.getClockWise()));
    }

    /** Never changes the output right away, see rule 8 in {@code docs/power-network.md}. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        if (outputFor(state, poweredInputs) != state.getValue(OUTPUT) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, DELAY);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        PowerNetwork network = PowerNetwork.get(level);
        // Right after loading, the network does not know the inputs yet. The gate is told as soon as it does.
        if (network.wasTold(pos)) {
            boolean output = outputFor(state, network.poweredInputs(pos));
            if (output != state.getValue(OUTPUT)) {
                level.setBlockAndUpdate(pos, state.setValue(OUTPUT, output));
            }
        }
    }

    /** Corrects {@link #OUTPUT} if something other than the gate has changed it, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (outputFor(newState, network.poweredInputs(pos)) != newState.getValue(OUTPUT)) {
                network.tellAgain(pos);
            }
        }
    }

    /** Every side has a job of its own, so it can only be closed. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side.getAxis().isVertical() ? FaceSetting.LOCKED
                : side == state.getValue(FACING) ? FaceSetting.OUTPUT_ONLY : FaceSetting.INPUT_ONLY;
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    /** The output points where the player looks, as with a wire. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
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
