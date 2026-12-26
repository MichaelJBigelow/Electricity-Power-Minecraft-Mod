package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the Printer: one slot for empty maps. */
public class PrinterMenu extends MachineMenu {
    /** On the client. The game copies the contents of the Printer from the server. */
    public PrinterMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(PrinterBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
    }

    public PrinterMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.PRINTER.get(), containerId, inventory, container, data,
                new Slot(container, PrinterBlockEntity.PAPER_SLOT, 80, 22, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return PrinterBlockEntity.isPaper(stack);
                    }
                }.setBackground(ElectricityPower.id("container/slot/map")));
    }

    public boolean hasPaper() {
        return slots.get(PrinterBlockEntity.PAPER_SLOT).hasItem();
    }
}
