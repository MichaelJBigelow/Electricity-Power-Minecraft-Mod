package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.AutomaticTimerMenu;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.Locale;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The dialog of the Automatic Timer: a slider for each of the two times, with buttons for a quarter of an hour more or less, and a
 * bar that shows the whole day.
 */
public class AutomaticTimerScreen extends AbstractContainerScreen<AutomaticTimerMenu> {
    private static final String KEY = "container.electricitypower.automatic_timer.";
    public static final String TURNS_ON_KEY = KEY + "turns_on";
    public static final String TURNS_OFF_KEY = KEY + "turns_off";
    public static final String AM_KEY = KEY + "am";
    public static final String PM_KEY = KEY + "pm";
    /** The same without minutes, for the labels below the bar. */
    public static final String HOUR_AM_KEY = KEY + "hour_am";
    public static final String HOUR_PM_KEY = KEY + "hour_pm";
    public static final String EARLIER_KEY = KEY + "earlier";
    public static final String LATER_KEY = KEY + "later";
    public static final String NOW_KEY = KEY + "now";
    public static final String ON_KEY = KEY + "on";
    public static final String OFF_KEY = KEY + "off";
    public static final String NEVER_ON_KEY = KEY + "never_on";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/automatic_timer.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;

    private static final int LEFT = 8;
    private static final int BUTTON_SIZE = 18;
    private static final int GAP = 2;
    private static final int ON_Y = 20;
    private static final int OFF_Y = 54;
    /** From a line of text to the slider below it. */
    private static final int TEXT_HEIGHT = 11;

    /** The bar with the sky. It has to be at the same place in the texture, and midnight is at both ends. */
    private static final int BAR_Y = 92;
    private static final int BAR_WIDTH = 160;
    private static final int SKY_HEIGHT = 9;
    /** The strip below the sky shows when power gets through. */
    private static final int STRIP_HEIGHT = 5;
    private static final int STRIP_ON_COLOR = 0xFFD9722E;
    private static final int STRIP_OFF_COLOR = 0xFF4A4C52;
    private static final int NOW_COLOR = 0xFFFFFFFF;
    private static final int HOUR_LABELS_Y = 110;
    private static final int NOW_Y = 129;
    private static final int STATUS_Y = 143;

    private TimeSlider onSlider;
    private TimeSlider offSlider;

    public AutomaticTimerScreen(AutomaticTimerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        onSlider = addTime(ON_Y, TURNS_ON_KEY, TimerSchedule::on, AutomaticTimerMenu::onButton);
        offSlider = addTime(OFF_Y, TURNS_OFF_KEY, TimerSchedule::off, AutomaticTimerMenu::offButton);
        setInitialFocus(onSlider);
    }

    /** One of the two times: a button, the slider and another button. */
    private TimeSlider addTime(int y, String nameKey, ToIntFunction<TimerSchedule> time, IntUnaryOperator buttonOf) {
        TimeSlider slider = new TimeSlider(leftPos + LEFT + BUTTON_SIZE + GAP, topPos + y + TEXT_HEIGHT,
                imageWidth - 2 * (LEFT + BUTTON_SIZE + GAP), nameKey, time, buttonOf);
        addStepButton(LEFT, y, "-", EARLIER_KEY, nameKey, () -> slider.move(-1));
        addRenderableWidget(slider);
        addStepButton(imageWidth - LEFT - BUTTON_SIZE, y, "+", LATER_KEY, nameKey, () -> slider.move(1));
        return slider;
    }

    private void addStepButton(int x, int y, String label, String narrationKey, String nameKey, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> action.run())
                .bounds(leftPos + x, topPos + y + TEXT_HEIGHT, BUTTON_SIZE, BUTTON_SIZE)
                .createNarration(message -> Component.translatable(narrationKey, Component.translatable(nameKey))).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        onSlider.follow();
        offSlider.follow();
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

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(TURNS_ON_KEY), LEFT, ON_Y, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(TURNS_OFF_KEY), LEFT, OFF_Y, TEXT_COLOR, false);

        TimerSchedule schedule = menu.schedule();
        int minutesPerPixel = TimerSchedule.MINUTES_PER_DAY / BAR_WIDTH;
        for (int x = 0; x < BAR_WIDTH; x++) {
            graphics.fill(LEFT + x, BAR_Y + SKY_HEIGHT, LEFT + x + 1, BAR_Y + SKY_HEIGHT + STRIP_HEIGHT,
                    schedule.isOnAt(x * minutesPerPixel) ? STRIP_ON_COLOR : STRIP_OFF_COLOR);
        }
        int now = LEFT + menu.minuteOfDay() / minutesPerPixel;
        graphics.fill(now, BAR_Y - 2, now + 1, BAR_Y + SKY_HEIGHT + STRIP_HEIGHT + 2, NOW_COLOR);
        for (int hour : new int[] {6, 12, 18}) {
            Component label = Component.translatable(hour < 12 ? HOUR_AM_KEY : HOUR_PM_KEY, onTwelveHourClock(hour));
            graphics.text(font, label, LEFT + hour * 60 / minutesPerPixel - font.width(label) / 2, HOUR_LABELS_Y, TEXT_COLOR, false);
        }

        graphics.text(font, Component.translatable(NOW_KEY, describeTime(menu.minuteOfDay())), LEFT, NOW_Y, TEXT_COLOR, false);
        graphics.text(font, describeStatus(schedule), LEFT, STATUS_Y, TEXT_COLOR, false);
    }

    private Component describeStatus(TimerSchedule schedule) {
        if (schedule.isNeverOn()) {
            return Component.translatable(NEVER_ON_KEY);
        }
        boolean on = schedule.isOnAt(menu.minuteOfDay());
        return Component.translatable(on ? ON_KEY : OFF_KEY,
                describeTime((on ? schedule.off() : schedule.on()) * TimerSchedule.MINUTES_PER_STEP));
    }

    /** Goes from midnight to a quarter of an hour before the next midnight. */
    private final class TimeSlider extends AbstractSliderButton {
        private static final double LAST_STEP = TimerSchedule.STEPS - 1;
        private final String nameKey;
        /** Reads the time that this slider is for. */
        private final ToIntFunction<TimerSchedule> time;
        /** The button of the menu for a step. */
        private final IntUnaryOperator buttonOf;

        TimeSlider(int x, int y, int width, String nameKey, ToIntFunction<TimerSchedule> time, IntUnaryOperator buttonOf) {
            super(x, y, width, BUTTON_SIZE, Component.empty(), time.applyAsInt(menu.schedule()) / LAST_STEP);
            this.nameKey = nameKey;
            this.time = time;
            this.buttonOf = buttonOf;
            updateMessage();
        }

        private int step() {
            return (int) Math.round(value * LAST_STEP);
        }

        /** One step to the left or to the right. Behind the last step, the day starts again. */
        void move(int steps) {
            setValue(Math.floorMod(step() + steps, TimerSchedule.STEPS) / LAST_STEP);
        }

        /** Shows the time of the server. Somebody else may have changed it. */
        void follow() {
            int step = time.applyAsInt(menu.schedule());
            if (!dragging && step != step()) {
                value = step / LAST_STEP;
                updateMessage();
            }
        }

        /** The handle snaps to the closest step. */
        @Override
        protected void setValue(double newValue) {
            super.setValue(Math.round(Math.clamp(newValue, 0, 1) * LAST_STEP) / LAST_STEP);
        }

        @Override
        protected void applyValue() {
            int button = buttonOf.applyAsInt(step());
            if (menu.clickMenuButton(minecraft.player, button)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
            }
        }

        @Override
        protected void updateMessage() {
            setMessage(describeTime(step() * TimerSchedule.MINUTES_PER_STEP));
        }

        /** Left and right are a whole step, and not only a pixel. */
        @Override
        public boolean keyPressed(KeyEvent event) {
            if (canChangeValue && (event.isLeft() || event.isRight())) {
                move(event.isRight() ? 1 : -1);
                return true;
            }
            return super.keyPressed(event);
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return Component.translatable("gui.narrate.slider",
                    Component.translatable(nameKey).append(" ").append(getMessage()));
        }
    }
}
