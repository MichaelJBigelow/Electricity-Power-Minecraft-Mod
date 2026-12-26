package io.github.michaeljbigelow.electricitypower.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SensorSettingsTest {
    private static final BlockPos POS = new BlockPos(10, 60, -20);

    @Test
    void theDialGoesFromTheShortestToTheLongestTime() {
        assertEquals(10, Setting.TIME.last() - Setting.TIME.first() + 1);
        for (int time = Setting.TIME.first(); time < Setting.TIME.last(); time++) {
            assertTrue(SensorSettings.secondsAt(time) < SensorSettings.secondsAt(time + 1));
        }
        assertEquals(20 * SensorSettings.secondsAt(3), SensorSettings.DEFAULT.ticks());
    }

    @Test
    void wrongNumbersAreCorrected() {
        assertEquals(new SensorSettings(1, 1, 0, 0), new SensorSettings(0, 0, -1, -100));
        assertEquals(new SensorSettings(10, 16, 8, 8), new SensorSettings(11, 17, 9, 1000));
        assertEquals(SensorSettings.MIN_REACH, new SensorSettings(1, 0, 0, 0).reach());
        assertEquals(SensorSettings.MAX_REACH, new SensorSettings(1, 100, 100, 100).reach());
    }

    @Test
    void oneNumberCanBeChanged() {
        for (Setting setting : Setting.values()) {
            SensorSettings changed = SensorSettings.DEFAULT.with(setting, setting.last());
            for (Setting other : Setting.values()) {
                assertEquals(other == setting ? setting.last() : SensorSettings.DEFAULT.get(other), changed.get(other));
            }
        }
    }

    /** It ends at the front, whatever the direction is. */
    @Test
    void theSpaceIsInFrontOfTheBlock() {
        SensorSettings settings = new SensorSettings(1, 5, 2, 1);
        assertEquals(new AABB(5, 59, -25, 16, 63, -20), settings.space(POS, Direction.NORTH));
        assertEquals(new AABB(5, 59, -19, 16, 63, -14), settings.space(POS, Direction.SOUTH));
        assertEquals(new AABB(11, 59, -25, 16, 63, -14), settings.space(POS, Direction.EAST));
        assertEquals(new AABB(5, 59, -25, 10, 63, -14), settings.space(POS, Direction.WEST));
    }

    @Test
    void theViewIsAsWideAsItIsLong() {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            Vec3 middle = Vec3.atCenterOf(POS).relative(front, 0.5);
            for (Direction side : new Direction[] {front.getClockWise(), front.getCounterClockWise()}) {
                assertTrue(SensorSettings.isInView(POS, front, middle.relative(front, 3).relative(side, 3.4)));
                assertFalse(SensorSettings.isInView(POS, front, middle.relative(front, 3).relative(side, 3.6)));
            }
            assertFalse(SensorSettings.isInView(POS, front, middle.relative(front, -0.1)));
        }
    }
}
