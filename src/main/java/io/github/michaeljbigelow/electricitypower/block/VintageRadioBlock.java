package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.client.RadioPlayers;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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

/** A radio that plays a {@link RadioProgram} on every channel. */
public class VintageRadioBlock extends ChannelMachineBlock {
    /** Only the dial shines. */
    public static final int LIGHT = 4;

    /** The cabinet stands at the back of the block, where the outlet is. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(1, 0, 5, 15, 16, 16));

    public VintageRadioBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.vintageRadioLoad() : 0;
    }

    /** The radio has no screen, so the message also has the title. */
    @Override
    protected Component describeChannel(int channel) {
        return Component.translatable(getDescriptionId() + CHANNEL_SUFFIX, channel,
                Component.translatable(RadioProgram.onChannel(channel).titleKey()));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VintageRadioBlockEntity(pos, state);
    }

    /** What can be heard at the moment, or null if the radio is silent. */
    public static @Nullable RadioProgram playing(BlockState state) {
        return isRunning(state) ? RadioProgram.onChannel(state.getValue(CHANNEL)) : null;
    }

    /** Nothing happens in the radio on the server. The client plays the sound. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (!level.isClientSide() || playing(state) == null) {
            return null;
        }
        // A server never gets here, so it never loads the class RadioPlayers, which only exists on the client.
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof VintageRadioBlockEntity radio) {
                RadioPlayers.play(radio);
            }
        };
    }
}
