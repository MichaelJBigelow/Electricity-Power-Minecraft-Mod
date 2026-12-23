package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Makes power while the sun shines on it. It is as big as a slab. The power only comes out at the bottom, and only into a wire
 * or a wired copy of a vanilla block.
 */
public class SolarPanelBlock extends PowerNodeBlock implements EntityBlock {
    /** Whether the sun shines on the panel. */
    public static final BooleanProperty SUNNY = BooleanProperty.create("sunny");
    /** Whether there is a wire or a wired block below that takes the power. */
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");

    /** How many game ticks pass until the panel looks at the sky again. The same as for a daylight detector. */
    private static final int TICKS_BETWEEN_CHECKS = 20;

    private static final int OUTPUT = Faces.mask(Direction.DOWN);
    private static final NodeDescriptor WORKING = NodeDescriptor.emitter(OUTPUT);
    private static final NodeDescriptor IDLE = NodeDescriptor.idleEmitter(OUTPUT);
    private static final VoxelShape SHAPE = Block.column(16, 0, 8);

    public SolarPanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SUNNY, false).setValue(CONNECTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SUNNY, CONNECTED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return state.getValue(SUNNY) && state.getValue(CONNECTED) ? WORKING : IDLE;
    }

    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return settings.solarPanelSupply();
    }

    /** Whether it is day, the weather is clear, and nothing but air or glass is above the block. */
    private static boolean isSunny(Level level, BlockPos pos) {
        return level.isBrightOutside() && !level.isRaining() && level.canSeeSky(pos);
    }

    private static boolean isWireThatTakesPowerFromAbove(BlockState below) {
        return (below.getBlock() instanceof WiringBlock || below.is(ModBlockTags.WIRED_BLOCKS))
                && below.getBlock() instanceof PowerNode node && node.describeNode(below).accepts(Faces.face(Direction.UP));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return correctState(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    private static BlockState correctState(BlockState state, Level level, BlockPos pos) {
        return state.setValue(SUNNY, isSunny(level, pos))
                .setValue(CONNECTED, isWireThatTakesPowerFromAbove(level.getBlockState(pos.below())));
    }

    /** Called when a block next to the panel has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
        return directionToNeighbor == Direction.DOWN
                ? updated.setValue(CONNECTED, isWireThatTakesPowerFromAbove(neighborState)) : updated;
    }

    /** Looks at the sky. Commands place the block without looking at what is below it, so that is corrected here as well. */
    private static void tick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % TICKS_BETWEEN_CHECKS == 0) {
            BlockState correct = correctState(state, level, pos);
            if (state != correct) {
                level.setBlockAndUpdate(pos, correct);
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The same as a slab: light gets past the upper half. */
    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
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
}
