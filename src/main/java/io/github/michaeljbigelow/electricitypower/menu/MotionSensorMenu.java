package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

/** The dialog of the Motion Sensor. It has no slots, only one button for each value of each {@link Setting}. */
public class MotionSensorMenu extends AbstractContainerMenu {
    private static final Setting[] SETTINGS = Setting.values();
    /** More than the biggest value of a setting. */
    private static final int BUTTONS_PER_SETTING = 100;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final Map<Setting, DataSlot> values = new EnumMap<>(Setting.class);
    private final DataSlot status = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the settings. */
    public MotionSensorMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public MotionSensorMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.MOTION_SENSOR.get(), containerId);
        this.access = access;
        for (Setting setting : SETTINGS) {
            values.put(setting, addDataSlot(DataSlot.standalone()));
        }
        show(SensorSettings.DEFAULT);
        readBlock();
    }

    /** The button that gives a setting a value. */
    public static int button(Setting setting, int value) {
        return setting.ordinal() * BUTTONS_PER_SETTING + value;
    }

    public SensorSettings settings() {
        return new SensorSettings(values.get(Setting.TIME).get(), values.get(Setting.FORWARD).get(),
                values.get(Setting.UP).get(), values.get(Setting.DOWN).get());
    }

    public Status status() {
        return Status.values()[status.get()];
    }

    private void show(SensorSettings settings) {
        values.forEach((setting, slot) -> slot.set(settings.get(setting)));
    }

    /** Somebody else may change the settings while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof MotionSensorBlockEntity sensor) {
                show(sensor.settings());
                status.set(sensor.status(serverLevel).ordinal());
            }
        });
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= SETTINGS.length * BUTTONS_PER_SETTING) {
            return false;
        }
        Setting setting = SETTINGS[buttonId / BUTTONS_PER_SETTING];
        int value = buttonId % BUTTONS_PER_SETTING;
        SensorSettings old = settings();
        if (!setting.allows(value) || old.get(setting) == value) {
            return false;
        }
        SensorSettings changed = old.with(setting, value);
        boolean accepted = access.evaluate((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof MotionSensorBlockEntity sensor)) {
                return false;
            }
            sensor.setSettings(changed);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, sensor.getBlockState()));
            return true;
        }, true);
        if (accepted) {
            show(changed);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.MOTION_SENSOR.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
