package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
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

/**
 * The dialog of the Dimmer Switch. It has no slots, only one button for each tick mark of the dial, from 0 to {@link
 * PowerLevel#STEPS}. They change the block right away.
 */
public class DimmerSwitchMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    /** The server copies it to the client. */
    private final DataSlot dial = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public DimmerSwitchMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public DimmerSwitchMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.DIMMER_SWITCH.get(), containerId);
        this.access = access;
        readBlock();
    }

    /** The tick mark that the knob points at. */
    public int dial() {
        return dial.get();
    }

    /** Somebody else may turn the knob while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.DIMMER_SWITCH.get())) {
                dial.set(state.getValue(DimmerSwitchBlock.DIAL));
            }
        });
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId > PowerLevel.STEPS) {
            return false;
        }
        return access.evaluate((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.DIMMER_SWITCH.get()) || state.getValue(DimmerSwitchBlock.DIAL) == buttonId) {
                return false;
            }
            BlockState changed = state.setValue(DimmerSwitchBlock.DIAL, buttonId);
            level.setBlockAndUpdate(pos, changed);
            // Like a lever, and higher the further the knob is turned up.
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.2F, 0.7F + 0.05F * buttonId);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, changed));
            return true;
        }, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.DIMMER_SWITCH.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
