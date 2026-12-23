package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The dialog of the Automatic Timer. It has no slots, only one button for each quarter of an hour at which it can turn on, and as
 * many to turn off.
 */
public class AutomaticTimerMenu extends AbstractContainerMenu {
    private static final int ON_BUTTONS = 0;
    private static final int OFF_BUTTONS = ON_BUTTONS + TimerSchedule.STEPS;
    private static final int BUTTONS = OFF_BUTTONS + TimerSchedule.STEPS;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final DataSlot on = addDataSlot(DataSlot.standalone());
    private final DataSlot off = addDataSlot(DataSlot.standalone());
    private final DataSlot minuteOfDay = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the times. */
    public AutomaticTimerMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public AutomaticTimerMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.AUTOMATIC_TIMER.get(), containerId);
        this.access = access;
        show(TimerSchedule.DEFAULT);
        readBlock();
    }

    public static int onButton(int step) {
        return ON_BUTTONS + Math.floorMod(step, TimerSchedule.STEPS);
    }

    public static int offButton(int step) {
        return OFF_BUTTONS + Math.floorMod(step, TimerSchedule.STEPS);
    }

    public TimerSchedule schedule() {
        return new TimerSchedule(on.get(), off.get());
    }

    /** The time in the world right now. */
    public int minuteOfDay() {
        return minuteOfDay.get();
    }

    private void show(TimerSchedule schedule) {
        on.set(schedule.on());
        off.set(schedule.off());
    }

    /** Somebody else may change the times while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            minuteOfDay.set(AutomaticTimerBlock.minuteOfDay(level));
            if (level.getBlockEntity(pos) instanceof AutomaticTimerBlockEntity timer) {
                show(timer.schedule());
            }
        });
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= BUTTONS) {
            return false;
        }
        TimerSchedule old = schedule();
        TimerSchedule changed = buttonId < OFF_BUTTONS
                ? new TimerSchedule(buttonId - ON_BUTTONS, old.off()) : new TimerSchedule(old.on(), buttonId - OFF_BUTTONS);
        if (changed.equals(old)) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof AutomaticTimerBlockEntity timer)) {
                return false;
            }
            timer.setSchedule(changed);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, timer.getBlockState()));
            return true;
        }, true);
        if (accepted) {
            show(changed);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.AUTOMATIC_TIMER.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
