package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.client.TvPlayers;
import io.github.michaeljbigelow.electricitypower.tv.TvProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A TV. A channel with a {@link TvVideo} plays it. All other channels only show static and their number. While a {@link VcrBlock}
 * at one of the {@link #vcrSides} plays a tape, the TV shows the tape instead of its channel.
 */
public class VintageTvBlock extends ChannelMachineBlock {
    /** The screen shines, but not enough to light up a room. */
    public static final int LIGHT = 7;
    /** The message about the tape, after the id of the block. */
    public static final String TAPE_SUFFIX = ".tape";

    /** The cabinet and its four legs. It is the same for every front. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 3, 0, 16, 16, 16), Block.box(1, 0, 1, 4, 3, 4),
            Block.box(12, 0, 1, 15, 3, 4), Block.box(1, 0, 12, 4, 3, 15), Block.box(12, 0, 12, 15, 3, 15));

    public VintageTvBlock(Properties properties) {
        super(properties);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VintageTvBlockEntity(pos, state);
    }

    /** Where a VCR has to be: on top of the TV, or on its left or right. If there are several, the first one counts. */
    public static List<Direction> vcrSides(BlockState state) {
        Direction facing = state.getValue(FACING);
        return List.of(Direction.UP, facing.getClockWise(), facing.getCounterClockWise());
    }

    @Override
    protected @Nullable Component describeOtherSource(ServerLevel level, BlockPos pos) {
        TvProgram tape = level.getBlockEntity(pos) instanceof VintageTvBlockEntity tv ? tv.tape() : null;
        return tape == null ? null
                : Component.translatable(getDescriptionId() + TAPE_SUFFIX, Component.translatable(tape.video().titleKey()));
    }

    /** Nothing happens in the TV on the server. The client plays the video, also while nobody looks at the screen. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!level.isClientSide() || !isRunning(state)) {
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
