package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.DaylightSensorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Daylight Sensor: one toggle switch between a sun on the left and a moon on the right. */
public class DaylightSensorScreen extends AbstractContainerScreen<DaylightSensorMenu> {
    private static final String KEY = "container.electricitypower.daylight_sensor.";
    public static final String QUESTION_KEY = KEY + "question";
    public static final String SUNLIGHT_KEY = KEY + "sunlight";
    public static final String NO_SUNLIGHT_KEY = KEY + "no_sunlight";
    public static final String DETECTED_KEY = KEY + "detected";
    public static final String NOT_DETECTED_KEY = KEY + "not_detected";
    public static final String OPEN_KEY = KEY + "open";
    public static final String CLOSED_KEY = KEY + "closed";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/daylight_sensor.png");
    private static final Identifier TRACK = ElectricityPower.id("container/daylight_sensor/track");
    private static final Identifier KNOB = ElectricityPower.id("container/daylight_sensor/knob");
    private static final Identifier KNOB_HIGHLIGHTED = ElectricityPower.id("container/daylight_sensor/knob_highlighted");
    private static final Identifier SUN = ElectricityPower.id("container/daylight_sensor/sun");
    private static final Identifier MOON = ElectricityPower.id("container/daylight_sensor/moon");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    /** The position that is not chosen. */
    private static final int PALE_COLOR = 0xFF8A8A8A;

    private static final int QUESTION_Y = 26;
    private static final int SWITCH_Y = 46;
    private static final int SWITCH_WIDTH = 48;
    private static final int SWITCH_HEIGHT = 24;
    private static final int ICON_SIZE = 16;
    /** The middle of the sun and of the moon, seen from the middle of the dialog. */
    private static final int ICON_DISTANCE = 44;
    private static final int LABELS_Y = 76;
    private static final int DETECTED_Y = 112;
    private static final int POWER_Y = 126;

    public DaylightSensorScreen(DaylightSensorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        setInitialFocus(addRenderableWidget(
                new ToggleSwitch(leftPos + (imageWidth - SWITCH_WIDTH) / 2, topPos + SWITCH_Y)));
    }

    private void choose(int buttonId) {
        if (menu.clickMenuButton(minecraft.player, buttonId)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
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
        int middle = imageWidth / 2;
        centered(graphics, Component.translatable(QUESTION_KEY), middle, QUESTION_Y, TEXT_COLOR);
        int iconY = SWITCH_Y + (SWITCH_HEIGHT - ICON_SIZE) / 2;
        graphics.blitSprite(GuiPipeline.TEXTURED, SUN, middle - ICON_DISTANCE - ICON_SIZE / 2, iconY, ICON_SIZE, ICON_SIZE);
        graphics.blitSprite(GuiPipeline.TEXTURED, MOON, middle + ICON_DISTANCE - ICON_SIZE / 2, iconY, ICON_SIZE, ICON_SIZE);
        boolean inverted = menu.isInverted();
        centered(graphics, Component.translatable(SUNLIGHT_KEY), middle - ICON_DISTANCE, LABELS_Y, inverted ? PALE_COLOR : TEXT_COLOR);
        centered(graphics, Component.translatable(NO_SUNLIGHT_KEY), middle + ICON_DISTANCE, LABELS_Y,
                inverted ? TEXT_COLOR : PALE_COLOR);
        boolean sunlight = menu.hasSunlight();
        centered(graphics, Component.translatable(sunlight ? DETECTED_KEY : NOT_DETECTED_KEY), middle, DETECTED_Y, TEXT_COLOR);
        centered(graphics, Component.translatable(sunlight != inverted ? OPEN_KEY : CLOSED_KEY), middle, POWER_Y, TEXT_COLOR);
    }

    private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        graphics.text(font, text, x - font.width(text) / 2, y, color, false);
    }

    /** A click moves the knob to the other side. */
    private final class ToggleSwitch extends AbstractWidget {
        ToggleSwitch(int x, int y) {
            super(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, Component.translatable(QUESTION_KEY));
        }

        private void toggle() {
            choose(menu.isInverted() ? DaylightSensorMenu.SUNLIGHT_BUTTON : DaylightSensorMenu.NO_SUNLIGHT_BUTTON);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            toggle();
        }

        /** The block itself clicks. */
        @Override
        public void playDownSound(SoundManager soundManager) {
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (event.isSelection()) {
                toggle();
            } else if (event.isLeft() || event.isRight()) {
                choose(event.isRight() ? DaylightSensorMenu.NO_SUNLIGHT_BUTTON : DaylightSensorMenu.SUNLIGHT_BUTTON);
            } else {
                return false;
            }
            return true;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(GuiPipeline.TEXTURED, TRACK, getX(), getY(), getWidth(), getHeight());
            int knobX = menu.isInverted() ? getRight() - getHeight() : getX();
            graphics.blitSprite(GuiPipeline.TEXTURED, isHighlighted() ? KNOB_HIGHLIGHTED : KNOB, knobX, getY(), getHeight(), getHeight());
            handleCursor(graphics);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage().copy().append(" ")
                    .append(Component.translatable(menu.isInverted() ? NO_SUNLIGHT_KEY : SUNLIGHT_KEY)));
        }
    }
}
