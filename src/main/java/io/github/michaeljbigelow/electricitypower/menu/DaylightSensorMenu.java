package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.DaylightSensorBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** The dialog of the Daylight Sensor. It has no slots, only a toggle switch with two positions. */
public class DaylightSensorMenu extends AbstractContainerMenu {
    /** The left position: power gets through while there is sunlight. */
    public static final int SUNLIGHT_BUTTON = 0;
    /** The right position: power gets through while there is none. */
    public static final int NO_SUNLIGHT_BUTTON = 1;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final DataSlot inverted = addDataSlot(DataSlot.standalone());
    private final DataSlot sunlight = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public DaylightSensorMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public DaylightSensorMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.DAYLIGHT_SENSOR.get(), containerId);
        this.access = access;
        readBlock();
    }

    /** Whether the switch is in the right position. */
    public boolean isInverted() {
        return inverted.get() != 0;
    }

    public boolean hasSunlight() {
        return sunlight.get() != 0;
    }

    /** Somebody else may move the switch while the dialog is open, and the sun goes down. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.DAYLIGHT_SENSOR.get())) {
                inverted.set(state.getValue(DaylightSensorBlock.INVERTED) ? 1 : 0);
                sunlight.set(state.getValue(DaylightSensorBlock.SUNLIGHT) ? 1 : 0);
            }
        });
    }

    /** The client calls this as well, so that the switch does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId != SUNLIGHT_BUTTON && buttonId != NO_SUNLIGHT_BUTTON || buttonId == inverted.get()) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.DAYLIGHT_SENSOR.get())) {
                return false;
            }
            boolean invert = buttonId == NO_SUNLIGHT_BUTTON;
            BlockState changed = state.setValue(DaylightSensorBlock.INVERTED, invert);
            level.setBlockAndUpdate(pos, changed);
            // The same as a lever.
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, invert ? 0.6F : 0.5F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, changed));
            return true;
        }, true);
        if (accepted) {
            inverted.set(buttonId);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.DAYLIGHT_SENSOR.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
