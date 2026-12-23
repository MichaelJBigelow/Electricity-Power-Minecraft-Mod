package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.CoalGeneratorMenu;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the coal generator. A flame above the fuel burns down like the one of a furnace. */
public class CoalGeneratorScreen extends AbstractContainerScreen<CoalGeneratorMenu> {
    public static final String OUTPUT_KEY = "container.electricitypower.coal_generator.output";
    public static final String TIME_LEFT_KEY = "container.electricitypower.coal_generator.time_left";
    public static final String NOT_BURNING_KEY = "container.electricitypower.coal_generator.not_burning";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/coal_generator.png");
    private static final Identifier FLAME = ElectricityPower.id("container/coal_generator/flame");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int FLAME_SIZE = 14;
    private static final int FLAME_X = 27;
    private static final int FLAME_Y = 28;
    private static final int TEXT_X = 54;
    private static final int OUTPUT_Y = 32;
    private static final int TIME_LEFT_Y = 48;
    private static final int SECONDS_PER_MINUTE = 60;

    public CoalGeneratorScreen(CoalGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** The background shows a flame that is out. The part that still burns is drawn on top of it, from the bottom. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        if (menu.isBurning()) {
            int height = Mth.ceil(menu.fuelLeft() * (FLAME_SIZE - 1)) + 1;
            int top = FLAME_SIZE - height;
            graphics.blitSprite(GuiPipeline.TEXTURED, FLAME, FLAME_SIZE, FLAME_SIZE, 0, top,
                    leftPos + FLAME_X, topPos + FLAME_Y + top, FLAME_SIZE, height);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        graphics.text(font, Component.translatable(OUTPUT_KEY, menu.output()), TEXT_X, OUTPUT_Y, TEXT_COLOR, false);
        graphics.text(font, menu.isBurning()
                ? Component.translatable(TIME_LEFT_KEY, minutesAndSeconds(menu.secondsLeft()))
                : Component.translatable(NOT_BURNING_KEY), TEXT_X, TIME_LEFT_Y, TEXT_COLOR, false);
    }

    private static String minutesAndSeconds(int seconds) {
        return String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE);
    }
}
