package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the time when a TV or a radio started to play, and sends it to the players nearby. */
public abstract class ChannelMachineBlockEntity extends BlockEntity {
    /** The game time when it came on or went to another channel. All players see and hear the same part. */
    private long startedAt;

    protected ChannelMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public long startedAt() {
        return startedAt;
    }

    /** Players who come later do not start at the beginning, but with the same part as everybody else. */
    public double secondsSinceStart() {
        return level == null ? 0 : Math.max(0, level.getGameTime() - startedAt) / (double) SharedConstants.TICKS_PER_SECOND;
    }

    /** The game sends the time to the players nearby together with the new state. */
    @Override
    public void setBlockState(BlockState state) {
        BlockState old = getBlockState();
        super.setBlockState(state);
        if (level != null && !level.isClientSide() && (ChannelMachineBlock.isRunning(state) != ChannelMachineBlock.isRunning(old)
                || !state.getValue(ChannelMachineBlock.CHANNEL).equals(old.getValue(ChannelMachineBlock.CHANNEL)))) {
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
