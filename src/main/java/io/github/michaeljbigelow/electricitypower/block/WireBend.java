package io.github.michaeljbigelow.electricitypower.block;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/** The ways in which a wire can go around a corner: from any side to one of the four sides next to it. */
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
            BY_SIDES[bend.input.ordinal()][bend.output.ordinal()] = bend;
        }
    }

    private final Direction input;
    private final Direction output;
    private final String name;

    WireBend(Direction input, Direction output) {
        this.input = input;
        this.output = output;
        this.name = name().toLowerCase(Locale.ROOT);
    }

    /** Returns the bend from one side to another. They must not be the same or opposite sides. */
    public static WireBend of(Direction input, Direction output) {
        WireBend bend = BY_SIDES[input.ordinal()][output.ordinal()];
        if (bend == null) {
            throw new IllegalArgumentException("Not a corner: from " + input + " to " + output);
        }
        return bend;
    }

    public Direction input() {
        return input;
    }

    public Direction output() {
        return output;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
