package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The dialog of the Robotic Vacuum. It has the buttons of the other robots, and the slots of the dust bin on a second page. */
public class RoboticVacuumMenu extends RobotMenu {
    private static final int LEFT = 8;
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 9;
    /** They have to be the same in the texture. */
    private static final int BIN_Y = 34;
    private static final int INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;

    /** Only the client has pages. For the server, the slots are always there. */
    private boolean binPage = true;

    /** On the client. */
    public RoboticVacuumMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(RoboticVacuum.BIN_SIZE), null);
    }

    public RoboticVacuumMenu(int containerId, Inventory inventory, Container bin, @Nullable RoboticVacuum vacuum) {
        super(ModMenuTypes.ROBOTIC_VACUUM.get(), containerId, vacuum);
        for (int i = 0; i < RoboticVacuum.BIN_SIZE; i++) {
            addSlot(new PageSlot(bin, i, LEFT + i * SLOT_SIZE, BIN_Y, Slot.Section.CONTAINER) {
                /** Only the vacuum puts something in. */
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 3 * COLUMNS; i++) {
            addSlot(new PageSlot(inventory, COLUMNS + i, LEFT + i % COLUMNS * SLOT_SIZE, INVENTORY_Y + i / COLUMNS * SLOT_SIZE,
                    Slot.Section.INVENTORY));
        }
        for (int i = 0; i < COLUMNS; i++) {
            addSlot(new PageSlot(inventory, i, LEFT + i * SLOT_SIZE, HOTBAR_Y, Slot.Section.HOTBAR));
        }
    }

    /** Whether the client shows the slots, and not the settings. */
    public boolean isBinPage() {
        return binPage;
    }

    public void setBinPage(boolean binPage) {
        this.binPage = binPage;
    }

    /** Moves something from the bin to the inventory. There is no way back. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (slotIndex >= RoboticVacuum.BIN_SIZE || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, RoboticVacuum.BIN_SIZE, slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private class PageSlot extends Slot {
        PageSlot(Container container, int index, int x, int y, Slot.Section section) {
            super(container, index, x, y, section);
        }

        @Override
        public boolean isActive() {
            return binPage;
        }
    }
}
