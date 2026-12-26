package io.github.michaeljbigelow.electricitypower.computer;

import io.github.michaeljbigelow.electricitypower.computer.PaintStroke.Point;
import java.util.Arrays;

/**
 * The painting in a Computer. It is as big as a map and also uses the color numbers of a map, so that a Printer can print it as it
 * is. The client and the server both paint every {@link PaintStroke}, so they have to get the same result.
 */
public final class Canvas {
    /** The width and the height, the same as those of a map. */
    public static final int SIZE = 128;
    private static final byte EMPTY = PaintColor.WHITE.mapId();

    /** The rows from the top to the bottom, each of them from the left to the right. */
    private final byte[] colors = new byte[SIZE * SIZE];
    private int changes;

    public Canvas() {
        clear();
    }

    /** The color numbers of all pixels, as a map stores them. */
    public byte[] copyColors() {
        return colors.clone();
    }

    /** Replaces the whole painting. Does nothing if the number of pixels is wrong. */
    public void setColors(byte[] colors) {
        if (colors.length == this.colors.length) {
            System.arraycopy(colors, 0, this.colors, 0, colors.length);
            changes++;
        }
    }

    public byte get(int x, int y) {
        return colors[x + y * SIZE];
    }

    public boolean isEmpty() {
        for (byte color : colors) {
            if (color != EMPTY) {
                return false;
            }
        }
        return true;
    }

    /** Changes with everything that is painted. */
    public int changes() {
        return changes;
    }

    public void clear() {
        Arrays.fill(colors, EMPTY);
        changes++;
    }

    public void paint(PaintStroke stroke) {
        Point from = null;
        for (Point to : stroke.points()) {
            if (from == null) {
                stamp(to.x(), to.y(), stroke);
            } else {
                paintLine(from, to, stroke);
            }
            from = to;
        }
        changes++;
    }

    /** Presses the tip onto every pixel between the two points. */
    private void paintLine(Point from, Point to, PaintStroke stroke) {
        int steps = Math.max(Math.abs(to.x() - from.x()), Math.abs(to.y() - from.y()));
        for (int step = 1; step <= steps; step++) {
            stamp(from.x() + Math.round((float) step * (to.x() - from.x()) / steps),
                    from.y() + Math.round((float) step * (to.y() - from.y()) / steps), stroke);
        }
    }

    private void stamp(int centerX, int centerY, PaintStroke stroke) {
        PaintTip tip = stroke.tip();
        for (int dy = -tip.radius(); dy <= tip.radius(); dy++) {
            for (int dx = -tip.radius(); dx <= tip.radius(); dx++) {
                if (tip.covers(dx, dy) && contains(centerX + dx, centerY + dy)) {
                    colors[centerX + dx + (centerY + dy) * SIZE] = stroke.color().mapId();
                }
            }
        }
    }

    public static boolean contains(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }
}
