package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Goes "ding" when somebody presses the button at its front, and "dong" when the button comes out again. It takes its power
 * from a wire above or below it and does not pass it on.
 */
public class DoorbellBlock extends FacadeBlock implements PowerListener, EntityBlock {
    /** The side with the button. Never the top or the bottom, because power gets in there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there is enough power to ring. The ring around the button shines then. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether somebody has just pressed the button. */
    public static final BooleanProperty PRESSED = BooleanProperty.create("pressed");

    /** The time between the two notes. */
    public static final int PRESS_TICKS = 10;
    /** Twice as far as most sounds, 32 blocks, so that it can be heard in the whole house. */
    private static final float VOLUME = 2.0F;
    // The second note is four semitones lower, like that of most doorbells.
    private static final float DING_PITCH = 0.63F;
    private static final float DONG_PITCH = 0.5F;

    private static final NodeDescriptor NODE = NodeDescriptor.receiver(Faces.mask(Direction.UP, Direction.DOWN));

    /** The one with a look of its own. */
    public DoorbellBlock(Properties properties) {
        this(null, properties);
    }

    public DoorbellBlock(@Nullable BlockState original, Properties properties) {
        super(original, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false)
                .setValue(PRESSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, PRESSED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    /** It counts all the time and not only while it rings. Otherwise a press could overload the circuit. */
    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.doorbellLoad();
    }

    /**
     * Only the front has a button, so a click on any other side does nothing here and can place a block. Without power, the
     * button still moves, and the player sees why it does not ring.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (hit.getDirection() != state.getValue(FACING)) {
            return InteractionResult.PASS;
        }
        if (state.getValue(PRESSED)) {
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel serverLevel) {
            level.setBlockAndUpdate(pos, state.setValue(PRESSED, true));
            level.scheduleTick(pos, this, PRESS_TICKS);
            level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3F, 1.0F);
            if (state.getValue(POWERED)) {
                playNote(serverLevel, pos, DING_PITCH);
            } else {
                player.sendOverlayMessage(OutletBlock.describeCircuit(PowerNetwork.get(serverLevel), pos));
            }
            level.gameEvent(player, GameEvent.BLOCK_ACTIVATE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** The button comes out again. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PRESSED)) {
            level.setBlockAndUpdate(pos, state.setValue(PRESSED, false));
            if (state.getValue(POWERED)) {
                playNote(level, pos, DONG_PITCH);
            }
            level.gameEvent(null, GameEvent.BLOCK_DEACTIVATE, pos);
        }
    }

    private static void playNote(ServerLevel level, BlockPos pos, float pitch) {
        level.playSound(null, pos, ModSounds.DOORBELL.get(), SoundSource.BLOCKS, VOLUME, pitch);
    }

    /** With the Paintbrush, it becomes a different block, and the game forgets that the button has to come out again. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (state.getValue(PRESSED) && !oldState.is(this)) {
            level.scheduleTick(pos, this, PRESS_TICKS);
        }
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

    /** Corrects the state if something other than the network has changed it, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel && newState.is(this)) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState != correctState(network, pos, newState)) {
                network.tellAgain(pos);
            }
        }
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
        return new PowerNodeBlockEntity(pos, state);
    }
}
