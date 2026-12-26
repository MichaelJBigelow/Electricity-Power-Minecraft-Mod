package io.github.michaeljbigelow.electricitypower.piston;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.piston.PistonSettings.Setting;
import org.junit.jupiter.api.Test;

class PistonSettingsTest {
    @Test
    void higherSpeedsAreFaster() {
        for (int speed = 1; speed < PistonSettings.SPEEDS; speed++) {
            assertTrue(PistonSettings.blocksPerSecond(speed) < PistonSettings.blocksPerSecond(speed + 1), "speed " + speed);
        }
        assertEquals(0.25, PistonSettings.blocksPerSecond(1));
        assertEquals(10, PistonSettings.blocksPerSecond(PistonSettings.SPEEDS));
    }

    /** The game limits how far a piston can push an entity per tick. */
    @Test
    void neverMovesMoreThanHalfABlockPerTick() {
        assertTrue(PistonSettings.ticksPerBlock(PistonSettings.SPEEDS) >= 2);
    }

    @Test
    void theTwoSpeedsAreIndependent() {
        PistonSettings settings = PistonSettings.DEFAULT.with(Setting.OUTWARD, 1).with(Setting.INWARD, 4);
        assertEquals(80, settings.ticksPerBlock(true));
        assertEquals(10, settings.ticksPerBlock(false));
    }

    @Test
    void wrongNumbersAreCorrected() {
        assertEquals(new PistonSettings(1, 1, 1), new PistonSettings(0, -3, 0));
        assertEquals(new PistonSettings(5, PistonSettings.SPEEDS, PistonSettings.SPEEDS), new PistonSettings(6, 100, 100));
        assertFalse(Setting.DISTANCE.allows(0));
        assertTrue(Setting.DISTANCE.allows(5));
        assertFalse(Setting.DISTANCE.allows(6));
    }

    @Test
    void theSwitchIsIndependentOfTheNumbers() {
        assertFalse(PistonSettings.DEFAULT.sticky());
        PistonSettings sticky = new PistonSettings(2, 3, 4).withSticky(true);
        assertEquals(new PistonSettings(2, 3, 4, true), sticky);
        assertTrue(sticky.with(Setting.DISTANCE, 5).sticky());
    }

    @Test
    void oneNumberCanBeChanged() {
        PistonSettings settings = new PistonSettings(2, 3, 4);
        for (Setting setting : Setting.values()) {
            PistonSettings changed = settings.with(setting, 5);
            for (Setting other : Setting.values()) {
                assertEquals(other == setting ? 5 : settings.get(other), changed.get(other));
            }
        }
    }
}
