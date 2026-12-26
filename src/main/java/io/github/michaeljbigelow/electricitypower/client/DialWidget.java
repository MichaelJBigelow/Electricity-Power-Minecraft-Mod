package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.Dial;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A dial with a knob in the middle, and a label at each tick mark. The knob snaps to the tick mark that is closest to the mouse.
 * For the Dimmer Switch and the Motion Sensor.
 */
final class DialWidget extends AbstractWidget {
    private static final Identifier KNOB = ElectricityPower.id("container/dimmer_switch/knob");

    /** The area that reacts to the mouse includes the labels. */
    private static final int RADIUS = 66;
    /** Closer to the middle than this, the mouse does not point at any tick mark. */
    private static final int DEAD_CENTER = 3;
    private static final int KNOB_SIZE = 64;
    private static final int TICK_INNER = 36;
    private static final int TICK_OUTER = 44;
    private static final int LABEL_DISTANCE = 54;

    private static final int TEXT_COLOR = 0xFF404040;
    private static final int TICK_COLOR = 0xFF8A8A8A;
    /** The tick marks up to the one that is chosen. */
    private static final int TICK_ON_COLOR = 0xFFD9722E;
    /** The tick mark that a click would choose. */
    private static final int TICK_HOVERED_COLOR = 0xFFFFFFFF;

    private static final int NONE = -1;

    private final Font font = Minecraft.getInstance().font;
    private final Dial dial;
    /** The tick mark that the server knows. */
    private final IntSupplier current;
    private final IntConsumer choose;
    private final IntFunction<String> label;
    private final IntFunction<Component> description;
    /** What was chosen with the mouse button that is still held down. The server has not answered yet. */
    private int dragged = NONE;

    /**
     * @param dial which tick marks there are; they must not be negative
     * @param current reads the tick mark that is set
     * @param choose sets a new one
     * @param label what is written at a tick mark
     * @param description what a tick mark means, for the narrator
     */
    DialWidget(int centerX, int centerY, Dial dial, IntSupplier current, IntConsumer choose, IntFunction<String> label,
            IntFunction<Component> description) {
        super(centerX - RADIUS, centerY - RADIUS, 2 * RADIUS, 2 * RADIUS, Component.empty());
        this.dial = dial;
        this.current = current;
        this.choose = choose;
        this.label = label;
        this.description = description;
    }

    int step() {
        return dragged != NONE ? dragged : current.getAsInt();
    }

    private void choose(int step) {
        if (step != step()) {
            choose.accept(step);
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
            int step = dial.closestStep(offsetX(event.x()), offsetY(event.y()));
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
            choose(dial.clamp(step() + (event.isRight() ? 1 : -1)));
            return true;
        }
        return false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int hovered = dragged == NONE && isHovered() && distance(graphics.mouseX(), graphics.mouseY()) >= DEAD_CENTER
                ? dial.closestStep(offsetX(graphics.mouseX()), offsetY(graphics.mouseY())) : NONE;
        graphics.pose().pushMatrix();
        graphics.pose().translate(getX() + RADIUS, getY() + RADIUS);
        for (int step = dial.first(); step <= dial.last(); step++) {
            double angle = Math.toRadians(dial.angle(step));
            int color = step == hovered ? TICK_HOVERED_COLOR : step <= step() ? TICK_ON_COLOR : TICK_COLOR;
            graphics.pose().pushMatrix();
            graphics.pose().rotate((float) angle);
            graphics.fill(-1, -TICK_OUTER, 1, -TICK_INNER, color);
            graphics.pose().popMatrix();

            String text = label.apply(step);
            graphics.text(font, text, (int) Math.round(Math.sin(angle) * LABEL_DISTANCE - font.width(text) / 2.0),
                    (int) Math.round(-Math.cos(angle) * LABEL_DISTANCE - font.lineHeight / 2.0),
                    step == step() ? TICK_ON_COLOR : TEXT_COLOR, false);
        }
        graphics.pose().rotate((float) Math.toRadians(dial.angle(step())));
        graphics.blitSprite(GuiPipeline.TEXTURED, KNOB, -KNOB_SIZE / 2, -KNOB_SIZE / 2, KNOB_SIZE, KNOB_SIZE);
        graphics.pose().popMatrix();
        handleCursor(graphics);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, description.apply(step()));
    }
}
