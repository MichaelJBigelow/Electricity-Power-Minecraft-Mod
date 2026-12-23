package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;

/** Base class for what hangs from the ceiling. It only takes power at the top, from wires and wired copies of vanilla blocks. */
public abstract class CeilingBlock extends WiredLightBlock {
    /** Whether power can get in at the top. See {@link #isOpenForWires}. */
    public static final BooleanProperty TOP_OPEN = BooleanProperty.create("top_open");

    private static final NodeDescriptor OPEN = NodeDescriptor.receiver(Faces.mask(Direction.UP));
    private static final NodeDescriptor CLOSED = NodeDescriptor.receiver(0);

    protected CeilingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(POWER, PowerLevel.STEPS).setValue(TOP_OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWER, TOP_OPEN);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return state.getValue(TOP_OPEN) ? OPEN : CLOSED;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(TOP_OPEN,
                isOpenForWires(context.getLevel(), context.getClickedPos(), Direction.UP));
    }

    /** Called when a block next to this one has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
        return level instanceof ServerLevel serverLevel
                ? updated.setValue(TOP_OPEN, isOpenForWires(serverLevel, pos, Direction.UP)) : updated;
    }

    /** Commands place the block without looking at what is above it, so that is corrected here. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = state.setValue(TOP_OPEN, isOpenForWires(level, pos, Direction.UP));
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
        super.onPowerChanged(level, pos, correct, poweredInputs);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
