package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.menu.Dial;
import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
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

/** The dialog of the Dimmer Switch: a dial with a tick mark for every 10 percent. The knob snaps to the one closest to the mouse. */
public class DimmerSwitchScreen extends AbstractContainerScreen<DimmerSwitchMenu> {
    public static final String OUTPUT_KEY = "container.electricitypower.dimmer_switch.output";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/dimmer_switch.png");
    private static final Identifier KNOB = ElectricityPower.id("container/dimmer_switch/knob");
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
        dial = addRenderableWidget(new DialWidget(leftPos + DIAL_X, topPos + DIAL_Y));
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

    /** The tick marks, their labels and the knob. */
    private final class DialWidget extends AbstractWidget {
        /** The area that reacts to the mouse includes the labels. */
        private static final int RADIUS = 66;
        /** Closer to the middle than this, the mouse does not point at any tick mark. */
        private static final int DEAD_CENTER = 3;
        private static final int KNOB_SIZE = 64;
        private static final int TICK_INNER = 36;
        private static final int TICK_OUTER = 44;
        private static final int LABEL_DISTANCE = 54;

        private static final int TICK_COLOR = 0xFF8A8A8A;
        /** The tick marks up to the one that is chosen. */
        private static final int TICK_ON_COLOR = 0xFFD9722E;
        /** The tick mark that a click would choose. */
        private static final int TICK_HOVERED_COLOR = 0xFFFFFFFF;

        private static final int NONE = -1;
        /** What was chosen with the mouse button that is still held down. The server has not answered yet. */
        private int dragged = NONE;

        DialWidget(int centerX, int centerY) {
            super(centerX - RADIUS, centerY - RADIUS, 2 * RADIUS, 2 * RADIUS, Component.empty());
        }

        int step() {
            return dragged != NONE ? dragged : menu.dial();
        }

        private void choose(int step) {
            if (step != step()) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, step);
            }
        }

        private double offsetX(double x) {
            return x - getX() - RADIUS;
        }

        private double offsetY(double y) {
            return y - getY() - RADIUS;
        }

        private double distance(double x, double y) {
            return Math.hypot(offsetX(x), offsetY(y));
        }

        /** The dial is round. */
        @Override
        protected boolean areCoordinatesInRectangle(double x, double y) {
            return distance(x, y) <= RADIUS;
        }

        private void turnTo(MouseButtonEvent event) {
            if (distance(event.x(), event.y()) >= DEAD_CENTER) {
                int step = Dial.closestStep(offsetX(event.x()), offsetY(event.y()));
                choose(step);
                dragged = step;
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            turnTo(event);
        }

        @Override
        protected void onDrag(MouseButtonEvent event, double dx, double dy) {
            turnTo(event);
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            dragged = NONE;
        }

        /** The block itself clicks, and only if something changes. */
        @Override
        public void playDownSound(SoundManager soundManager) {
        }

        /** Left and right turn the knob by one tick mark. */
        @Override
        public boolean keyPressed(KeyEvent event) {
            if (event.isLeft() || event.isRight()) {
                choose(Math.clamp(step() + (event.isRight() ? 1 : -1), 0, PowerLevel.STEPS));
                return true;
            }
            return false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            int hovered = dragged == NONE && isHovered() && distance(graphics.mouseX(), graphics.mouseY()) >= DEAD_CENTER
                    ? Dial.closestStep(offsetX(graphics.mouseX()), offsetY(graphics.mouseY())) : NONE;
            graphics.pose().pushMatrix();
            graphics.pose().translate(getX() + RADIUS, getY() + RADIUS);
            for (int step = 0; step <= PowerLevel.STEPS; step++) {
                double angle = Math.toRadians(Dial.angle(step));
                int color = step == hovered ? TICK_HOVERED_COLOR : step <= step() ? TICK_ON_COLOR : TICK_COLOR;
                graphics.pose().pushMatrix();
                graphics.pose().rotate((float) angle);
                graphics.fill(-1, -TICK_OUTER, 1, -TICK_INNER, color);
                graphics.pose().popMatrix();

                String label = Integer.toString(DimmerSwitchBlock.percent(step));
                graphics.text(font, label, (int) Math.round(Math.sin(angle) * LABEL_DISTANCE - font.width(label) / 2.0),
                        (int) Math.round(-Math.cos(angle) * LABEL_DISTANCE - font.lineHeight / 2.0),
                        step == step() ? TICK_ON_COLOR : TEXT_COLOR, false);
            }
            graphics.pose().rotate((float) Math.toRadians(Dial.angle(step())));
            graphics.blitSprite(GuiPipeline.TEXTURED, KNOB, -KNOB_SIZE / 2, -KNOB_SIZE / 2, KNOB_SIZE, KNOB_SIZE);
            graphics.pose().popMatrix();
            handleCursor(graphics);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, describe(step()));
        }
    }
}
