package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Something with channels that is plugged in at the back: the TV and the radio. A right-click goes to the next channel, and
 * after the last one it is off. The {@link ChannelMachineBlockEntity} knows since when the channel is on.
 */
public abstract class ChannelMachineBlock extends FacingMachineBlock {
    public static final int CHANNELS = 10;
    /** The channel that is on, or that comes on when somebody turns it on. */
    public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 1, CHANNELS);

    // The messages. Each of them comes after the id of the block.
    public static final String CHANNEL_SUFFIX = ".channel";
    public static final String OFF_SUFFIX = ".off";
    public static final String NO_POWER_SUFFIX = ".no_power";
    public static final String OVERLOADED_SUFFIX = ".overloaded";

    protected ChannelMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CHANNEL, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHANNEL);
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            turnKnob(state, serverLevel, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    private void turnKnob(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        // Nobody would notice another channel while something else is on, so it only turns off.
        BlockState next = isRunning(state) && describeOtherSource(level, pos) != null ? state.setValue(ON, false) : next(state);
        level.setBlockAndUpdate(pos, next);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, next.getValue(ON) ? 0.8F : 0.6F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
        player.sendOverlayMessage(describe(next, level, pos));
    }

    /**
     * The state after a right-click: from off to all channels one after the other, and then off again. Without power, nobody
     * notices the channels, so it only turns on and off.
     */
    public static BlockState next(BlockState state) {
        if (!state.getValue(ON)) {
            return state.setValue(ON, true);
        }
        if (!state.getValue(POWERED)) {
            return state.setValue(ON, false);
        }
        int channel = state.getValue(CHANNEL);
        return channel < CHANNELS ? state.setValue(CHANNEL, channel + 1) : state.setValue(ON, false).setValue(CHANNEL, 1);
    }

    private Component describe(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.getValue(ON)) {
            return Component.translatable(getDescriptionId() + OFF_SUFFIX);
        }
        if (!state.getValue(POWERED)) {
            return Component.translatable(getDescriptionId()
                    + (isOverloaded(state, level, pos) ? OVERLOADED_SUFFIX : NO_POWER_SUFFIX));
        }
        Component otherSource = describeOtherSource(level, pos);
        return otherSource != null ? otherSource : describeChannel(state.getValue(CHANNEL));
    }

    /** What the player reads if something else than the channel is on, or null if nothing is. */
    protected @Nullable Component describeOtherSource(ServerLevel level, BlockPos pos) {
        return null;
    }

    /** What the player reads after changing the channel. */
    protected Component describeChannel(int channel) {
        return Component.translatable(getDescriptionId() + CHANNEL_SUFFIX, channel);
    }
}
