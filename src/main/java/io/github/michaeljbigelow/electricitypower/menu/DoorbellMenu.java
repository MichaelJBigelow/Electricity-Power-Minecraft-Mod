package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.DoorbellChime;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

/** The dialog of the Doorbell. It has no slots, only a button for each {@link DoorbellChime}, in the same order. */
public class DoorbellMenu extends AbstractContainerMenu {
    private static final DoorbellChime[] CHIMES = DoorbellChime.values();
    /** A little farther than a player can click, the same as for other blocks. */
    private static final double EXTRA_RANGE = 4;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final DataSlot chime = addDataSlot(DataSlot.standalone());
    private final DataSlot powered = addDataSlot(DataSlot.standalone());
    private final DataSlot overloaded = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public DoorbellMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public DoorbellMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.DOORBELL.get(), containerId);
        this.access = access;
        readBlock();
    }

    public DoorbellChime chime() {
        return CHIMES[chime.get()];
    }

    /** Whether there is enough power to ring. */
    public boolean isPowered() {
        return powered.get() != 0;
    }

    /** Whether power arrives, but its circuit has too little of it. */
    public boolean isOverloaded() {
        return overloaded.get() != 0;
    }

    /** The power changes while the dialog is open, and somebody else may choose a different chime. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof DoorbellBlockEntity doorbell) {
                chime.set(doorbell.chime().ordinal());
                powered.set(doorbell.getBlockState().getValue(DoorbellBlock.POWERED) ? 1 : 0);
                overloaded.set(level instanceof ServerLevel serverLevel && PowerNetwork.get(serverLevel).isOverloaded(pos) ? 1 : 0);
            }
        });
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= CHIMES.length || buttonId == chime.get()) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof DoorbellBlockEntity doorbell)) {
                return false;
            }
            doorbell.setChime(CHIMES[buttonId]);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, doorbell.getBlockState()));
            return true;
        }, true);
        if (accepted) {
            chime.set(buttonId);
        }
        return accepted;
    }

    /** A painted doorbell is a different block, so this only looks at what kind of block it is. */
    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof DoorbellBlock
                && player.isWithinBlockInteractionRange(pos, EXTRA_RANGE), true);
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
