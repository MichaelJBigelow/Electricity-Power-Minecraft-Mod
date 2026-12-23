package io.github.michaeljbigelow.electricitypower.block;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/** The sides of a Power Meter that are connected: two at most, and never the front. */
public enum MeterConnections implements StringRepresentable {
    NONE,
    TOP(Side.TOP),
    BOTTOM(Side.BOTTOM),
    LEFT(Side.LEFT),
    RIGHT(Side.RIGHT),
    BACK(Side.BACK),
    TOP_BOTTOM(Side.TOP, Side.BOTTOM),
    TOP_LEFT(Side.TOP, Side.LEFT),
    TOP_RIGHT(Side.TOP, Side.RIGHT),
    TOP_BACK(Side.TOP, Side.BACK),
    BOTTOM_LEFT(Side.BOTTOM, Side.LEFT),
    BOTTOM_RIGHT(Side.BOTTOM, Side.RIGHT),
    BOTTOM_BACK(Side.BOTTOM, Side.BACK),
    LEFT_RIGHT(Side.LEFT, Side.RIGHT),
    LEFT_BACK(Side.LEFT, Side.BACK),
    RIGHT_BACK(Side.RIGHT, Side.BACK);

    /** How many blocks can be connected at the same time. */
    public static final int MAX = 2;

    /** A side that can be connected, as seen by somebody who looks at the display. */
    public enum Side {
        TOP,
        BOTTOM,
        LEFT,
        RIGHT,
        BACK;

        /** Where the side is if the display is on the given side of the block. */
        public Direction direction(Direction front) {
            return switch (this) {
                case TOP -> Direction.UP;
                case BOTTOM -> Direction.DOWN;
                case LEFT -> front.getClockWise();
                case RIGHT -> front.getCounterClockWise();
                case BACK -> front.getOpposite();
            };
        }
    }

    private final Set<Side> sides;
    private final String name = name().toLowerCase(Locale.ROOT);

    MeterConnections(Side... sides) {
        this.sides = EnumSet.noneOf(Side.class);
        this.sides.addAll(Arrays.asList(sides));
    }

    /** Returns the value for a set of at most {@value #MAX} directions. The front must not be one of them. */
    static MeterConnections of(Direction front, Set<Direction> directions) {
        for (MeterConnections connections : values()) {
            if (connections.directions(front).equals(directions)) {
                return connections;
            }
        }
        throw new IllegalArgumentException("A meter that faces " + front + " cannot be connected at " + directions);
    }

    public boolean contains(Side side) {
        return sides.contains(side);
    }

    /** Whether no other side can be connected any more. */
    public boolean isFull() {
        return sides.size() == MAX;
    }

    public Set<Direction> directions(Direction front) {
        Set<Direction> directions = EnumSet.noneOf(Direction.class);
        sides.forEach(side -> directions.add(side.direction(front)));
        return directions;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
