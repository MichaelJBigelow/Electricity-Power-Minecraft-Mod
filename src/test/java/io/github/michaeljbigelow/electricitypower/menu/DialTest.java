package io.github.michaeljbigelow.electricitypower.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import org.junit.jupiter.api.Test;

/** The dial of the Dimmer Switch snaps to the tick mark that is closest to the mouse. */
class DialTest {
    /** The step for a mouse at an angle in degrees, clockwise from the top. */
    private static int stepAt(double angle, double distance) {
        return Dial.closestStep(Math.sin(Math.toRadians(angle)) * distance, -Math.cos(Math.toRadians(angle)) * distance);
    }

    @Test
    void everyTickMarkIsItsOwnClosest() {
        for (int step = 0; step <= PowerLevel.STEPS; step++) {
            for (double distance : new double[] {1, 40, 500}) {
                for (double off : new double[] {-14.9, 0, 14.9}) {
                    assertEquals(step, stepAt(Dial.angle(step) + off, distance), "step " + step + " and " + off + " degrees");
                }
            }
        }
    }

    @Test
    void halfIsAtTheTop() {
        assertEquals(5, Dial.closestStep(0, -10));
        assertEquals(2, Dial.closestStep(-10, 0));
        assertEquals(8, Dial.closestStep(10, 0));
    }

    @Test
    void gapAtTheBottomLeadsToTheCloserEnd() {
        assertEquals(0, stepAt(-179, 40));
        assertEquals(0, stepAt(-166, 40));
        assertEquals(PowerLevel.STEPS, stepAt(179, 40));
        assertEquals(PowerLevel.STEPS, stepAt(166, 40));
    }
}
