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

/** The dialog of the charging station: the slot for the tool, and the dust bin that the Robotic Vacuum fills. */
public class ChargingStationMenu extends MachineMenu {
    private static final int LEFT = 8;
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 9;
    /** They have to be the same in the texture. */
    private static final int DUST_Y = 84;
    /** How much higher the dialog is than the one of another machine. */
    public static final int EXTRA_HEIGHT = 68;

    /** On the client. The game copies the contents of the station from the server. */
    public ChargingStationMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(ChargingStationBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.DATA_COUNT));
    }

    public ChargingStationMenu(int containerId, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.CHARGING_STATION.get(), containerId, inventory, INVENTORY_Y + EXTRA_HEIGHT, container, data,
                slots(container));
    }

    private static Slot[] slots(Container container) {
        Slot[] slots = new Slot[ChargingStationBlockEntity.SLOTS];
        slots[ChargingStationBlockEntity.TOOL_SLOT] =
                new Slot(container, ChargingStationBlockEntity.TOOL_SLOT, 80, 28, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return ChargingStationBlockEntity.accepts(stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                };
        for (int i = 0; i < ChargingStationBlockEntity.DUST_SLOTS; i++) {
            int slot = ChargingStationBlockEntity.FIRST_DUST_SLOT + i;
            slots[slot] = new Slot(container, slot, LEFT + i % COLUMNS * SLOT_SIZE, DUST_Y + i / COLUMNS * SLOT_SIZE,
                    Slot.Section.CONTAINER) {
                /** Only a vacuum puts something in. */
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            };
        }
        return slots;
    }

    /** A shift-click would also add to the stacks in the dust bin. */
    @Override
    protected int fillableSlots() {
        return ChargingStationBlockEntity.FIRST_DUST_SLOT;
    }

    public boolean hasTool() {
        return !container.getItem(ChargingStationBlockEntity.TOOL_SLOT).isEmpty();
    }
}
