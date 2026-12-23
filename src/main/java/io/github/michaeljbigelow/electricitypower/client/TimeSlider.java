package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * A slider for a time of the day, with a button for a quarter of an hour more or less on both sides. It goes from midnight to a
 * quarter of an hour before the next midnight.
 */
public final class TimeSlider extends AbstractSliderButton {
    private static final String KEY = "container.electricitypower.automatic_timer.";
    public static final String EARLIER_KEY = KEY + "earlier";
    public static final String LATER_KEY = KEY + "later";

    static final int HEIGHT = 18;
    private static final int GAP = 2;
    private static final double LAST_STEP = TimerSchedule.STEPS - 1;

    private final String nameKey;
    /** The time that the server knows. */
    private final IntSupplier current;
    private final IntConsumer choose;
    private final Button earlier;
    private final Button later;

    /**
     * @param width that of the slider together with its buttons
     * @param nameKey what the time is for
     * @param current reads the step of the {@link TimerSchedule} that is set
     * @param choose sets a new one
     */
    TimeSlider(int x, int y, int width, String nameKey, IntSupplier current, IntConsumer choose) {
        super(x + HEIGHT + GAP, y, width - 2 * (HEIGHT + GAP), HEIGHT, Component.empty(), current.getAsInt() / LAST_STEP);
        this.nameKey = nameKey;
        this.current = current;
        this.choose = choose;
        earlier = stepButton(x, "-", EARLIER_KEY, -1);
        later = stepButton(x + width - HEIGHT, "+", LATER_KEY, 1);
        updateMessage();
    }

    private Button stepButton(int x, String label, String narrationKey, int steps) {
        return Button.builder(Component.literal(label), button -> move(steps)).bounds(x, getY(), HEIGHT, HEIGHT)
                .createNarration(message -> Component.translatable(narrationKey, Component.translatable(nameKey))).build();
    }

    /** Adds the slider and its buttons to a screen, from left to right. */
    void addTo(Consumer<AbstractWidget> screen) {
        screen.accept(earlier);
        screen.accept(this);
        screen.accept(later);
    }

    /** Shows or hides the slider together with its buttons. */
    void show(boolean visible) {
        earlier.setVisible(visible);
        setVisible(visible);
        later.setVisible(visible);
    }

    private int step() {
        return (int) Math.round(value * LAST_STEP);
    }

    /** Some steps to the left or to the right. Behind the last step, the day starts again. */
    private void move(int steps) {
        setValue(Math.floorMod(step() + steps, TimerSchedule.STEPS) / LAST_STEP);
    }

    /** Shows the time of the server. Somebody else may have changed it. */
    void follow() {
        int step = current.getAsInt();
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
        choose.accept(step());
    }

    @Override
    protected void updateMessage() {
        setMessage(DayBar.describeTime(step() * TimerSchedule.MINUTES_PER_STEP));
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
        return Component.translatable("gui.narrate.slider", Component.translatable(nameKey).append(" ").append(getMessage()));
    }
}
