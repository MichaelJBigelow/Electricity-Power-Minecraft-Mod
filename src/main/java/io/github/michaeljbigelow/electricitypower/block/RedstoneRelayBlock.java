package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/**
 * Carries power straight through like a wire, but only while a redstone signal arrives at one of the four sides between
 * its ends.
 */
public class RedstoneRelayBlock extends StraightWiringBlock {
    /** Whether there is a redstone signal, so that power gets through. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final Map<Direction, NodeDescriptor> CLOSED = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            int ends = Faces.mask(facing, facing.getOpposite());
            CLOSED.put(facing, new NodeDescriptor(ends, ends, false, false, false));
        }
    }

    public RedstoneRelayBlock(Properties properties) {
        super(Form.FULL_BLOCK, properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    /** With a signal, it is the same as a wire. */
    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return state.getValue(POWERED) ? super.describeNode(state) : CLOSED.get(state.getValue(FACING));
    }

    /** The other sides are for redstone. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return isControlSide(state, side) ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    /** Whether redstone counts at this side of the block. */
    private static boolean isControlSide(BlockState state, Direction side) {
        return side.getAxis() != state.getValue(FACING).getAxis();
    }

    private static BlockState withSignal(BlockState state, SignalGetter level, BlockPos pos) {
        boolean powered = false;
        for (Direction side : Direction.values()) {
            powered |= isControlSide(state, side) && level.hasSignal(pos.relative(side), side);
        }
        return state.setValue(POWERED, powered);
    }

    private static void updateSignal(BlockState state, Level level, BlockPos pos) {
        BlockState correct = withSignal(state, level, pos);
        if (correct != state) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withSignal(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    /** Also called after every change of the state. The wrench, for example, moves the sides that redstone counts at. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        updateSignal(state, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
            boolean movedByPiston) {
        if (!level.isClientSide()) {
            updateSignal(state, level, pos);
        }
    }

    /** @param direction where the block is, seen from the redstone next to it */
    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && isControlSide(state, direction);
    }
}
