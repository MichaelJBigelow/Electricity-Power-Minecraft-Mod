package io.github.michaeljbigelow.electricitypower.robot;

/**
 * The way of a Robot Lawnmower through its lawn: a square of {@value #SIZE} x {@value #SIZE} blocks around the place where it was
 * put down. It goes up one lane and down the next one. At the end, it takes the same way back, so it never has to cross the whole
 * lawn just to start again.
 */
public final class MowingPattern {
    public static final int SIZE = 20;
    public static final int CELLS = SIZE * SIZE;
    /** There and back. After that, everything starts again. */
    public static final int STEPS = 2 * CELLS;
    /** A square with an even number of blocks has no middle, so there is one more lane in the west and in the north. */
    private static final int FIRST = -SIZE / 2;

    private MowingPattern() {
    }

    /** The step that follows. */
    public static int next(int step) {
        return Math.floorMod(step + 1, STEPS);
    }

    private static int cell(int step) {
        int inRound = Math.floorMod(step, STEPS);
        return inRound < CELLS ? inRound : STEPS - 1 - inRound;
    }

    /** How far a step is to the east of the place where the mower was put down. */
    public static int x(int step) {
        return FIRST + cell(step) / SIZE;
    }

    /** How far a step is to the south of that place. */
    public static int z(int step) {
        int cell = cell(step);
        int along = cell % SIZE;
        return FIRST + (cell / SIZE % 2 == 0 ? along : SIZE - 1 - along);
    }

    /** Whether a block belongs to the lawn. The numbers are counted from the place where the mower was put down. */
    public static boolean contains(int x, int z) {
        return x >= FIRST && x < FIRST + SIZE && z >= FIRST && z < FIRST + SIZE;
    }
}
