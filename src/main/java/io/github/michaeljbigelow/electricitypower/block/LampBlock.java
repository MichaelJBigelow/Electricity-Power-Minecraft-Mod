package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Appliance;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shines while it is in front of an outlet that has power, and weaker if the power is dimmed. It is not part of the power
 * network itself.
 */
public class LampBlock extends Block implements Appliance, DimmableLight {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** As bright as a block can be, so that one lamp is enough for a room. */
    public static final int LIGHT = 15;

    /** The foot, the neck, the shade and its lid. */
    private static final VoxelShape SHAPE = Shapes.or(Block.column(10, 0, 2), Block.column(6, 2, 3), Block.column(2, 3, 5),
            Block.column(8, 5, 14), Block.column(10, 14, 15), Block.column(2, 15, 16));

    public LampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(POWER, PowerLevel.STEPS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.lampLoad();
    }

    /** The rule for when a lamp shines. The outlet can be on any side of the lamp, but its front has to face the lamp. */
    protected BlockState withPower(BlockState state, BlockGetter level, BlockPos pos) {
        if (!OutletBlock.isPluggedIn(level, pos, state, this, OutletBlock.POWERED)) {
            return state.setValue(LIT, false).setValue(POWER, PowerLevel.STEPS);
        }
        // Only the server knows the network. Right after loading, it does not know it either, and the lamp stays as it is.
        int power = level instanceof ServerLevel serverLevel ? OutletBlock.suppliedPower(serverLevel, pos, state, this) : 0;
        return power == 0 ? state.setValue(LIT, true) : state.setValue(LIT, true).setValue(POWER, power);
    }

    /** Called by the outlet, because its own state does not say how much the power is dimmed. */
    void updatePower(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState correct = withPower(state, level, pos);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withPower(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    /** Called when a block next to the lamp has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return withPower(state, level, pos);
    }
}
