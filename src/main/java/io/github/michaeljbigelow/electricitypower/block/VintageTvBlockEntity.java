package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.tv.TvProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class VintageTvBlockEntity extends ChannelMachineBlockEntity {
    public VintageTvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VINTAGE_TV.get(), pos, state);
    }

    /** What somebody in front of the TV sees at the moment, or null if it is off or only shows static. */
    public @Nullable TvProgram program() {
        if (!MachineBlock.isRunning(getBlockState())) {
            return null;
        }
        TvProgram tape = tape();
        if (tape != null) {
            return tape;
        }
        TvVideo video = TvVideo.onChannel(getBlockState().getValue(ChannelMachineBlock.CHANNEL));
        return video == null ? null : new TvProgram(video, this);
    }

    /** What a VCR next to the TV plays, whether the TV is on or not. Null if there is no such VCR. */
    public @Nullable TvProgram tape() {
        if (level == null) {
            return null;
        }
        for (Direction side : VintageTvBlock.vcrSides(getBlockState())) {
            if (level.getBlockEntity(getBlockPos().relative(side)) instanceof VcrBlockEntity vcr) {
                TvVideo video = vcr.playing();
                if (video != null) {
                    return new TvProgram(video, vcr);
                }
            }
        }
        return null;
    }
}
