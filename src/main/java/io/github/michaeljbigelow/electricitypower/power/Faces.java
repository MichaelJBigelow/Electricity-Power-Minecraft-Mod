package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.Face;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Direction;

/** Converts between Minecraft's directions and the faces of the network model, which are in the same order. */
public final class Faces {
    private static final Direction[] DIRECTIONS = Direction.values();

    private Faces() {
    }

    public static Face face(Direction direction) {
        return Face.byIndex(direction.ordinal());
    }

    public static Direction direction(Face face) {
        return DIRECTIONS[face.ordinal()];
    }

    /** Returns a set of faces for use in a node descriptor. */
    public static int mask(Direction... directions) {
        int mask = 0;
        for (Direction direction : directions) {
            mask |= face(direction).bit();
        }
        return mask;
    }

    /** Returns all faces but the given one, for use in a node descriptor. */
    public static int allExcept(Direction direction) {
        return Face.ALL & ~mask(direction);
    }

    /** Returns the directions in a set of faces. */
    public static Set<Direction> directions(int mask) {
        Set<Direction> directions = EnumSet.noneOf(Direction.class);
        for (Direction direction : DIRECTIONS) {
            if ((mask & face(direction).bit()) != 0) {
                directions.add(direction);
            }
        }
        return directions;
    }
}
