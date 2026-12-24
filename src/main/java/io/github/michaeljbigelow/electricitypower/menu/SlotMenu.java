package io.github.michaeljbigelow.electricitypower.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of a block that holds items: the slots of the block, then the inventory of the player. */
public abstract class SlotMenu extends AbstractContainerMenu {
    private static final int INVENTORY_X = 8;
    /** In a dialog of the usual height. */
    protected static final int INVENTORY_Y = 84;

    protected final Container container;
    protected final ContainerData data;
    private final int blockSlots;

    /**
     * @param data the numbers that the dialog shows
     * @param dataCount how many of them there have to be
     * @param slots the slots of the block
     */
    protected SlotMenu(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data,
            int dataCount, Slot... slots) {
        this(type, containerId, inventory, INVENTORY_Y, container, data, dataCount, slots);
    }

    /** @param inventoryY where the inventory of the player begins, for a dialog that is higher than usual */
    protected SlotMenu(MenuType<?> type, int containerId, Inventory inventory, int inventoryY, Container container,
            ContainerData data, int dataCount, Slot... slots) {
        super(type, containerId);
        checkContainerDataCount(data, dataCount);
        this.container = container;
        this.data = data;
        blockSlots = slots.length;
        for (Slot slot : slots) {
            addSlot(slot);
        }
        addStandardInventorySlots(inventory, INVENTORY_X, inventoryY);
        addDataSlots(data);
    }

    /** How many slots of the block a shift-click can fill. The other ones have to come after them. */
    protected int fillableSlots() {
        return blockSlots;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /** Shift-click: from the block to the player, and from the player to the first slot that takes the item. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = slotIndex < blockSlots ? moveItemStackTo(stack, blockSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, fillableSlots(), false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }
}
