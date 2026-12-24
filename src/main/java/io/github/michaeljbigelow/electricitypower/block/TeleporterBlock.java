package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.TeleporterMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Takes a player who stands on it and sneaks to another Teleporter, see {@link
 * io.github.michaeljbigelow.electricitypower.teleporter.TeleporterTrips}. Sneaking and right-clicking opens a dialog to choose
 * which one. Power gets in on all sides but the top, where the circle shows whether there is enough of it.
 */
public class TeleporterBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    /** Whether there is enough power to teleport. The circle is blue then, and otherwise red. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** How bright the blue circle is. A torch has 14. */
    public static final int LIGHT = 7;
    /** The same for the red one. */
    public static final int LIGHT_WITHOUT_POWER = 3;

    private static final NodeDescriptor NODE = NodeDescriptor.receiver(Faces.allExcept(Direction.UP));

    /** The light only gets out where the circle is, so that it does not shine through the floor into the room below. */
    private static final VoxelShape HOUSING =
            Shapes.join(Shapes.block(), Block.box(1, 15, 1, 15, 16, 15), BooleanOp.ONLY_FIRST);

    public TeleporterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    public static int lightLevel(BlockState state) {
        return state.getValue(POWERED) ? LIGHT : LIGHT_WITHOUT_POWER;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    /** It counts all the time and not only during a trip. Otherwise a trip could overload the circuit. */
    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.teleporterLoad();
    }

    /** The circle is at the top. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == Direction.UP ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    /** Without sneaking, a click does nothing here and can place a block. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TeleporterBlockEntity teleporter) {
            player.openMenu(new TeleporterMenu.Provider(getName(), serverLevel, teleporter));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = correctState(PowerNetwork.get(level), pos, state);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    private static BlockState correctState(PowerNetwork network, BlockPos pos, BlockState state) {
        return state.setValue(POWERED, network.canSupplyAppliances(pos));
    }

    /** Asks the network again if something other than the network has changed the state, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        PowerListener.super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel && newState.is(this)) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState != correctState(network, pos, newState)) {
                network.tellAgain(pos);
            }
        }
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return HOUSING;
    }

    /** Without this, the light would go through the housing. */
    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TeleporterBlockEntity(pos, state);
    }
}
