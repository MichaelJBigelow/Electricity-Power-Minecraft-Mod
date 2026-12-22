package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.MachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.WashingMachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the washing machine, with a button that starts it. */
public class WashingMachineMenu extends MachineMenu {
    public static final int START_BUTTON = 0;

    /** On the client. The game copies the contents of the machine from the server. */
    public WashingMachineMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(WashingMachineBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
    }

    public WashingMachineMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.WASHING_MACHINE.get(), containerId, inventory, container, data,
                new Slot(container, WashingMachineBlockEntity.ARMOR_SLOT, 20, 28, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return WashingMachineBlockEntity.accepts(WashingMachineBlockEntity.ARMOR_SLOT, stack);
                    }
                }.setBackground(Identifier.withDefaultNamespace("container/slot/chestplate")),
                new Slot(container, WashingMachineBlockEntity.DETERGENT_SLOT, 44, 28, Slot.Section.SECOND_INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return WashingMachineBlockEntity.accepts(WashingMachineBlockEntity.DETERGENT_SLOT, stack);
                    }
                }.setBackground(ElectricityPower.id("container/slot/detergent")));
    }

    /** Whether the start button can be pressed. */
    public boolean canStart() {
        return isPowered() && !isOn() && WashingMachineBlockEntity.canWash(
                container.getItem(WashingMachineBlockEntity.ARMOR_SLOT), container.getItem(WashingMachineBlockEntity.DETERGENT_SLOT));
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        return buttonId == START_BUTTON && container instanceof WashingMachineBlockEntity machine && machine.start();
    }
}
