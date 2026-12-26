package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.ComputerBlock;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity.Side;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PaintStroke;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** What the client and the server know about an open Computer. It has no slots. */
public class ComputerMenu extends AbstractContainerMenu {
    public static final int POWER_BUTTON = 0;
    /** The buttons to print come after this number, in the order of {@link Side}. */
    private static final int FIRST_PRINT_BUTTON = 1;

    /** Null on the client. */
    private final @Nullable ComputerBlockEntity computer;
    private final BlockPos pos;
    private final Canvas canvas;
    // The server copies these to the client.
    private final DataSlot on = addDataSlot(DataSlot.standalone());
    private final DataSlot powered = addDataSlot(DataSlot.standalone());
    private final DataSlot overloaded = addDataSlot(DataSlot.standalone());
    private final DataSlot[] printers = new DataSlot[Side.values().length];

    /** On the client. */
    public ComputerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, null, data.readBlockPos(), new Canvas());
        canvas.setColors(data.readByteArray(Canvas.SIZE * Canvas.SIZE));
    }

    public ComputerMenu(int containerId, ComputerBlockEntity computer) {
        this(containerId, computer, computer.getBlockPos(), computer.canvas());
        readBlock();
    }

    private ComputerMenu(int containerId, @Nullable ComputerBlockEntity computer, BlockPos pos, Canvas canvas) {
        super(ModMenuTypes.COMPUTER.get(), containerId);
        this.computer = computer;
        this.pos = pos;
        this.canvas = canvas;
        for (int i = 0; i < printers.length; i++) {
            printers[i] = addDataSlot(DataSlot.standalone());
        }
    }

    /** Writes what the client needs to open the dialog. */
    public static void write(ComputerBlockEntity computer, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(computer.getBlockPos());
        buffer.writeByteArray(computer.canvas().copyColors());
    }

    public static int printButton(Side side) {
        return FIRST_PRINT_BUTTON + side.ordinal();
    }

    /** Whether this is the dialog of that Computer. Only the server knows. */
    public boolean belongsTo(ComputerBlockEntity computer) {
        return this.computer == computer;
    }

    public BlockPos pos() {
        return pos;
    }

    /** The painting. The client has its own copy. */
    public Canvas canvas() {
        return canvas;
    }

    /** Whether the power button is pressed in. */
    public boolean isOn() {
        return on.get() != 0;
    }

    public boolean isPowered() {
        return powered.get() != 0;
    }

    /** Whether power arrives, but the circuit has too little of it. */
    public boolean isOverloaded() {
        return overloaded.get() != 0;
    }

    /** Whether the screen shows something. */
    public boolean isRunning() {
        return isOn() && isPowered();
    }

    public PrinterStatus printerStatus(Side side) {
        return PrinterStatus.byNumber(printers[side.ordinal()].get());
    }

    /** All of this can change while the dialog is open. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        if (computer == null) {
            return;
        }
        BlockState state = computer.getBlockState();
        on.set(state.getValue(ComputerBlock.ON) ? 1 : 0);
        powered.set(state.getValue(ComputerBlock.POWERED) ? 1 : 0);
        overloaded.set(computer.isOverloaded() ? 1 : 0);
        for (Side side : Side.values()) {
            printers[side.ordinal()].set(computer.printerStatus(side).ordinal());
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= FIRST_PRINT_BUTTON + Side.values().length) {
            return false;
        }
        if (computer == null) {
            return true; // The client asks the server.
        }
        if (buttonId == POWER_BUTTON) {
            computer.pressPowerButton(player);
            return true;
        }
        return computer.print(Side.values()[buttonId - FIRST_PRINT_BUTTON]);
    }

    /** @param stroke empty to clear the canvas */
    public void paint(Player player, Optional<PaintStroke> stroke) {
        if (computer != null) {
            computer.paint(player, stroke);
        } else {
            stroke.ifPresentOrElse(canvas::paint, canvas::clear);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return computer == null || Container.stillValidBlockEntity(computer, player);
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
