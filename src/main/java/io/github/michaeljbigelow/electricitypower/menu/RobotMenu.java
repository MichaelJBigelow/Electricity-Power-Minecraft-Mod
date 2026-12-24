package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.robot.RobotSettings;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of a robot. It has one button for each mode, and one for each quarter of an hour at which the robot can start and
 * stop. The slots of the bin are on a second page.
 */
public abstract class RobotMenu extends AbstractContainerMenu {
    private static final int START_BUTTONS = RobotMode.values().length;
    private static final int STOP_BUTTONS = START_BUTTONS + TimerSchedule.STEPS;
    /** A robot can have more buttons after these. */
    protected static final int BUTTONS = STOP_BUTTONS + TimerSchedule.STEPS;
    /** A little farther than a player can click, the same as for a block. */
    private static final double EXTRA_RANGE = 4;

    private static final int LEFT = 8;
    private static final int SLOT_SIZE = 18;
    private static final int COLUMNS = 9;
    /** They have to be the same in the texture. */
    private static final int BIN_Y = 34;
    private static final int INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;

    /** What the dialog shows. */
    public enum Page {
        SETTINGS, BIN,
        /** Only a Robot Lawnmower has it. */
        PLANTS
    }

    /** Only the server knows it. */
    private final @Nullable Robot robot;
    // The server copies these to the client.
    private final DataSlot mode = addDataSlot(DataSlot.standalone());
    private final DataSlot starts = addDataSlot(DataSlot.standalone());
    private final DataSlot stops = addDataSlot(DataSlot.standalone());
    private final DataSlot minuteOfDay = addDataSlot(DataSlot.standalone());
    private final DataSlot charge = addDataSlot(DataSlot.standalone());
    private final DataSlot status = addDataSlot(DataSlot.standalone());

    /** Only the client has pages. For the server, the slots are always there. */
    private Page page = Page.BIN;

    /**
     * @param extraHeight how much higher the dialog is than the usual one
     * @param robot null on the client
     */
    protected RobotMenu(MenuType<?> type, int containerId, Inventory inventory, Container bin, int extraHeight,
            @Nullable Robot robot) {
        super(type, containerId);
        this.robot = robot;
        for (int i = 0; i < Robot.BIN_SIZE; i++) {
            addSlot(new PageSlot(bin, i, LEFT + i * SLOT_SIZE, BIN_Y, Slot.Section.CONTAINER) {
                /** Only the robot puts something in. */
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 3 * COLUMNS; i++) {
            addSlot(new PageSlot(inventory, COLUMNS + i, LEFT + i % COLUMNS * SLOT_SIZE,
                    INVENTORY_Y + extraHeight + i / COLUMNS * SLOT_SIZE, Slot.Section.INVENTORY));
        }
        for (int i = 0; i < COLUMNS; i++) {
            addSlot(new PageSlot(inventory, i, LEFT + i * SLOT_SIZE, HOTBAR_Y + extraHeight, Slot.Section.HOTBAR));
        }
        show(RobotSettings.DEFAULT);
        readRobot();
    }

    public Page page() {
        return page;
    }

    public void setPage(Page page) {
        this.page = page;
    }

    public static int modeButton(RobotMode mode) {
        return mode.ordinal();
    }

    public static int startButton(int step) {
        return START_BUTTONS + Math.floorMod(step, TimerSchedule.STEPS);
    }

    public static int stopButton(int step) {
        return STOP_BUTTONS + Math.floorMod(step, TimerSchedule.STEPS);
    }

    public RobotSettings settings() {
        return new RobotSettings(RobotMode.byId(mode.get()), new TimerSchedule(starts.get(), stops.get()));
    }

    /** The time in the world right now. */
    public int minuteOfDay() {
        return minuteOfDay.get();
    }

    /** The charge of the battery in percent. */
    public int charge() {
        return charge.get();
    }

    public RobotStatus status() {
        return RobotStatus.byId(status.get());
    }

    private void show(RobotSettings settings) {
        mode.set(settings.mode().ordinal());
        starts.set(settings.schedule().on());
        stops.set(settings.schedule().off());
    }

    /** The robot goes on working while the dialog is open, and somebody else may change its settings. */
    @Override
    public void broadcastChanges() {
        readRobot();
        super.broadcastChanges();
    }

    private void readRobot() {
        if (robot != null) {
            show(robot.settings());
            minuteOfDay.set(AutomaticTimerBlock.minuteOfDay(robot.level()));
            charge.set(Math.round(robot.battery().level() * 100));
            status.set(robot.status().ordinal());
        }
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= BUTTONS) {
            return false;
        }
        RobotSettings old = settings();
        RobotSettings changed;
        if (buttonId < START_BUTTONS) {
            changed = old.withMode(RobotMode.byId(buttonId));
        } else if (buttonId < STOP_BUTTONS) {
            changed = old.withSchedule(new TimerSchedule(buttonId - START_BUTTONS, old.schedule().off()));
        } else {
            changed = old.withSchedule(new TimerSchedule(old.schedule().on(), buttonId - STOP_BUTTONS));
        }
        if (changed.equals(old)) {
            return false;
        }
        if (robot != null) {
            robot.setSettings(changed);
        }
        show(changed);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return robot == null || robot.isAlive() && player.isWithinEntityInteractionRange(robot, EXTRA_RANGE);
    }

    /** Moves something from the bin to the inventory. There is no way back. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (slotIndex >= Robot.BIN_SIZE || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, Robot.BIN_SIZE, slots.size(), true)) {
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
            return page == Page.BIN;
        }
    }
}
