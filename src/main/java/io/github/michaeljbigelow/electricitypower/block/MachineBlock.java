package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Appliance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Base class for appliances that hold items and work on them, such as the washing machine. A right-click opens the
 * dialog. The {@link MachineBlockEntity} does the work.
 */
public abstract class MachineBlock extends BaseEntityBlock implements Appliance {
    /** Whether the outlet that the machine is plugged into gives it power. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether there is something to do. The machine uses power then, and pauses while there is none. */
    public static final BooleanProperty ON = BooleanProperty.create("on");

    protected MachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED, ON);
    }

    /** Whether the machine is working right now. */
    public static boolean isRunning(BlockState state) {
        return state.getValue(ON) && state.getValue(POWERED);
    }

    private BlockState withPower(BlockState state, BlockGetter level, BlockPos pos) {
        boolean powered = false;
        for (Direction side : Direction.values()) {
            if (plugsInto(state, side)) {
                BlockState neighbor = level.getBlockState(pos.relative(side));
                powered |= neighbor.getBlock() instanceof OutletBlock && neighbor.getValue(OutletBlock.POWERED);
            }
        }
        return state.setValue(POWERED, powered);
    }

    /** The state of a new block apart from its power. */
    protected BlockState orientedFor(BlockPlaceContext context) {
        return defaultBlockState();
    }

    @Override
    public final BlockState getStateForPlacement(BlockPlaceContext context) {
        return withPower(orientedFor(context), context.getLevel(), context.getClickedPos());
    }

    /** Called when a block next to the machine has changed. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction directionToNeighbor, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return withPower(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MenuProvider machine) {
            player.openMenu(machine);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof MachineBlockEntity machine) {
                machine.tick(serverLevel);
            }
        };
    }
}
