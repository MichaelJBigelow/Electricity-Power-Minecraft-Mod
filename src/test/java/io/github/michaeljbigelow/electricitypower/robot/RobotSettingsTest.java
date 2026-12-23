package io.github.michaeljbigelow.electricitypower.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import org.junit.jupiter.api.Test;

final class RobotSettingsTest {
    private static final int MIDNIGHT = 0;
    private static final int NOON = 12 * 60;

    @Test
    void aNewMowerAlwaysWorks() {
        assertEquals(RobotMode.CONTINUOUS, RobotSettings.DEFAULT.mode());
        assertTrue(RobotSettings.DEFAULT.isActiveAt(MIDNIGHT));
        assertTrue(RobotSettings.DEFAULT.isActiveAt(NOON));
    }

    @Test
    void daytimeIsFromSixToSix() {
        RobotSettings settings = RobotSettings.DEFAULT.withMode(RobotMode.DAYTIME);
        assertFalse(settings.isActiveAt(6 * 60 - 1));
        assertTrue(settings.isActiveAt(6 * 60));
        assertTrue(settings.isActiveAt(18 * 60 - 1));
        assertFalse(settings.isActiveAt(18 * 60));
    }

    @Test
    void theScheduleCanGoPastMidnight() {
        // From 10 PM to 2 AM
        RobotSettings settings = RobotSettings.DEFAULT.withMode(RobotMode.SCHEDULE).withSchedule(new TimerSchedule(88, 8));
        assertTrue(settings.isActiveAt(MIDNIGHT));
        assertFalse(settings.isActiveAt(NOON));
    }

    @Test
    void otherModesKeepTheTimes() {
        TimerSchedule schedule = new TimerSchedule(1, 2);
        assertEquals(schedule, RobotSettings.DEFAULT.withSchedule(schedule).withMode(RobotMode.DAYTIME).schedule());
    }
}
