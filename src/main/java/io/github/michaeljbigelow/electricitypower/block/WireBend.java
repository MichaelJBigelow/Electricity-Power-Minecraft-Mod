package io.github.michaeljbigelow.electricitypower.block;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * The ways in which a wire can go around a corner: between any side and one of the four sides next to it.
 *
 * <p>Power flows in both directions, so there are two values for each corner that mean the same. Worlds are saved with their
 * names, so none of them can be removed.
 */
public enum WireBend implements StringRepresentable {
    DOWN_TO_NORTH(Direction.DOWN, Direction.NORTH),
    DOWN_TO_SOUTH(Direction.DOWN, Direction.SOUTH),
    DOWN_TO_WEST(Direction.DOWN, Direction.WEST),
    DOWN_TO_EAST(Direction.DOWN, Direction.EAST),
    UP_TO_NORTH(Direction.UP, Direction.NORTH),
    UP_TO_SOUTH(Direction.UP, Direction.SOUTH),
    UP_TO_WEST(Direction.UP, Direction.WEST),
    UP_TO_EAST(Direction.UP, Direction.EAST),
    NORTH_TO_DOWN(Direction.NORTH, Direction.DOWN),
    NORTH_TO_UP(Direction.NORTH, Direction.UP),
    NORTH_TO_WEST(Direction.NORTH, Direction.WEST),
    NORTH_TO_EAST(Direction.NORTH, Direction.EAST),
    SOUTH_TO_DOWN(Direction.SOUTH, Direction.DOWN),
    SOUTH_TO_UP(Direction.SOUTH, Direction.UP),
    SOUTH_TO_WEST(Direction.SOUTH, Direction.WEST),
    SOUTH_TO_EAST(Direction.SOUTH, Direction.EAST),
    WEST_TO_DOWN(Direction.WEST, Direction.DOWN),
    WEST_TO_UP(Direction.WEST, Direction.UP),
    WEST_TO_NORTH(Direction.WEST, Direction.NORTH),
    WEST_TO_SOUTH(Direction.WEST, Direction.SOUTH),
    EAST_TO_DOWN(Direction.EAST, Direction.DOWN),
    EAST_TO_UP(Direction.EAST, Direction.UP),
    EAST_TO_NORTH(Direction.EAST, Direction.NORTH),
    EAST_TO_SOUTH(Direction.EAST, Direction.SOUTH);

    private static final WireBend[][] BY_SIDES = new WireBend[Direction.values().length][Direction.values().length];

    static {
        for (WireBend bend : values()) {
            BY_SIDES[bend.first.ordinal()][bend.second.ordinal()] = bend;
        }
    }

    private final Direction first;
    private final Direction second;
    private final String name;

    WireBend(Direction first, Direction second) {
        this.first = first;
        this.second = second;
        this.name = name().toLowerCase(Locale.ROOT);
    }

    /** Returns the bend between two sides. They must not be the same or opposite sides. */
    public static WireBend of(Direction first, Direction second) {
        WireBend bend = BY_SIDES[first.ordinal()][second.ordinal()];
        if (bend == null) {
            throw new IllegalArgumentException("Not a corner: from " + first + " to " + second);
        }
        return bend;
    }

    public Direction first() {
        return first;
    }

    public Direction second() {
        return second;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
