package io.github.michaeljbigelow.electricitypower.power.core;

/**
 * How much of the full power arrives at a node. A dimmer lowers it for everything behind it. See the rule about dimmed power
 * in {@code docs/power-network.md}.
 *
 * <p>Inside of the network, a level is a number of hundredths of a percent, so that several dimmers in a row are exact enough.
 * Blocks only see it in {@link #STEPS steps}.
 */
public final class PowerLevel {
    /** The level of power that no dimmer has lowered. */
    public static final int FULL = 10_000;
    /** The full power in the steps that blocks use. A step is as big as one of a Dimmer Switch. */
    public static final int STEPS = 10;

    private static final int PERCENT = 100;

    private PowerLevel() {
    }

    /** The level behind a node that lets a part of the power through. It never gets down to 0, because power still arrives. */
    static int behind(int level, int percent) {
        return Math.max(1, level * percent / PERCENT);
    }

    /** The level in steps from 1 to {@link #STEPS}, rounded up. 0 only without any power. */
    public static int steps(int level) {
        return Math.ceilDiv(level * STEPS, FULL);
    }

    /** What an appliance uses at the given level if it uses {@code watts} at full power, rounded up. */
    public static long scale(long watts, int level) {
        return Math.ceilDiv(watts * level, FULL);
    }
}
