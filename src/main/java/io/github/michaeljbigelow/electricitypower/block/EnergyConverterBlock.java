package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.EnergyConverterMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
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
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Exchanges power with other mods, which use the energy system of NeoForge (FE). The front is for FE, and the other sides are
 * for watts. A right-click opens a dialog to choose the direction.
 *
 * <p>For the network, it is a storage like the Power Bank: it takes in what is left over, or gives what the generators are
 * short of. So it uses exactly as much FE as the appliances need, and never overloads a circuit.
 */
public class EnergyConverterBlock extends PowerNodeBlock implements EntityBlock {
    /** The side for FE. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Whether watts become FE. If not, it is the other way round. */
    public static final BooleanProperty MAKES_FE = BooleanProperty.create("makes_fe");
    /** Whether there is room for more FE while it makes some, or whether there is FE to make watts of. */
    public static final BooleanProperty READY = BooleanProperty.create("ready");

    private static final Map<Direction, NodeDescriptor> SUPPLYING = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NOT_SUPPLYING = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.values()) {
            SUPPLYING.put(front, NodeDescriptor.storage(Faces.allExcept(front), true));
            NOT_SUPPLYING.put(front, NodeDescriptor.storage(Faces.allExcept(front), false));
        }
    }

    public EnergyConverterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MAKES_FE, true)
                .setValue(READY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MAKES_FE, READY);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (!state.getValue(MAKES_FE) && state.getValue(READY) ? SUPPLYING : NOT_SUPPLYING).get(state.getValue(FACING));
    }

    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return state.getValue(MAKES_FE) ? 0 : settings.energyConverterLimit();
    }

    @Override
    public long intake(BlockState state, PowerSettings settings) {
        return state.getValue(MAKES_FE) && state.getValue(READY) ? settings.energyConverterLimit() : 0;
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the switch for the direction. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new EnergyConverterMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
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
        return new EnergyConverterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.ENERGY_CONVERTER.get() || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((EnergyConverterBlockEntity) blockEntity).tick(serverLevel);
    }
}
