package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the coal generator: a slot for the fuel, how long the burning piece lasts, and the power it makes. */
public class CoalGeneratorMenu extends SlotMenu {
    /** On the client. The game copies the fuel from the server. */
    public CoalGeneratorMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(CoalGeneratorBlockEntity.SLOTS),
                new SimpleContainerData(CoalGeneratorBlockEntity.DATA_COUNT));
    }

    public CoalGeneratorMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.COAL_GENERATOR.get(), containerId, inventory, container, data, CoalGeneratorBlockEntity.DATA_COUNT,
                new Slot(container, CoalGeneratorBlockEntity.FUEL_SLOT, 26, 46, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return CoalGeneratorBlockEntity.isFuel(stack);
                    }
                });
    }

    /** How many seconds the piece that is burning still lasts, rounded up. 0 if nothing burns. */
    public int secondsLeft() {
        return data.get(CoalGeneratorBlockEntity.DATA_SECONDS_LEFT);
    }

    public boolean isBurning() {
        return secondsLeft() > 0;
    }

    /** How much of the piece that is burning is left, from 0 to 1. */
    public float fuelLeft() {
        return (float) data.get(CoalGeneratorBlockEntity.DATA_FUEL_LEFT) / CoalGeneratorBlockEntity.FULL_PIECE;
    }

    /** The watts that the generator makes right now. */
    public int output() {
        return data.get(CoalGeneratorBlockEntity.DATA_OUTPUT_HIGH) << CoalGeneratorBlockEntity.OUTPUT_LOW_BITS
                | data.get(CoalGeneratorBlockEntity.DATA_OUTPUT_LOW);
    }
}
