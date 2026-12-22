package io.github.michaeljbigelow.electricitypower.power.core;

/** One of the six sides of a block. The order matches Minecraft's {@code Direction}, so ordinals can be converted. */
public enum Face {
    DOWN(0, -1, 0),
    UP(0, 1, 0),
    NORTH(0, 0, -1),
    SOUTH(0, 0, 1),
    WEST(-1, 0, 0),
    EAST(1, 0, 0);

    private static final Face[] VALUES = values();
    /** The number of faces. */
    public static final int COUNT = 6;
    /** The bits of all six faces. */
    public static final int ALL = (1 << COUNT) - 1;

    final int dx;
    final int dy;
    final int dz;

    Face(int dx, int dy, int dz) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
    }

    /** Returns the face with the given ordinal, without copying the array of values. */
    public static Face byIndex(int index) {
        return VALUES[index];
    }

    /** Returns the face on the other side of the block. */
    public Face opposite() {
        // Opposite faces are next to each other in the order above.
        return VALUES[ordinal() ^ 1];
    }

    /** This face as a single bit. Sets of faces are passed around as an {@code int} with one bit per face. */
    public int bit() {
        return 1 << ordinal();
    }

    /** Returns a set of faces. */
    public static int mask(Face... faces) {
        int mask = 0;
        for (Face face : faces) {
            mask |= face.bit();
        }
        return mask;
    }

    /** Returns every face that is not in the given set. */
    public static int allExcept(Face... faces) {
        return ALL & ~mask(faces);
    }
}
