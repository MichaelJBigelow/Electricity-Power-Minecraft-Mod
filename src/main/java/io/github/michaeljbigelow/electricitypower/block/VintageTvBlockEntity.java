package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the time when the video of a Vintage TV started, and sends it to the players nearby. */
public class VintageTvBlockEntity extends BlockEntity {
    /** The game time when the screen came on or went to another channel. All players see the same part of a video. */
    private long startedAt;

    public VintageTvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VINTAGE_TV.get(), pos, state);
    }

    public long startedAt() {
        return startedAt;
    }

    /** The game sends the time to the players nearby together with the new state. */
    @Override
    public void setBlockState(BlockState state) {
        BlockState old = getBlockState();
        super.setBlockState(state);
        if (level != null && !level.isClientSide() && (VintageTvBlock.isRunning(state) != VintageTvBlock.isRunning(old)
                || !state.getValue(VintageTvBlock.CHANNEL).equals(old.getValue(VintageTvBlock.CHANNEL)))) {
            startedAt = level.getGameTime();
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("started_at", startedAt);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        startedAt = input.getLongOr("started_at", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
