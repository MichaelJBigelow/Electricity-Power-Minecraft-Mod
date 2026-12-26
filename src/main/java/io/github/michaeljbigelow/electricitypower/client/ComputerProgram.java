package io.github.michaeljbigelow.electricitypower.client;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

/** A program that a Computer can run in a window. */
abstract class ComputerProgram {
    private final Component title;

    protected ComputerProgram(Component title) {
        this.title = title;
    }

    final Component title() {
        return title;
    }

    /**
     * Finds the size for the contents of the window. Called before {@link #open}, and again when the game window changes its size.
     *
     * @param maxWidth how much space there is
     */
    abstract ScreenRectangle measure(int maxWidth, int maxHeight);

    /**
     * Puts the buttons and everything else that reacts to the mouse into the window.
     *
     * @param area as big as {@link #measure} has said, but at the right place
     */
    abstract void open(ScreenRectangle area, Consumer<AbstractWidget> widgets);

    /** Draws everything apart from what {@link #open} has added. */
    abstract void extract(GuiGraphicsExtractor graphics, ScreenRectangle area);

    void tick() {
    }

    /** The window was closed, the Computer was turned off or the player has gone away. */
    void close() {
    }
}
