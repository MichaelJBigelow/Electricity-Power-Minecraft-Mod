package io.github.michaeljbigelow.electricitypower.timer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TimerScheduleTest {
    private static int time(int hour, int minute) {
        return hour * 60 + minute;
    }

    @Test
    void theClockStartsAtSixInTheMorning() {
        assertEquals(time(6, 0), TimerSchedule.minuteOfDay(0));
        assertEquals(time(12, 0), TimerSchedule.minuteOfDay(6000));
        assertEquals(time(0, 0), TimerSchedule.minuteOfDay(18000));
        assertEquals(time(5, 59), TimerSchedule.minuteOfDay(23999));
        assertEquals(time(12, 0), TimerSchedule.minuteOfDay(6000 + 24_000L * 1_000_000));
        assertEquals(time(5, 59), TimerSchedule.minuteOfDay(-1));
    }

    @Test
    void theDefaultIsOnAtNight() {
        TimerSchedule schedule = TimerSchedule.DEFAULT;
        assertFalse(schedule.isOnAt(time(17, 59)));
        assertTrue(schedule.isOnAt(time(18, 0)));
        assertTrue(schedule.isOnAt(time(23, 59)));
        assertTrue(schedule.isOnAt(time(0, 0)));
        assertTrue(schedule.isOnAt(time(5, 59)));
        assertFalse(schedule.isOnAt(time(6, 0)));
        assertFalse(schedule.isOnAt(time(12, 0)));
    }

    /** Every pair of times is on for exactly as many minutes as there are from the first time to the second one. */
    @Test
    void everyScheduleIsOnBetweenItsTimes() {
        for (int on = 0; on < TimerSchedule.STEPS; on++) {
            for (int off = 0; off < TimerSchedule.STEPS; off++) {
                TimerSchedule schedule = new TimerSchedule(on, off);
                boolean[] expected = new boolean[TimerSchedule.STEPS];
                for (int step = on; step != off; step = (step + 1) % TimerSchedule.STEPS) {
                    expected[step] = true;
                }
                for (int step = 0; step < TimerSchedule.STEPS; step++) {
                    int minute = step * TimerSchedule.MINUTES_PER_STEP;
                    assertEquals(expected[step], schedule.isOnAt(minute), schedule + " at " + minute);
                    assertEquals(expected[step], schedule.isOnAt(minute + TimerSchedule.MINUTES_PER_STEP - 1));
                }
                assertEquals(on == off, schedule.isNeverOn());
            }
        }
    }

    @Test
    void wrongStepsAreCorrected() {
        assertEquals(new TimerSchedule(1, 95), new TimerSchedule(97, -1));
    }
}
