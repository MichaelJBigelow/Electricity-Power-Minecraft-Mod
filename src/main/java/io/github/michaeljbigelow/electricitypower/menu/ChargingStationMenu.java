package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the charging station, with a single slot. */
public class ChargingStationMenu extends MachineMenu {
    /** On the client. The game copies the contents of the station from the server. */
    public ChargingStationMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(ChargingStationBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
    }

    public ChargingStationMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.CHARGING_STATION.get(), containerId, inventory, container, data,
                new Slot(container, 0, 80, 28, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return ChargingStationBlockEntity.accepts(stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
    }

    public boolean hasTool() {
        return !container.getItem(0).isEmpty();
    }
}
