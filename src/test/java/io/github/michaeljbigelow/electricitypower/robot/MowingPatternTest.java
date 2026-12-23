package io.github.michaeljbigelow.electricitypower.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class MowingPatternTest {
    private static List<Integer> cell(int step) {
        return List.of(MowingPattern.x(step), MowingPattern.z(step));
    }

    @Test
    void oneWayCoversTwentyByTwentyBlocks() {
        Set<List<Integer>> cells = new HashSet<>();
        for (int step = 0; step < MowingPattern.CELLS; step++) {
            assertTrue(MowingPattern.contains(MowingPattern.x(step), MowingPattern.z(step)), "step " + step + " is outside");
            cells.add(cell(step));
        }
        assertEquals(400, cells.size());
    }

    @Test
    void everyStepIsNextToTheOneBefore() {
        for (int step = 0; step < MowingPattern.STEPS; step++) {
            int next = MowingPattern.next(step);
            int distance = Math.abs(MowingPattern.x(next) - MowingPattern.x(step)) + Math.abs(MowingPattern.z(next) - MowingPattern.z(step));
            assertTrue(distance <= 1, "jumps from " + cell(step) + " to " + cell(next));
        }
    }

    @Test
    void theLawnIsAroundTheMower() {
        assertTrue(MowingPattern.contains(0, 0));
        assertTrue(MowingPattern.contains(-10, 9));
        assertFalse(MowingPattern.contains(10, 0));
        assertFalse(MowingPattern.contains(0, -11));
    }
}
