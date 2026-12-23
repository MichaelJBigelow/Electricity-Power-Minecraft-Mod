package io.github.michaeljbigelow.electricitypower.timer;

/**
 * When an Automatic Timer lets power through. The day is divided into {@value #STEPS} steps of a quarter of an hour, and step 0
 * is midnight.
 *
 * @param on the step at which it turns on
 * @param off the step at which it turns off; if it is the same one, the timer never turns on
 */
public record TimerSchedule(int on, int off) {
    public static final int STEPS = 96;
    public static final int MINUTES_PER_DAY = 24 * 60;
    public static final int MINUTES_PER_STEP = MINUTES_PER_DAY / STEPS;

    private static final int TICKS_PER_DAY = 24_000;
    /** The clock of the game starts at 6 in the morning. */
    private static final int TICKS_AT_START = TICKS_PER_DAY / 4;

    /** On from 6 PM to 6 AM, which is right for the lights around a house. */
    public static final TimerSchedule DEFAULT = new TimerSchedule(STEPS * 3 / 4, STEPS / 4);

    public TimerSchedule {
        on = Math.floorMod(on, STEPS);
        off = Math.floorMod(off, STEPS);
    }

    /** The minutes since midnight. */
    public static int minuteOfDay(long clockTicks) {
        return (int) (Math.floorMod(clockTicks + TICKS_AT_START, TICKS_PER_DAY) * (long) MINUTES_PER_DAY / TICKS_PER_DAY);
    }

    /** Whether power gets through at a time of the day. This also works if midnight is in between. */
    public boolean isOnAt(int minuteOfDay) {
        return Math.floorMod(minuteOfDay - on * MINUTES_PER_STEP, MINUTES_PER_DAY)
                < Math.floorMod(off - on, STEPS) * MINUTES_PER_STEP;
    }

    /** Whether both times are the same, so that the timer never turns on. */
    public boolean isNeverOn() {
        return on == off;
    }
}
