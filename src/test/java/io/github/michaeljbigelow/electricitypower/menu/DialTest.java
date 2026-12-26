package io.github.michaeljbigelow.electricitypower.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The knob of a dial snaps to the tick mark that is closest to the mouse. */
class DialTest {
    private static final Dial TIME = new Dial(Setting.TIME.first(), Setting.TIME.last());

    /** The step for a mouse at an angle in degrees, clockwise from the top. */
    private static int stepAt(Dial dial, double angle, double distance) {
        return dial.closestStep(Math.sin(Math.toRadians(angle)) * distance, -Math.cos(Math.toRadians(angle)) * distance);
    }

    @Test
    void everyTickMarkIsItsOwnClosest() {
        for (Dial dial : List.of(Dial.DIMMER, TIME)) {
            for (int step = dial.first(); step <= dial.last(); step++) {
                for (double distance : new double[] {1, 40, 500}) {
                    for (double off : new double[] {-14.9, 0, 14.9}) {
                        assertEquals(step, stepAt(dial, dial.angle(step) + off, distance), "step " + step + " and " + off + " degrees");
                    }
                }
            }
        }
    }

    @Test
    void halfIsAtTheTop() {
        assertEquals(5, Dial.DIMMER.closestStep(0, -10));
        assertEquals(2, Dial.DIMMER.closestStep(-10, 0));
        assertEquals(8, Dial.DIMMER.closestStep(10, 0));
    }

    @Test
    void gapAtTheBottomLeadsToTheCloserEnd() {
        for (Dial dial : List.of(Dial.DIMMER, TIME)) {
            assertEquals(dial.first(), stepAt(dial, -179, 40));
            assertEquals(dial.first(), stepAt(dial, -166, 40));
            assertEquals(dial.last(), stepAt(dial, 179, 40));
            assertEquals(dial.last(), stepAt(dial, 166, 40));
        }
    }

    @Test
    void bothEndsAreEquallyFarFromTheTop() {
        assertEquals(PowerLevel.STEPS, Dial.DIMMER.last());
        for (Dial dial : List.of(Dial.DIMMER, TIME)) {
            assertEquals(-150, dial.angle(dial.first()), 1e-9);
            assertEquals(150, dial.angle(dial.last()), 1e-9);
        }
    }
}
