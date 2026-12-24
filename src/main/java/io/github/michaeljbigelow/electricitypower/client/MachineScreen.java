package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.MachineMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Draws the dialog of a machine: the background, a bar and a line of text that says how the work is going. */
public abstract class MachineScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
    public static final String OVERLOADED_KEY = "container.electricitypower.machine.overloaded";
    protected static final int BAR_COLOR = 0xFF48D054;
    protected static final int TEXT_COLOR = 0xFF404040;
    private static final int WARNING_COLOR = 0xFFA02020;
    private static final int STATUS_Y = 60;
    private static final int TEXTURE_SIZE = 256;

    private final Identifier background;

    protected MachineScreen(T menu, Inventory inventory, Component title, String name) {
        this(menu, inventory, title, name, DEFAULT_IMAGE_HEIGHT);
    }

    protected MachineScreen(T menu, Inventory inventory, Component title, String name, int height) {
        super(menu, inventory, title, DEFAULT_IMAGE_WIDTH, height);
        background = ElectricityPower.id("textures/gui/container/" + name + ".png");
    }

    /** What to do if no power arrives at the machine. */
    protected abstract Component noPowerText();

    /** How the work is going while the machine has power. */
    protected abstract Component statusText();

    /** Fills the part of the bar that is done. The background shows the empty bar. */
    protected abstract void extractBar(GuiGraphicsExtractor graphics, float progress);

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        extractBar(graphics, menu.progress());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        boolean powered = menu.isPowered();
        Component text = powered ? statusText()
                : menu.isOverloaded() ? Component.translatable(OVERLOADED_KEY) : noPowerText();
        graphics.text(font, text, titleLabelX, STATUS_Y, powered ? TEXT_COLOR : WARNING_COLOR, false);
    }
}
