package io.github.michaeljbigelow.electricitypower.block;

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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/**
 * Stores the power that the appliances of its circuit do not use, and supplies it when the generators are too weak or gone.
 * Power gets in and out on all sides except the front, which shows how much is left.
 */
public class PowerBankBlock extends PowerNodeBlock implements EntityBlock {
    /** The side with the display. Nothing connects there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final int EMPTY = 0;
    public static final int FULL = 10;
    /**
     * How many bars the display shows. {@link #EMPTY} means that the bank supplies nothing, and {@link #FULL} that nothing
     * more fits in.
     */
    public static final IntegerProperty BARS = IntegerProperty.create("bars", EMPTY, FULL);

    private static final Map<Direction, NodeDescriptor> WITH_POWER = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> WITHOUT_POWER = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            WITH_POWER.put(front, NodeDescriptor.storage(Faces.allExcept(front), true));
            WITHOUT_POWER.put(front, NodeDescriptor.storage(Faces.allExcept(front), false));
        }
    }

    public PowerBankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BARS, EMPTY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BARS);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(BARS) == EMPTY ? WITHOUT_POWER : WITH_POWER).get(state.getValue(FACING));
    }

    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return settings.powerBankSupply();
    }

    @Override
    public long intake(BlockState state, PowerSettings settings) {
        return state.getValue(BARS) == FULL ? 0 : settings.powerBankSupply();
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        return new PowerBankBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.POWER_BANK.get() || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ((PowerBankBlockEntity) blockEntity).tick(serverLevel);
    }
}
