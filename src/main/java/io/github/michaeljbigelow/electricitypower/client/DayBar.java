package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.Locale;
import java.util.function.IntPredicate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * A bar that shows a whole day, with midnight at both ends. The sky in it is a part of the background of the dialog. Below that,
 * a strip shows when something is on.
 */
public final class DayBar {
    private static final String KEY = "container.electricitypower.automatic_timer.";
    public static final String AM_KEY = KEY + "am";
    public static final String PM_KEY = KEY + "pm";
    /** The same without minutes, for the labels below the bar. */
    public static final String HOUR_AM_KEY = KEY + "hour_am";
    public static final String HOUR_PM_KEY = KEY + "hour_pm";

    private static final int WIDTH = 160;
    private static final int MINUTES_PER_PIXEL = TimerSchedule.MINUTES_PER_DAY / WIDTH;
    private static final int SKY_HEIGHT = 9;
    private static final int STRIP_HEIGHT = 5;
    private static final int STRIP_ON_COLOR = 0xFFD9722E;
    private static final int STRIP_OFF_COLOR = 0xFF4A4C52;
    private static final int NOW_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR = 0xFF404040;
    /** From the top of the bar to the labels. */
    private static final int LABELS = 18;

    private DayBar() {
    }

    /**
     * Draws everything but the sky.
     *
     * @param isOnAt whether it is on at a minute of the day
     * @param now the time in the world, in minutes since midnight
     */
    static void extract(GuiGraphicsExtractor graphics, Font font, int left, int top, IntPredicate isOnAt, int now) {
        int strip = top + SKY_HEIGHT;
        for (int x = 0; x < WIDTH; x++) {
            graphics.fill(left + x, strip, left + x + 1, strip + STRIP_HEIGHT,
                    isOnAt.test(x * MINUTES_PER_PIXEL) ? STRIP_ON_COLOR : STRIP_OFF_COLOR);
        }
        int nowX = left + now / MINUTES_PER_PIXEL;
        graphics.fill(nowX, top - 2, nowX + 1, strip + STRIP_HEIGHT + 2, NOW_COLOR);
        for (int hour : new int[] {6, 12, 18}) {
            Component label = Component.translatable(hour < 12 ? HOUR_AM_KEY : HOUR_PM_KEY, onTwelveHourClock(hour));
            graphics.text(font, label, left + hour * 60 / MINUTES_PER_PIXEL - font.width(label) / 2, top + LABELS, TEXT_COLOR, false);
        }
    }

    /** For example "6:45 PM". */
    static Component describeTime(int minuteOfDay) {
        int hour = minuteOfDay / 60;
        return Component.translatable(hour < 12 ? AM_KEY : PM_KEY, onTwelveHourClock(hour),
                String.format(Locale.ROOT, "%02d", minuteOfDay % 60));
    }

    private static int onTwelveHourClock(int hour) {
        return hour % 12 == 0 ? 12 : hour % 12;
    }
}
