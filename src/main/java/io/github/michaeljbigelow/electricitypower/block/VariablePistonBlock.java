package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.VariablePistonMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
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
 * A piston that is out while it has power. It gets it on all sides but the one that pushes. Sneaking and right-clicking opens a
 * dialog for how far it extends, how fast it moves out and back in, and whether it is sticky. The {@link VariablePistonBlockEntity} moves it, and what
 * sticks out is made of {@link VariablePistonArmBlock}s.
 */
public class VariablePistonBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** The side that pushes. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Whether the plate at the front is somewhere else, no matter how far away. */
    public static final BooleanProperty EXTENDED = BlockStateProperties.EXTENDED;

    /** Whether the plate pulls blocks back. Only for the look: the settings of the block entity decide. */
    public static final BooleanProperty STICKY = BooleanProperty.create("sticky");

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);
    /** The housing without the plate, and the beginning of the rod. */
    private static final Map<Direction, VoxelShape> SHAPES_EXTENDED =
            Shapes.rotateAll(Shapes.or(Block.boxZ(16, 4, 16), Block.boxZ(6, 0, 4)));

    static {
        for (Direction front : Direction.values()) {
            NODES.put(front, NodeDescriptor.receiver(Faces.allExcept(front)));
        }
    }

    public VariablePistonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EXTENDED, false)
                .setValue(STICKY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EXTENDED, STICKY);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }

    /** It counts all the time and not only while it moves, because it also needs power to stay out. */
    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.variablePistonLoad();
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
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        if (level.getBlockEntity(pos) instanceof VariablePistonBlockEntity piston) {
            piston.setPowered(PowerNetwork.get(level).canSupplyAppliances(pos));
        }
    }

    /** Without sneaking, a click does nothing here and can place a block. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return openDialog(level, pos, player);
    }

    InteractionResult openDialog(Level level, BlockPos pos, Player player) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the settings. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new VariablePistonMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    /** The plate faces the player, like that of a normal piston. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VariablePistonBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.VARIABLE_PISTON.get() || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof VariablePistonBlockEntity piston) {
                piston.tick(serverLevel);
            }
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(EXTENDED) ? SHAPES_EXTENDED.get(state.getValue(FACING)) : Shapes.block();
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(EXTENDED);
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
