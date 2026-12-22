package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.core.Direction;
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

/** The dialog of the Redstone Converter. It has no slots, only buttons that change the block right away. */
public class RedstoneConverterMenu extends AbstractContainerMenu {
    private static final Direction[] SIDES = Direction.values();
    /** The first of six buttons, one for each side in the order of {@link Direction}. */
    private static final int ELECTRICITY_BUTTONS = 0;
    /** The same for redstone. */
    private static final int REDSTONE_BUTTONS = ELECTRICITY_BUTTONS + SIDES.length;
    /** Makes the input the output, and the other way round. */
    public static final int SWAP_BUTTON = REDSTONE_BUTTONS + SIDES.length;

    private final ContainerLevelAccess access;
    // The server copies these to the client.
    private final DataSlot electricitySide = addDataSlot(DataSlot.standalone());
    private final DataSlot redstoneSide = addDataSlot(DataSlot.standalone());
    private final DataSlot electricityInput = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know the block. */
    public RedstoneConverterMenu(int containerId, Inventory inventory) {
        this(containerId, ContainerLevelAccess.NULL);
    }

    public RedstoneConverterMenu(int containerId, ContainerLevelAccess access) {
        super(ModMenuTypes.REDSTONE_CONVERTER.get(), containerId);
        this.access = access;
        show(ModBlocks.REDSTONE_CONVERTER.get().defaultBlockState());
        readBlock();
    }

    public static int electricityButton(Direction side) {
        return ELECTRICITY_BUTTONS + side.ordinal();
    }

    public static int redstoneButton(Direction side) {
        return REDSTONE_BUTTONS + side.ordinal();
    }

    public Direction electricitySide() {
        return SIDES[electricitySide.get()];
    }

    public Direction redstoneSide() {
        return SIDES[redstoneSide.get()];
    }

    /** Whether electricity is the input and redstone the output. */
    public boolean isElectricityInput() {
        return electricityInput.get() != 0;
    }

    /** Somebody else may change the block while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.REDSTONE_CONVERTER.get())) {
                show(state);
            }
        });
    }

    private void show(BlockState state) {
        electricitySide.set(state.getValue(RedstoneConverterBlock.ELECTRICITY).ordinal());
        redstoneSide.set(state.getValue(RedstoneConverterBlock.REDSTONE).ordinal());
        electricityInput.set(state.getValue(RedstoneConverterBlock.ELECTRICITY_INPUT) ? 1 : 0);
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId > SWAP_BUTTON) {
            return false;
        }
        return access.evaluate((level, pos) -> {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.REDSTONE_CONVERTER.get())) {
                return false;
            }
            BlockState changed = afterClick(state, buttonId);
            if (changed == state) {
                return false;
            }
            RedstoneConverterBlock.reconfigure(level, pos, changed);
            // The same as turning a wire with the wrench.
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, changed));
            return true;
        }, false);
    }

    private static BlockState afterClick(BlockState state, int buttonId) {
        if (buttonId == SWAP_BUTTON) {
            return state.cycle(RedstoneConverterBlock.ELECTRICITY_INPUT);
        }
        return buttonId < REDSTONE_BUTTONS
                ? RedstoneConverterBlock.withSide(state, RedstoneConverterBlock.ELECTRICITY, SIDES[buttonId - ELECTRICITY_BUTTONS])
                : RedstoneConverterBlock.withSide(state, RedstoneConverterBlock.REDSTONE, SIDES[buttonId - REDSTONE_BUTTONS]);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.REDSTONE_CONVERTER.get());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
