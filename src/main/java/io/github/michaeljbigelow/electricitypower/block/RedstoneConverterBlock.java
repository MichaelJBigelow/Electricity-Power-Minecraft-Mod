package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.RedstoneConverterMenu;
import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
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
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/**
 * Turns electricity into a redstone signal, or a redstone signal into electricity. One side is for electricity and
 * another one for redstone. Nothing connects to the other four. The wrench opens a dialog that changes all of this.
 *
 * <p>The electricity is only a signal: it switches gates, but adds no watts to its circuit.
 */
public class RedstoneConverterBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** The side for electricity. */
    public static final EnumProperty<Direction> ELECTRICITY = EnumProperty.create("electricity", Direction.class);
    /** The side for redstone. The dialog never puts it on the same side as {@link #ELECTRICITY}. */
    public static final EnumProperty<Direction> REDSTONE = EnumProperty.create("redstone", Direction.class);
    /** Whether electricity is the input and redstone the output. If not, it is the other way round. */
    public static final BooleanProperty ELECTRICITY_INPUT = BooleanProperty.create("electricity_input");
    /** Whether something arrives at the input, so that there is an output. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The strength of the redstone signal. */
    public static final int SIGNAL = 15;

    private static final Map<Direction, NodeDescriptor> INPUTS = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> OUTPUTS_ON = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> OUTPUTS_OFF = new EnumMap<>(Direction.class);

    static {
        for (Direction side : Direction.values()) {
            INPUTS.put(side, NodeDescriptor.receiver(Faces.mask(side)));
            OUTPUTS_ON.put(side, NodeDescriptor.emitter(Faces.mask(side)));
            OUTPUTS_OFF.put(side, NodeDescriptor.idleEmitter(Faces.mask(side)));
        }
    }

    public RedstoneConverterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ELECTRICITY, Direction.SOUTH).setValue(REDSTONE, Direction.NORTH)
                .setValue(ELECTRICITY_INPUT, true).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ELECTRICITY, REDSTONE, ELECTRICITY_INPUT, POWERED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(ELECTRICITY_INPUT) ? INPUTS : state.getValue(POWERED) ? OUTPUTS_ON : OUTPUTS_OFF)
                .get(state.getValue(ELECTRICITY));
    }

    /** The dialog of the wrench decides which side it is and what it does, so here it can only be closed. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side != state.getValue(ELECTRICITY) ? FaceSetting.LOCKED
                : state.getValue(ELECTRICITY_INPUT) ? FaceSetting.INPUT_ONLY : FaceSetting.OUTPUT_ONLY;
    }

    /** Otherwise a lever would be an endless source of power. */
    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return 0;
    }

    /** The electricity side faces the player and the signal leaves where they look. The wrench can change that. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getHorizontalDirection();
        return defaultBlockState().setValue(ELECTRICITY, look.getOpposite()).setValue(REDSTONE, look);
    }

    // What the dialog does

    /** The dialog that the wrench opens. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new RedstoneConverterMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    /** Moves electricity or redstone to a side. If the other one is there, the two change places. */
    public static BlockState withSide(BlockState state, EnumProperty<Direction> property, Direction side) {
        EnumProperty<Direction> other = property == ELECTRICITY ? REDSTONE : ELECTRICITY;
        BlockState moved = state.setValue(property, side);
        return state.getValue(other) == side ? moved.setValue(other, state.getValue(property)) : moved;
    }

    /**
     * Changes the sides or the direction of a placed converter. The output is off until the new input is known at the end
     * of the tick, so that no signal gets out on a side where it does not belong.
     */
    public static void reconfigure(Level level, BlockPos pos, BlockState changed) {
        if (level instanceof ServerLevel serverLevel) {
            // Whoever chooses a side for the electricity wants it to be open.
            FaceWirings.store(serverLevel, pos, FaceWiring.DEFAULT);
        }
        level.setBlockAndUpdate(pos, changed.setValue(POWERED, false));
    }

    // Input

    private static boolean hasInput(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(ELECTRICITY_INPUT)) {
            return PowerNetwork.get(level).isInputPowered(pos, state.getValue(ELECTRICITY));
        }
        Direction side = state.getValue(REDSTONE);
        return level.hasSignal(pos.relative(side), side);
    }

    private static void updateOutput(ServerLevel level, BlockPos pos, BlockState state) {
        boolean powered = hasInput(level, pos, state);
        if (powered != state.getValue(POWERED)) {
            level.setBlockAndUpdate(pos, state.setValue(POWERED, powered));
        }
    }

    /** Also called once after the block was placed, loaded or changed. That is when the redstone is looked at first. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        updateOutput(level, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
            boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && !state.getValue(ELECTRICITY_INPUT)) {
            updateOutput(serverLevel, pos, state);
        }
    }

    /** Checks the input after every change, whether it was the dialog, a command or something else. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.get(serverLevel).tellAgain(pos);
        }
    }

    // Redstone output

    /** The side that a redstone signal leaves through right now. */
    private @Nullable Direction signalSide(BlockState state) {
        return state.is(this) && state.getValue(ELECTRICITY_INPUT) && state.getValue(POWERED) ? state.getValue(REDSTONE) : null;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** @param direction where the block is, seen from the redstone next to it */
    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && direction.getOpposite() == state.getValue(REDSTONE);
    }

    /** @param direction where the block is, seen from the one that asks */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return signalSide(state) == direction.getOpposite() ? SIGNAL : 0;
    }

    /** The signal goes through a solid block, like that of a repeater. */
    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        Direction before = signalSide(oldState);
        Direction now = signalSide(state);
        if (before != now) {
            updateBehind(level, pos, before);
            updateBehind(level, pos, now);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        updateBehind(level, pos, signalSide(state));
    }

    /** The game only updates the blocks next to this one. A signal that goes through a solid block reaches further. */
    private void updateBehind(Level level, BlockPos pos, @Nullable Direction side) {
        if (side != null) {
            level.updateNeighborsAtExceptFromFacing(pos.relative(side), this, side.getOpposite(),
                    ExperimentalRedstoneUtils.initialOrientation(level, side, null));
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ELECTRICITY, rotation.rotate(state.getValue(ELECTRICITY)))
                .setValue(REDSTONE, rotation.rotate(state.getValue(REDSTONE)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ELECTRICITY, mirror.mirror(state.getValue(ELECTRICITY)))
                .setValue(REDSTONE, mirror.mirror(state.getValue(REDSTONE)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }
}
