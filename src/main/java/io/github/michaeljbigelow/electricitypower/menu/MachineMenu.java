package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of a machine: its slots, then the inventory of the player, and how the work is going. */
public abstract class MachineMenu extends AbstractContainerMenu {
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 84;

    protected final Container container;
    private final ContainerData data;
    private final int machineSlots;

    /** @param slots the slots of the machine */
    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data,
            Slot... slots) {
        super(type, containerId);
        checkContainerDataCount(data, MachineBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        machineSlots = slots.length;
        for (Slot slot : slots) {
            addSlot(slot);
        }
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlots(data);
    }

    /** How much of the work is done, from 0 to 1. */
    public float progress() {
        return (float) data.get(MachineBlockEntity.DATA_PROGRESS) / MachineBlockEntity.PROGRESS_DONE;
    }

    public boolean isPowered() {
        return data.get(MachineBlockEntity.DATA_POWERED) != 0;
    }

    /** Whether there is something to do. The machine pauses if it is not {@linkplain #isPowered powered}. */
    public boolean isOn() {
        return data.get(MachineBlockEntity.DATA_ON) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /** Shift-click: from the machine to the player, and from the player to the first slot that takes the item. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = slotIndex < machineSlots ? moveItemStackTo(stack, machineSlots, slots.size(), true)
                : moveItemStackTo(stack, 0, machineSlots, false);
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
