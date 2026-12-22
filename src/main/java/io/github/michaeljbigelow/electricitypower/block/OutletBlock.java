package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The end of a line. It takes power on every side except the front and supplies the lamps next to it. */
public class OutletBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** The side with the socket. No power gets in there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.values()) {
            NODES.put(front, NodeDescriptor.receiver(Faces.allExcept(front)));
        }
    }

    public OutletBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }

    /** Lamps next to the outlet notice the change by themselves. */
    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        boolean powered = !poweredInputs.isEmpty();
        if (state.getValue(POWERED) != powered) {
            level.setBlockAndUpdate(pos, state.setValue(POWERED, powered));
        }
    }

    /** Corrects {@link #POWERED} if something other than the network has changed it, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState.getValue(POWERED) == network.poweredInputs(pos).isEmpty()) {
                network.tellAgain(pos);
            }
        }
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
        return new PowerNodeBlockEntity(pos, state);
    }
}
