package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * One block of what sticks out of a {@link VariablePistonBlock}: the plate at the end, or a piece of the rod behind it. The
 * piston places and removes them. If one is broken, the whole piston is.
 */
public class VariablePistonArmBlock extends Block {
    /** The direction that the piston pushes in. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Whether this is the end with the plate. */
    public static final BooleanProperty HEAD = BooleanProperty.create("head");
    /** Whether the plate looks sticky. A rod never does. */
    public static final BooleanProperty STICKY = VariablePistonBlock.STICKY;

    private static final Map<Direction, VoxelShape> SHAPES_HEAD =
            Shapes.rotateAll(Shapes.or(Block.boxZ(16, 0, 4), Block.boxZ(4, 4, 16)));
    /** It is thicker than the rod at the plate, which slides out of it. */
    private static final Map<Direction, VoxelShape> SHAPES_ROD = Shapes.rotateAll(Block.boxZ(6, 0, 16));

    public VariablePistonArmBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HEAD, true)
                .setValue(STICKY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HEAD, STICKY);
    }

    /** Where the piston is that an arm belongs to, or null if there is none. */
    private static @Nullable BlockPos findPiston(LevelReader level, BlockPos pos, Direction facing) {
        for (int distance = 1; distance <= PistonSettings.MAX_DISTANCE; distance++) {
            BlockPos candidate = pos.relative(facing, -distance);
            if (level.getBlockEntity(candidate) instanceof VariablePistonBlockEntity piston) {
                return piston.hasArmAt(pos) ? candidate : null;
            }
        }
        return null;
    }

    /** In creative mode, the piston does not drop either. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops()) {
            BlockPos piston = findPiston(level, pos, state.getValue(FACING));
            if (piston != null) {
                level.destroyBlock(piston, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The piston itself changes its arm in a way that does not call this. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        BlockPos piston = findPiston(level, pos, state.getValue(FACING));
        if (piston != null) {
            level.destroyBlock(piston, true);
        }
    }

    /** Without the piston or the rod behind it, for example after a command, it goes away. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        Direction facing = state.getValue(FACING);
        if (directionToNeighbor == facing.getOpposite() && !holds(neighborState, facing)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
    }

    private static boolean holds(BlockState behind, Direction facing) {
        return behind.getBlock() instanceof VariablePistonBlock && behind.getValue(VariablePistonBlock.FACING) == facing
                || behind.getBlock() instanceof VariablePistonArmBlock && behind.getValue(FACING) == facing;
    }

    /** The dialog opens here as well. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Only the server knows how far a piston is out, so the client looks for the closest one.
        for (int distance = 1; distance <= PistonSettings.MAX_DISTANCE; distance++) {
            BlockPos piston = pos.relative(state.getValue(FACING), -distance);
            if (level.getBlockState(piston).getBlock() instanceof VariablePistonBlock block) {
                return block.openDialog(level, piston, player);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(ModItems.VARIABLE_PISTON.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HEAD) ? SHAPES_HEAD : SHAPES_ROD).get(state.getValue(FACING));
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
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
