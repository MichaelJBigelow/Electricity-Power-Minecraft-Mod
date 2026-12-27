package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity.Status;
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
import net.minecraft.world.level.gameevent.GameEvent;

/** The dialog of the Energy Converter. It has no slots, only a toggle switch with two positions. */
public class EnergyConverterMenu extends AbstractContainerMenu {
    /** The left position: watts become FE. */
    public static final int MAKE_FE_BUTTON = 0;
    /** The right position: FE becomes watts. */
    public static final int MAKE_WATTS_BUTTON = 1;

    private final ContainerLevelAccess access;
    // The server copies these to the client, but only 16 bits of each.
    private final DataSlot button = addDataSlot(DataSlot.standalone());
    private final DataSlot status = addDataSlot(DataSlot.standalone());
    private final DataSlot percent = addDataSlot(DataSlot.standalone());
    private final DataSlot wattsLow = addDataSlot(DataSlot.standalone());
    private final DataSlot wattsHigh = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public EnergyConverterMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public EnergyConverterMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.ENERGY_CONVERTER.get(), containerId);
        this.access = access;
        readBlock();
    }

    public boolean makesFe() {
        return button.get() == MAKE_FE_BUTTON;
    }

    public Status status() {
        return Status.values()[status.get()];
    }

    /** How much of its storage is full, from 0 to 100. */
    public int percent() {
        return percent.get();
    }

    /** The watts that are converted at the moment. */
    public int watts() {
        return wattsHigh.get() << 16 | wattsLow.get() & 0xFFFF;
    }

    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity converter) {
                button.set(converter.getBlockState().getValue(EnergyConverterBlock.MAKES_FE) ? MAKE_FE_BUTTON : MAKE_WATTS_BUTTON);
                status.set(converter.status().ordinal());
                percent.set(converter.percent());
                wattsLow.set(converter.watts() & 0xFFFF);
                wattsHigh.set(converter.watts() >>> 16);
            }
        });
    }

    /** The client calls this as well, so that the switch does not have to wait for the server. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId != MAKE_FE_BUTTON && buttonId != MAKE_WATTS_BUTTON || buttonId == button.get()) {
            return false;
        }
        boolean accepted = access.evaluate((level, pos) -> {
            if (!(level instanceof ServerLevel serverLevel)
                    || !(level.getBlockEntity(pos) instanceof EnergyConverterBlockEntity converter)) {
                return false;
            }
            boolean makesFe = buttonId == MAKE_FE_BUTTON;
            converter.setMakesFe(serverLevel, makesFe);
            // The same as a lever.
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, makesFe ? 0.5F : 0.6F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, converter.getBlockState()));
            return true;
        }, true);
        if (accepted) {
            button.set(buttonId);
        }
        return accepted;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ENERGY_CONVERTER.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
