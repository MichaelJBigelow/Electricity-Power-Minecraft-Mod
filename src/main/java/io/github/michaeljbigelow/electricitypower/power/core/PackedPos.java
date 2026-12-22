package io.github.michaeljbigelow.electricitypower.power.core;

/**
 * Block positions packed into a {@code long}: 26 bits x, 26 bits z, 12 bits y.
 *
 * <p>This is the same layout as Minecraft's {@code BlockPos.asLong()}, so converting between the two costs nothing.
 */
public final class PackedPos {
    private static final int Y_BITS = 12;
    private static final int HORIZONTAL_BITS = 26;
    private static final int Z_SHIFT = Y_BITS;
    private static final int X_SHIFT = Y_BITS + HORIZONTAL_BITS;
    private static final long Y_MASK = (1L << Y_BITS) - 1;
    private static final long HORIZONTAL_MASK = (1L << HORIZONTAL_BITS) - 1;

    private PackedPos() {
    }

    public static long pack(int x, int y, int z) {
        return (x & HORIZONTAL_MASK) << X_SHIFT | (z & HORIZONTAL_MASK) << Z_SHIFT | (y & Y_MASK);
    }

    public static int x(long pos) {
        return (int) (pos >> X_SHIFT);
    }

    public static int y(long pos) {
        return (int) (pos << (Long.SIZE - Y_BITS) >> (Long.SIZE - Y_BITS));
    }

    public static int z(long pos) {
        return (int) (pos << (Long.SIZE - X_SHIFT) >> (Long.SIZE - HORIZONTAL_BITS));
    }

    /** Returns the position next to {@code pos} on the given side. */
    public static long offset(long pos, Face face) {
        return pack(x(pos) + face.dx, y(pos) + face.dy, z(pos) + face.dz);
    }
}
