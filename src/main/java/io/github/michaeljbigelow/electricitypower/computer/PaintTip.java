package io.github.michaeljbigelow.electricitypower.computer;

import java.util.Locale;

/** The tips of the Paint program. They are round. */
public enum PaintTip {
    SMALL(0),
    MEDIUM(1),
    LARGE(3);

    private final int radius;

    PaintTip(int radius) {
        this.radius = radius;
    }

    /** How far the tip reaches from the pixel in its middle. */
    public int radius() {
        return radius;
    }

    /** How many pixels wide and high the tip is. */
    public int size() {
        return 2 * radius + 1;
    }

    /** Whether the tip covers the pixel that is this far from its middle. */
    public boolean covers(int dx, int dy) {
        return dx * dx + dy * dy <= radius * (radius + 1);
    }

    public String nameKey() {
        return "container.electricitypower.computer.paint.tip." + name().toLowerCase(Locale.ROOT);
    }
}
