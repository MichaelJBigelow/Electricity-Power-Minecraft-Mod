package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.ElectricFireplaceBlock;
import io.github.michaeljbigelow.electricitypower.block.FireplaceStyle;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.server.level.ServerLevel;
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

/** The dialog of the Electric Fireplace. It has no slots, only a button for each {@link FireplaceStyle}, in the same order. */
public class ElectricFireplaceMenu extends AbstractContainerMenu {
    private static final FireplaceStyle[] STYLES = FireplaceStyle.values();

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final DataSlot style = addDataSlot(DataSlot.standalone());
    private final DataSlot power = addDataSlot(DataSlot.standalone());
    private final DataSlot overloaded = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public ElectricFireplaceMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public ElectricFireplaceMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.ELECTRIC_FIREPLACE.get(), containerId);
        this.access = access;
        readBlock();
    }

    public FireplaceStyle style() {
        return STYLES[style.get()];
    }

    /** How much of the full power the fireplace gets, in steps of 10 percent. 0 while it is off. */
    public int power() {
        return power.get();
    }

    /** Whether power arrives, but its circuit has too little of it. */
    public boolean isOverloaded() {
        return overloaded.get() != 0;
    }

    /** The power changes while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.ELECTRIC_FIREPLACE.get())) {
                style.set(state.getValue(ElectricFireplaceBlock.STYLE).ordinal());
                power.set(state.getValue(ElectricFireplaceBlock.LIT) ? state.getValue(ElectricFireplaceBlock.POWER) : 0);
                overloaded.set(level instanceof ServerLevel serverLevel && PowerNetwork.get(serverLevel).isOverloaded(pos) ? 1 : 0);
            }
        });
    }

    /** The client calls this as well, so that the dialog does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= STYLES.length || buttonId == style.get()) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.ELECTRIC_FIREPLACE.get())) {
                return false;
            }
            BlockState changed = state.setValue(ElectricFireplaceBlock.STYLE, STYLES[buttonId]);
            level.setBlockAndUpdate(pos, changed);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.2F, 0.8F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, changed));
            return true;
        }, true);
        if (accepted) {
            style.set(buttonId);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ELECTRIC_FIREPLACE.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
