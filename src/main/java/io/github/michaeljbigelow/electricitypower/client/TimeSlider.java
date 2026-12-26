package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.chat.Component;

/**
 * A slider for a time of the day, with a button for a quarter of an hour more or less on both sides. It goes from midnight to a
 * quarter of an hour before the next midnight.
 */
public final class TimeSlider extends StepSlider {
    private static final String KEY = "container.electricitypower.automatic_timer.";
    public static final String EARLIER_KEY = KEY + "earlier";
    public static final String LATER_KEY = KEY + "later";

    /**
     * @param width that of the slider together with its buttons
     * @param nameKey what the time is for
     * @param current reads the step of the {@link TimerSchedule} that is set
     * @param choose sets a new one
     */
    TimeSlider(int x, int y, int width, String nameKey, IntSupplier current, IntConsumer choose) {
        super(x, y, width, nameKey, EARLIER_KEY, LATER_KEY, 0, TimerSchedule.STEPS - 1, current, choose);
    }

    @Override
    protected Component describe(int step) {
        return DayBar.describeTime(step * TimerSchedule.MINUTES_PER_STEP);
    }

    /** Behind the last step, the day starts again. */
    @Override
    protected int beyondTheEnd(int step) {
        return Math.floorMod(step, TimerSchedule.STEPS);
    }
}
