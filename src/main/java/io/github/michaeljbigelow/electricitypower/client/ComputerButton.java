package io.github.michaeljbigelow.electricitypower.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Something on a Computer that a player can click, such as an icon on the desktop. It looks different each time. */
final class ComputerButton extends AbstractWidget {
    @FunctionalInterface
    interface Look {
        void extract(GuiGraphicsExtractor graphics, ComputerButton button);
    }

    private final Runnable press;
    private final Look look;

    /** @param message what the button does, for the narrator */
    ComputerButton(int x, int y, int width, int height, Component message, Runnable press, Look look) {
        super(x, y, width, height, message);
        this.press = press;
        this.look = look;
    }

    /** A box with a text in it. */
    static ComputerButton withText(int x, int y, int width, int height, Component text, Runnable press) {
        return new ComputerButton(x, y, width, height, text, press, (graphics, button) -> {
            boolean lit = button.isActive() && button.isHighlighted();
            int ink = button.isActive() ? ComputerScreen.BLACK : ComputerScreen.GRAY;
            button.fill(graphics, lit ? ComputerScreen.ORANGE : ComputerScreen.WHITE);
            graphics.outline(button.getX(), button.getY(), button.getWidth(), button.getHeight(), ink);
            Font font = Minecraft.getInstance().font;
            graphics.text(font, button.getMessage(), button.getX() + (button.getWidth() - font.width(button.getMessage()) + 1) / 2,
                    button.getY() + (button.getHeight() - font.lineHeight) / 2 + 1, ink, false);
        });
    }

    void fill(GuiGraphicsExtractor graphics, int color) {
        graphics.fill(getX(), getY(), getRight(), getBottom(), color);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        press.run();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !event.isSelection()) {
            return false;
        }
        playDownSound(Minecraft.getInstance().getSoundManager());
        press.run();
        return true;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        look.extract(graphics, this);
        handleCursor(graphics);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
