package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A {@link LampBlock} that is two blocks tall. Only the lower half can be plugged into an outlet. The upper half has the shade,
 * so the light comes from there. It always copies the lower one.
 */
public class FloorLampBlock extends LampBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    /** The foot and the pole. */
    private static final VoxelShape LOWER_SHAPE = Shapes.or(Block.column(12, 0, 2), Block.column(8, 2, 3), Block.column(2, 3, 16));
    /** The end of the pole, the shade, its lid and the knob. */
    private static final VoxelShape UPPER_SHAPE = Shapes.or(Block.column(2, 0, 4), Block.column(10, 4, 14),
            Block.column(12, 14, 15), Block.column(2, 15, 16));

    public FloorLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HALF);
    }

    /** The light level of a state. The lower half does not shine. */
    public static int lightLevel(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? DimmableLight.lightLevel(state, LIGHT) : 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? UPPER_SHAPE : LOWER_SHAPE;
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER && side != Direction.UP;
    }

    @Override
    protected BlockState withPower(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            return super.withPower(state, level, pos);
        }
        BlockState lower = level.getBlockState(pos.below());
        return isOtherHalf(state, lower) ? state.setValue(LIT, lower.getValue(LIT)).setValue(POWER, lower.getValue(POWER)) : state;
    }

    private boolean isOtherHalf(BlockState state, BlockState neighbor) {
        return neighbor.is(this) && neighbor.getValue(HALF) != state.getValue(HALF);
    }

    /** There has to be room for both halves. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        return pos.getY() < level.getMaxY() && level.getBlockState(pos.above()).canBeReplaced(context)
                ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
        level.setBlockAndUpdate(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
    }

    /** One half does not stay without the other. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (directionToNeighbor == state.getValue(HALF).getDirectionToOther() && !isOtherHalf(state, neighborState)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
    }

    /** Only the lower half drops the lamp. In creative mode, it must not do that if a player breaks the upper half. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos lowerPos = pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(HALF) == DoubleBlockHalf.UPPER
                && isOtherHalf(state, lower)) {
            level.setBlock(lowerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            level.levelEvent(player, LevelEvent.PARTICLES_DESTROY_BLOCK, lowerPos, Block.getId(lower));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
