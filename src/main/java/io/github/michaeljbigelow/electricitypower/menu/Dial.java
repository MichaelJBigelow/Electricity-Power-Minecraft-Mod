package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;

/**
 * Where the tick marks of the Dimmer Switch are. They are {@value #DEGREES_PER_STEP} degrees apart, from 0 percent at the lower
 * left over 50 percent at the top to 100 percent at the lower right. There is a gap at the bottom, like at a real knob.
 */
public final class Dial {
    public static final int DEGREES_PER_STEP = 30;
    private static final int MIDDLE_STEP = PowerLevel.STEPS / 2;

    private Dial() {
    }

    /** The angle of a tick mark in degrees, clockwise from the top. Negative on the left half. */
    public static int angle(int step) {
        return (step - MIDDLE_STEP) * DEGREES_PER_STEP;
    }

    /**
     * The step whose tick mark is closest to the direction from the middle of the dial to the mouse. In the gap at the bottom,
     * that is one of the two ends.
     *
     * @param x how far the mouse is to the right of the middle
     * @param y how far it is below the middle
     */
    public static int closestStep(double x, double y) {
        double angle = Math.toDegrees(Math.atan2(x, -y));
        return Math.clamp(Math.round(angle / DEGREES_PER_STEP) + MIDDLE_STEP, 0, PowerLevel.STEPS);
    }
}
