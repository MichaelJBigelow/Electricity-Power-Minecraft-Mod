package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.robot.RobotSettings;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of a robot. It has one button for each mode, and one for each quarter of an hour at which the robot can start and
 * stop.
 */
public class RobotMenu extends AbstractContainerMenu {
    private static final int START_BUTTONS = RobotMode.values().length;
    private static final int STOP_BUTTONS = START_BUTTONS + TimerSchedule.STEPS;
    private static final int BUTTONS = STOP_BUTTONS + TimerSchedule.STEPS;
    /** A little farther than a player can click, the same as for a block. */
    private static final double EXTRA_RANGE = 4;

    /** Only the server knows it. */
    private final @Nullable Robot robot;
    // The server copies these to the client.
    private final DataSlot mode = addDataSlot(DataSlot.standalone());
    private final DataSlot starts = addDataSlot(DataSlot.standalone());
    private final DataSlot stops = addDataSlot(DataSlot.standalone());
    private final DataSlot minuteOfDay = addDataSlot(DataSlot.standalone());
    private final DataSlot charge = addDataSlot(DataSlot.standalone());
    private final DataSlot status = addDataSlot(DataSlot.standalone());

    /** For a Robot Lawnmower, on the client. */
    public RobotMenu(int containerId, Inventory inventory) {
        this(containerId, (Robot) null);
    }

    /** For a Robot Lawnmower. */
    public RobotMenu(int containerId, @Nullable Robot robot) {
        this(ModMenuTypes.ROBOT_LAWNMOWER.get(), containerId, robot);
    }

    /** @param robot null on the client */
    protected RobotMenu(MenuType<?> type, int containerId, @Nullable Robot robot) {
        super(type, containerId);
        this.robot = robot;
        show(RobotSettings.DEFAULT);
        readRobot();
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

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
