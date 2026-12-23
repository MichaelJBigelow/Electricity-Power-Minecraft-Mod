package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.ElectricFireplaceMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A fireplace with a fire that is not real. The more power it gets, the brighter it shines and the further its {@linkplain
 * FireplaceHeat heat} reaches. It only takes power from wires and wired copies of vanilla blocks, behind it and below it. A
 * right-click opens a dialog to choose what the fire looks like.
 */
public class ElectricFireplaceBlock extends WiredLightBlock {
    /** The side with the fire. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<FireplaceStyle> STYLE = EnumProperty.create("style", FireplaceStyle.class);
    /** Whether power can get in at the back. See {@link #isOpenForWires}. */
    public static final BooleanProperty BACK_OPEN = BooleanProperty.create("back_open");
    /** The same for the bottom. */
    public static final BooleanProperty BOTTOM_OPEN = BooleanProperty.create("bottom_open");
    /** Almost as bright as a {@link LampBlock}. */
    public static final int LIGHT = 14;

    private static final int TICKS_BETWEEN_HEATING = 20;

    /** For each front, the descriptors in the order of {@link #index}. */
    private static final Map<Direction, NodeDescriptor[]> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            int back = Faces.mask(front.getOpposite());
            int bottom = Faces.mask(Direction.DOWN);
            NODES.put(front, new NodeDescriptor[] {NodeDescriptor.receiver(0), NodeDescriptor.receiver(back),
                    NodeDescriptor.receiver(bottom), NodeDescriptor.receiver(back | bottom)});
        }
    }

    /** The mantel, the foot, the pillars, the beam above the fire and the wall behind it. The model has the same measures. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
            Block.box(0, 14, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 2, 16), Block.box(0, 2, 1, 2, 14, 16),
            Block.box(14, 2, 1, 16, 14, 16), Block.box(2, 12, 1, 14, 14, 16), Block.box(2, 2, 8, 14, 12, 16)));

    public ElectricFireplaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false)
                .setValue(POWER, PowerLevel.STEPS).setValue(STYLE, FireplaceStyle.FLAMES)
                .setValue(BACK_OPEN, true).setValue(BOTTOM_OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWER, STYLE, BACK_OPEN, BOTTOM_OPEN);
    }

    private static int index(BlockState state) {
        return (state.getValue(BACK_OPEN) ? 1 : 0) + (state.getValue(BOTTOM_OPEN) ? 2 : 0);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING))[index(state)];
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.electricFireplaceLoad();
    }

    /** The same state, but with the two sides open or not as the blocks there require. */
    private static BlockState withOpenSides(BlockState state, Level level, BlockPos pos) {
        return state.setValue(BACK_OPEN, isOpenForWires(level, pos, state.getValue(FACING).getOpposite()))
                .setValue(BOTTOM_OPEN, isOpenForWires(level, pos, Direction.DOWN));
    }

    /** The front faces the player, except if they click a wire. Then the back is there. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction front = context.getHorizontalDirection().getOpposite();
        if (!context.replacingClickedOnBlock() && context.getClickedFace().getAxis().isHorizontal()) {
            Direction clicked = context.getClickedFace().getOpposite();
            if (WiringBlock.isWire(level.getBlockState(pos.relative(clicked))) && WiringBlock.canGivePower(level, pos, clicked)) {
                front = clicked.getOpposite();
            }
        }
        return withOpenSides(defaultBlockState().setValue(FACING, front), level, pos);
    }

    /** Called when a block next to the fireplace has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        BlockState updated = super.updateShape(state, level, ticks, pos, directionToNeighbor, neighborPos, neighborState, random);
        return level instanceof ServerLevel serverLevel ? withOpenSides(updated, serverLevel, pos) : updated;
    }

    /** Commands place the block without looking at what is next to it, so that is corrected here. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = withOpenSides(state, level, pos);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
        super.onPowerChanged(level, pos, correct, poweredInputs);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the two styles. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new ElectricFireplaceMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.POWER_NODE.get() || !(level instanceof ServerLevel serverLevel) || !state.getValue(LIT)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (tickLevel.getGameTime() % TICKS_BETWEEN_HEATING == 0) {
                FireplaceHeat.heat(serverLevel, pos, tickState.getValue(FACING), tickState.getValue(POWER));
            }
        };
    }

    /** The flames crackle, and the grid is silent. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && state.getValue(STYLE) == FireplaceStyle.FLAMES && random.nextInt(10) == 0) {
            float loudness = (float) state.getValue(POWER) / PowerLevel.STEPS;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.2F + 0.6F * loudness, 0.6F + 0.7F * random.nextFloat(), false);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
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
