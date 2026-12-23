package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.client.TvPlayers;
import io.github.michaeljbigelow.electricitypower.tv.TvChannels;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A TV that is plugged in at the back. A right-click goes to the next channel, and after the last one the TV is off. Sneak and
 * right-click opens the dialog with the videos of the channels.
 *
 * <p>A channel with a {@link TvVideo} plays it. There is no player for videos from YouTube yet, so all other channels only show
 * static and their number.
 */
public class VintageTvBlock extends FacingMachineBlock {
    /** The channel that is on, or that comes on when somebody turns on the TV. */
    public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 1, TvChannels.COUNT);
    /** The screen shines, but not enough to light up a room. */
    public static final int LIGHT = 7;

    public static final String CHANNEL_KEY = "block.electricitypower.vintage_tv.channel";
    public static final String OFF_KEY = "block.electricitypower.vintage_tv.off";
    public static final String NO_POWER_KEY = "block.electricitypower.vintage_tv.no_power";
    public static final String OVERLOADED_KEY = "block.electricitypower.vintage_tv.overloaded";

    /** The cabinet and its four legs. It is the same for every front. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 3, 0, 16, 16, 16), Block.box(1, 0, 1, 4, 3, 4),
            Block.box(12, 0, 1, 15, 3, 4), Block.box(1, 0, 12, 4, 3, 15), Block.box(12, 0, 12, 15, 3, 15));

    public VintageTvBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CHANNEL, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHANNEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.vintageTvLoad() : 0;
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (player.isSecondaryUseActive()) {
            return super.useWithoutItem(state, level, pos, player, hitResult);
        }
        if (level instanceof ServerLevel serverLevel) {
            turnKnob(state, serverLevel, pos, player);
        }
        return InteractionResult.SUCCESS;
    }

    private void turnKnob(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        BlockState next = next(state);
        level.setBlockAndUpdate(pos, next);
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, next.getValue(ON) ? 0.8F : 0.6F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
        player.sendOverlayMessage(describe(next, level, pos));
    }

    /**
     * The state after a right-click: from off to all channels one after the other, and then off again. Without power, nobody
     * sees the channels, so the TV only turns on and off.
     */
    public static BlockState next(BlockState state) {
        if (!state.getValue(ON)) {
            return state.setValue(ON, true);
        }
        if (!state.getValue(POWERED)) {
            return state.setValue(ON, false);
        }
        int channel = state.getValue(CHANNEL);
        return channel < TvChannels.COUNT ? state.setValue(CHANNEL, channel + 1) : state.setValue(ON, false).setValue(CHANNEL, 1);
    }

    private Component describe(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.getValue(ON)) {
            return Component.translatable(OFF_KEY);
        }
        if (!state.getValue(POWERED)) {
            return Component.translatable(isOverloaded(state, level, pos) ? OVERLOADED_KEY : NO_POWER_KEY);
        }
        return Component.translatable(CHANNEL_KEY, state.getValue(CHANNEL));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VintageTvBlockEntity(pos, state);
    }

    /** The video that somebody in front of the TV sees at the moment, or null if there is none. */
    public static @Nullable TvVideo playing(BlockState state) {
        return isRunning(state) ? TvVideo.onChannel(state.getValue(CHANNEL)) : null;
    }

    /** Nothing happens in the TV on the server. The client plays the video, also while nobody looks at the screen. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!level.isClientSide() || playing(state) == null) {
            return null;
        }
        // A server never gets here, so it never loads the class TvPlayers, which only exists on the client.
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof VintageTvBlockEntity tv) {
                TvPlayers.play(tv);
            }
        };
    }
}
