package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;

/**
 * Where the tick marks of a dial are. They are spread evenly over {@value #SWEEP} degrees, from the first one at the lower left
 * over the top to the last one at the lower right. There is a gap at the bottom, like at a real knob.
 *
 * @param first the number of the first tick mark
 * @param last the number of the last one
 */
public record Dial(int first, int last) {
    /** The Dimmer Switch has one for every 10 percent, from 0 percent on. */
    public static final Dial DIMMER = new Dial(0, PowerLevel.STEPS);

    private static final int SWEEP = 300;

    private double degreesPerStep() {
        return (double) SWEEP / (last - first);
    }

    /** The angle of a tick mark in degrees, clockwise from the top. Negative on the left half. */
    public double angle(int step) {
        return (step - first) * degreesPerStep() - SWEEP / 2.0;
    }

    /** The closest number that has a tick mark. */
    public int clamp(int step) {
        return Math.clamp(step, first, last);
    }

    /**
     * The step whose tick mark is closest to the direction from the middle of the dial to the mouse. In the gap at the bottom,
     * that is one of the two ends.
     *
     * @param x how far the mouse is to the right of the middle
     * @param y how far it is below the middle
     */
    public int closestStep(double x, double y) {
        double angle = Math.toDegrees(Math.atan2(x, -y));
        return clamp(first + (int) Math.round((angle + SWEEP / 2.0) / degreesPerStep()));
    }
}
