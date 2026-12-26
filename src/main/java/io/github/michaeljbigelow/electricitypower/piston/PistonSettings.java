package io.github.michaeljbigelow.electricitypower.piston;

/**
 * What a player can choose for a Variable Piston. Numbers that are not allowed are corrected.
 *
 * @param distance how many blocks it extends
 * @param outward the speed on the way out, as a step from 1 to {@link #SPEEDS}
 * @param inward the speed on the way back, in the same way
 * @param sticky whether it pulls the block in front of it back
 */
public record PistonSettings(int distance, int outward, int inward, boolean sticky) {
    public static final int MAX_DISTANCE = 5;

    /**
     * How many game ticks it takes to move by one block at each speed, from the slowest to the fastest one. The game does not
     * let a piston move an entity by more than half a block per tick, so it cannot be faster than 2.
     */
    private static final int[] TICKS_PER_BLOCK = {80, 40, 20, 10, 5, 4, 2};
    /** The length of the list above. It has to be a plain number, so that {@link Setting} can be used before this class. */
    public static final int SPEEDS = 7;
    private static final int TICKS_PER_SECOND = 20;

    /** As far and about as fast as a normal piston, and not sticky. */
    public static final PistonSettings DEFAULT = new PistonSettings(1, SPEEDS, SPEEDS);

    /** Not sticky. */
    public PistonSettings(int distance, int outward, int inward) {
        this(distance, outward, inward, false);
    }

    /** One of the numbers. */
    public enum Setting {
        DISTANCE(MAX_DISTANCE), OUTWARD(SPEEDS), INWARD(SPEEDS);

        private final int last;

        Setting(int last) {
            this.last = last;
        }

        public int first() {
            return 1;
        }

        public int last() {
            return last;
        }

        public boolean allows(int value) {
            return value >= first() && value <= last;
        }

        private int clamp(int value) {
            return Math.clamp(value, first(), last);
        }
    }

    public PistonSettings {
        distance = Setting.DISTANCE.clamp(distance);
        outward = Setting.OUTWARD.clamp(outward);
        inward = Setting.INWARD.clamp(inward);
    }

    public int get(Setting setting) {
        return switch (setting) {
            case DISTANCE -> distance;
            case OUTWARD -> outward;
            case INWARD -> inward;
        };
    }

    public PistonSettings with(Setting setting, int value) {
        return new PistonSettings(setting == Setting.DISTANCE ? value : distance, setting == Setting.OUTWARD ? value : outward,
                setting == Setting.INWARD ? value : inward, sticky);
    }

    public PistonSettings withSticky(boolean sticky) {
        return new PistonSettings(distance, outward, inward, sticky);
    }

    /** How many game ticks it takes to move by one block. */
    public int ticksPerBlock(boolean out) {
        return ticksPerBlock(out ? outward : inward);
    }

    public static int ticksPerBlock(int speed) {
        return TICKS_PER_BLOCK[speed - 1];
    }

    public static double blocksPerSecond(int speed) {
        return (double) TICKS_PER_SECOND / ticksPerBlock(speed);
    }
}
