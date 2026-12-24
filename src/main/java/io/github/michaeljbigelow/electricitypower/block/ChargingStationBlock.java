package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Charges a tool with a battery, and the robot that stands on it. It is as big as a slab and takes its power directly from the
 * block below it, such as a wire or a generator. Unlike the other machines, it is therefore a part of the power network.
 */
public class ChargingStationBlock extends MachineBlock implements PowerListener {
    /** Whether the block below has an output at the top. Without one, the station neither gets nor uses power. */
    public static final BooleanProperty WIRED = BooleanProperty.create("wired");

    private static final NodeDescriptor NODE = NodeDescriptor.receiver(Faces.mask(Direction.DOWN));
    private static final VoxelShape SHAPE = Block.column(16, 0, 8);

    public ChargingStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WIRED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WIRED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) && state.getValue(WIRED) ? settings.chargingStationLoad() : 0;
    }

    /** The only side that power can get in. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == Direction.DOWN ? FaceSetting.INPUT_ONLY : FaceSetting.LOCKED;
    }

    private static boolean deliversPowerUpwards(BlockGetter level, BlockPos below) {
        NodeDescriptor node = PowerNode.at(level, below);
        return node != null && (node.outputs() & Faces.mask(Direction.UP)) != 0;
    }

    /** The network tells the station when power arrives. Until then, it only loses power together with the output below. */
    @Override
    protected BlockState withPower(BlockState state, BlockGetter level, BlockPos pos) {
        boolean isOpen = describeNode(state, FaceWirings.at(level, pos)).accepts(Faces.face(Direction.DOWN));
        boolean wired = isOpen && deliversPowerUpwards(level, pos.below());
        return state.setValue(WIRED, wired).setValue(POWERED, wired && state.getValue(POWERED));
    }

    @Override
    protected boolean isOverloaded(BlockState state, ServerLevel level, BlockPos pos) {
        return state.getValue(WIRED) && PowerNetwork.get(level).isOverloaded(pos);
    }

    private BlockState correctState(ServerLevel level, BlockPos pos, BlockState state) {
        return withPower(state.setValue(POWERED, PowerNetwork.get(level).canSupplyAppliances(pos)), level, pos);
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = correctState(level, pos, state);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    /** Asks the network again if the state does not fit, for example after the block below was exchanged. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        PowerListener.super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel && newState.is(this)
                && newState != correctState(serverLevel, pos, newState)) {
            PowerNetwork.get(serverLevel).tellAgain(pos);
        }
    }

    /** Forgets what a player has changed with the Config Tool. The network finds out by itself that the station is gone. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        FaceWirings.blockReplaced(level, pos, state, level.getBlockState(pos));
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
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

    /** The same as a slab: animals and robots drive or walk over it, and not through it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargingStationBlockEntity(pos, state);
    }
}
