package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.menu.Dial;
import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Dimmer Switch: a dial with a tick mark for every 10 percent. The knob snaps to the one closest to the mouse. */
public class DimmerSwitchScreen extends AbstractContainerScreen<DimmerSwitchMenu> {
    public static final String OUTPUT_KEY = "container.electricitypower.dimmer_switch.output";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/dimmer_switch.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int OUTPUT_Y = 151;

    /** The middle of the dial. It has to be at the same place in the texture. */
    private static final int DIAL_X = 88;
    private static final int DIAL_Y = 85;

    private DialWidget dial;

    public DimmerSwitchScreen(DimmerSwitchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        dial = addRenderableWidget(new DialWidget(leftPos + DIAL_X, topPos + DIAL_Y, Dial.DIMMER, menu::dial,
                step -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, step),
                step -> Integer.toString(DimmerSwitchBlock.percent(step)), DimmerSwitchScreen::describe));
        setInitialFocus(dial);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        Component output = describe(dial.step());
        graphics.text(font, output, DIAL_X - font.width(output) / 2, OUTPUT_Y, TEXT_COLOR, false);
    }

    private static Component describe(int step) {
        return Component.translatable(OUTPUT_KEY, DimmerSwitchBlock.percent(step));
    }
}
