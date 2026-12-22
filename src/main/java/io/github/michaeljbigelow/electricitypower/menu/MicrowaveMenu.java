package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MicrowaveBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the microwave oven. */
public class MicrowaveMenu extends MachineMenu {
    /** On the client. The game copies the contents of the oven from the server. */
    public MicrowaveMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(MicrowaveBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
    }

    public MicrowaveMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.MICROWAVE.get(), containerId, inventory, container, data,
                new Slot(container, MicrowaveBlockEntity.INPUT_SLOT, 44, 28, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return MicrowaveBlockEntity.accepts(inventory.player.level().recipeAccess(), stack);
                    }
                },
                new Slot(container, MicrowaveBlockEntity.RESULT_SLOT, 116, 28, Slot.Section.RESULT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
    }
}
