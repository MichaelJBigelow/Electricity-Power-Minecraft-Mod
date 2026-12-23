package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.tv.TvChannels;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

/** The dialog with the channels of a Vintage TV. It has no slots. The client sends all channels at once when they are saved. */
public class VintageTvMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private final TvChannels channels;

    /** On the client, which gets the channels from the server together with the dialog. */
    public VintageTvMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, ContainerLevelAccess.NULL, TvChannels.STREAM_CODEC.decode(data));
    }

    public VintageTvMenu(int containerId, ContainerLevelAccess access, TvChannels channels) {
        super(ModMenuTypes.VINTAGE_TV.get(), containerId);
        this.access = access;
        this.channels = channels;
    }

    /** The channels at the moment when the dialog was opened. */
    public TvChannels channels() {
        return channels;
    }

    public void save(Player player, TvChannels newChannels) {
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof VintageTvBlockEntity tv) {
                tv.setChannels(newChannels);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, tv.getBlockState()));
            }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.VINTAGE_TV.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
