package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/** The dialog of a machine: its slots, then the inventory of the player, and how the work is going. */
public abstract class MachineMenu extends SlotMenu {
    /** @param slots the slots of the machine */
    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory, Container container, ContainerData data,
            Slot... slots) {
        super(type, containerId, inventory, container, data, MachineBlockEntity.DATA_COUNT, slots);
    }

    /** @param inventoryY where the inventory of the player begins, for a dialog that is higher than usual */
    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory, int inventoryY, Container container,
            ContainerData data, Slot... slots) {
        super(type, containerId, inventory, inventoryY, container, data, MachineBlockEntity.DATA_COUNT, slots);
    }

    /** How much of the work is done, from 0 to 1. */
    public float progress() {
        return (float) data.get(MachineBlockEntity.DATA_PROGRESS) / MachineBlockEntity.PROGRESS_DONE;
    }

    public boolean isPowered() {
        return data.get(MachineBlockEntity.DATA_POWERED) != 0;
    }

    /** Whether the machine has no power because its circuit has too little of it. */
    public boolean isOverloaded() {
        return data.get(MachineBlockEntity.DATA_OVERLOADED) != 0;
    }

    /** Whether there is something to do. The machine pauses if it is not {@linkplain #isPowered powered}. */
    public boolean isOn() {
        return data.get(MachineBlockEntity.DATA_ON) != 0;
    }
}
