package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A switch with two positions. A click moves the knob to the other side. */
class ToggleSwitch extends AbstractWidget {
    static final int WIDTH = 48;
    static final int HEIGHT = 24;

    private static final Identifier TRACK = ElectricityPower.id("container/daylight_sensor/track");
    private static final Identifier KNOB = ElectricityPower.id("container/daylight_sensor/knob");
    private static final Identifier KNOB_HIGHLIGHTED = ElectricityPower.id("container/daylight_sensor/knob_highlighted");

    private final Component left;
    private final Component right;
    private final BooleanSupplier isRight;
    private final BooleanConsumer choose;

    /**
     * @param name what the switch is for, for the narrator
     * @param left what the left position means, for the narrator
     * @param right the same for the right one
     * @param isRight reads the position that is set
     * @param choose sets a new one: true for the right one
     */
    ToggleSwitch(int x, int y, Component name, Component left, Component right, BooleanSupplier isRight, BooleanConsumer choose) {
        super(x, y, WIDTH, HEIGHT, name);
        this.left = left;
        this.right = right;
        this.isRight = isRight;
        this.choose = choose;
    }

    private void toggle() {
        choose.accept(!isRight.getAsBoolean());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        toggle();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!event.isSelection() && !event.isLeft() && !event.isRight()) {
            return false;
        }
        if (event.isSelection() || event.isRight() != isRight.getAsBoolean()) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            toggle();
        }
        return true;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        graphics.blitSprite(GuiPipeline.TEXTURED, TRACK, getX(), getY(), getWidth(), getHeight());
        int knobX = isRight.getAsBoolean() ? getRight() - getHeight() : getX();
        graphics.blitSprite(GuiPipeline.TEXTURED, isHighlighted() ? KNOB_HIGHLIGHTED : KNOB, knobX, getY(), getHeight(), getHeight());
        handleCursor(graphics);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage().copy().append(" ").append(isRight.getAsBoolean() ? right : left));
    }
}
