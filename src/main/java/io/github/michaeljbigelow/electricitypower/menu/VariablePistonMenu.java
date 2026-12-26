package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings.Setting;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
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

/** The dialog of the Variable Piston. It has no slots, only one button for each value of each {@link Setting}, and two for the switch. */
public class VariablePistonMenu extends AbstractContainerMenu {
    private static final Setting[] SETTINGS = Setting.values();
    /** More than the biggest value of a setting. */
    private static final int BUTTONS_PER_SETTING = 100;

    public static final int NOT_STICKY_BUTTON = SETTINGS.length * BUTTONS_PER_SETTING;
    public static final int STICKY_BUTTON = NOT_STICKY_BUTTON + 1;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final Map<Setting, DataSlot> values = new EnumMap<>(Setting.class);
    private final DataSlot sticky = addDataSlot(DataSlot.standalone());
    private final DataSlot status = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the settings. */
    public VariablePistonMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public VariablePistonMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.VARIABLE_PISTON.get(), containerId);
        this.access = access;
        for (Setting setting : SETTINGS) {
            values.put(setting, addDataSlot(DataSlot.standalone()));
        }
        show(PistonSettings.DEFAULT);
        readBlock();
    }

    /** The button that gives a setting a value. */
    public static int button(Setting setting, int value) {
        return setting.ordinal() * BUTTONS_PER_SETTING + value;
    }

    public PistonSettings settings() {
        return new PistonSettings(values.get(Setting.DISTANCE).get(), values.get(Setting.OUTWARD).get(),
                values.get(Setting.INWARD).get(), sticky.get() != 0);
    }

    public Status status() {
        return Status.values()[status.get()];
    }

    private void show(PistonSettings settings) {
        values.forEach((setting, slot) -> slot.set(settings.get(setting)));
        sticky.set(settings.sticky() ? 1 : 0);
    }

    /** Somebody else may change the settings while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof VariablePistonBlockEntity piston) {
                show(piston.settings());
                status.set(piston.status(serverLevel).ordinal());
            }
        });
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == NOT_STICKY_BUTTON || buttonId == STICKY_BUTTON) {
            return change(player, settings().withSticky(buttonId == STICKY_BUTTON));
        }
        if (buttonId < 0 || buttonId > STICKY_BUTTON) {
            return false;
        }
        Setting setting = SETTINGS[buttonId / BUTTONS_PER_SETTING];
        int value = buttonId % BUTTONS_PER_SETTING;
        return setting.allows(value) && change(player, settings().with(setting, value));
    }

    private boolean change(Player player, PistonSettings changed) {
        if (changed.equals(settings())) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof VariablePistonBlockEntity piston)) {
                return false;
            }
            piston.setSettings(changed);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, piston.getBlockState()));
            return true;
        }, true);
        if (accepted) {
            show(changed);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.VARIABLE_PISTON.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
