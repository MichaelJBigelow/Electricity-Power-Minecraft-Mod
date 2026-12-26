package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.computer.WeatherReport;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

/** Shows the weather at the Computer. */
public final class WeatherProgram extends ComputerProgram {
    public static final String TITLE_KEY = ComputerScreen.KEY + "weather";
    /** Comes after the {@link WeatherReport#nameKey}: a sentence about this weather. */
    public static final String TEXT_SUFFIX = ".text";

    private static final int WIDTH = 196;
    private static final int HEIGHT = 90;
    private static final int PICTURE_SIZE = 64;
    private static final int MARGIN = 6;
    private static final int LINE_HEIGHT = 10;
    // From when to when the moon is in the sky, in minutes.
    private static final int SUNSET = 18 * 60 + 30;
    private static final int SUNRISE = 5 * 60 + 30;

    private final Minecraft minecraft = Minecraft.getInstance();
    private final ComputerMenu menu;

    WeatherProgram(ComputerMenu menu) {
        super(Component.translatable(TITLE_KEY));
        this.menu = menu;
    }

    @Override
    ScreenRectangle measure(int maxWidth, int maxHeight) {
        return new ScreenRectangle(0, 0, WIDTH, HEIGHT);
    }

    @Override
    void open(ScreenRectangle area, Consumer<AbstractWidget> widgets) {
    }

    private static String picture(WeatherReport report, Level level) {
        if (report == WeatherReport.CLEAR) {
            int minute = AutomaticTimerBlock.minuteOfDay(level);
            return minute < SUNRISE || minute >= SUNSET ? "clear_night" : "clear";
        }
        return report.name().toLowerCase(Locale.ROOT);
    }

    @Override
    void extract(GuiGraphicsExtractor graphics, ScreenRectangle area) {
        Level level = minecraft.level;
        WeatherReport report = WeatherReport.at(level, menu.pos());
        Identifier picture = ElectricityPower.id("container/computer/weather/" + picture(report, level));
        int pictureX = area.left() + MARGIN;
        int pictureY = area.top() + MARGIN;
        graphics.outline(pictureX - 1, pictureY - 1, PICTURE_SIZE + 2, PICTURE_SIZE + 2, ComputerScreen.BLACK);
        graphics.blitSprite(GuiPipeline.TEXTURED, picture, pictureX, pictureY, PICTURE_SIZE, PICTURE_SIZE);

        Font font = minecraft.font;
        int textX = pictureX + PICTURE_SIZE + MARGIN + 2;
        int textY = pictureY + 2;
        Component name = Component.translatable(report.nameKey());
        graphics.text(font, name, textX, textY, ComputerScreen.BLACK, false);
        graphics.fill(textX, textY + LINE_HEIGHT, area.right() - MARGIN, textY + LINE_HEIGHT + 1, ComputerScreen.ORANGE);
        textY += LINE_HEIGHT + 6;
        Component text = Component.translatable(report.nameKey() + TEXT_SUFFIX);
        for (FormattedCharSequence line : font.split(text, area.right() - MARGIN - textX)) {
            graphics.text(font, line, textX, textY, ComputerScreen.BLACK, false);
            textY += LINE_HEIGHT;
        }

        int barY = area.bottom() - LINE_HEIGHT - 2;
        graphics.fill(area.left(), barY - 1, area.right(), barY, ComputerScreen.BLACK);
        level.getBiome(menu.pos()).unwrapKey().ifPresent(biome -> graphics.text(font,
                Component.translatable(Util.makeDescriptionId("biome", biome.identifier())), area.left() + MARGIN, barY + 2,
                ComputerScreen.BLACK, false));
    }
}
