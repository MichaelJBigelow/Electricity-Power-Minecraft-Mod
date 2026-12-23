package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.VintageTvMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.tv.TvChannels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the channels of a Vintage TV and the time when its video started, and sends both to the players nearby. */
public class VintageTvBlockEntity extends BlockEntity implements MenuProvider {
    private TvChannels channels = TvChannels.DEFAULT;
    /** The game time when the screen came on or went to another channel. All players see the same part of a video. */
    private long startedAt;

    public VintageTvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VINTAGE_TV.get(), pos, state);
    }

    public TvChannels channels() {
        return channels;
    }

    public void setChannels(TvChannels channels) {
        if (channels.equals(this.channels)) {
            return;
        }
        this.channels = channels;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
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
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    /** The dialog with the videos of all channels. */
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new VintageTvMenu(containerId, ContainerLevelAccess.create(player.level(), getBlockPos()), channels);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf data) {
        TvChannels.STREAM_CODEC.encode(data, ((VintageTvMenu) menu).channels());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("channels", TvChannels.CODEC, channels);
        output.putLong("started_at", startedAt);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        channels = input.read("channels", TvChannels.CODEC).orElse(TvChannels.DEFAULT);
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
