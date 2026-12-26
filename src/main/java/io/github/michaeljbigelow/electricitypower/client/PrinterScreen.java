package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.menu.PrinterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Printer. */
public class PrinterScreen extends MachineScreen<PrinterMenu> {
    public static final String NO_POWER_KEY = "container.electricitypower.printer.no_power";
    public static final String NO_PAPER_KEY = "container.electricitypower.printer.no_paper";
    public static final String READY_KEY = "container.electricitypower.printer.ready";
    public static final String PRINTING_KEY = "container.electricitypower.printer.printing";

    public PrinterScreen(PrinterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "printer");
    }

    @Override
    protected Component noPowerText() {
        return Component.translatable(NO_POWER_KEY);
    }

    @Override
    protected Component statusText() {
        return Component.translatable(menu.isOn() ? PRINTING_KEY : menu.hasPaper() ? READY_KEY : NO_PAPER_KEY);
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor graphics, float progress) {
        graphics.fill(leftPos + 69, topPos + 46, leftPos + 69 + Math.round(progress * 38), topPos + 52, BAR_COLOR);
    }
}
