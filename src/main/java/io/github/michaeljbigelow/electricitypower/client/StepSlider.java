package io.github.michaeljbigelow.electricitypower.client;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** A slider for whole numbers, with a button for one step more or less on both sides. */
abstract class StepSlider extends AbstractSliderButton {
    static final int HEIGHT = 18;
    private static final int GAP = 2;

    private final String nameKey;
    private final int first;
    private final int last;
    /** The number that the server knows. */
    private final IntSupplier current;
    private final IntConsumer choose;
    private final Button less;
    private final Button more;

    /**
     * @param width that of the slider together with its buttons
     * @param nameKey what the number is for
     * @param lessKey what the button at the left does, for the narrator. It gets the name
     * @param moreKey the same for the button at the right
     * @param first the number at the left end
     * @param last the number at the right end
     * @param current reads the number that is set
     * @param choose sets a new one
     */
    StepSlider(int x, int y, int width, String nameKey, String lessKey, String moreKey, int first, int last,
            IntSupplier current, IntConsumer choose) {
        super(x + HEIGHT + GAP, y, width - 2 * (HEIGHT + GAP), HEIGHT, Component.empty(),
                (double) (current.getAsInt() - first) / (last - first));
        this.nameKey = nameKey;
        this.first = first;
        this.last = last;
        this.current = current;
        this.choose = choose;
        less = stepButton(x, "-", lessKey, -1);
        more = stepButton(x + width - HEIGHT, "+", moreKey, 1);
        updateMessage();
    }

    /** What the slider shows for a number. This is called before the constructor of a subclass runs. */
    protected abstract Component describe(int step);

    /** The number to go to when a button would lead beyond one of the ends. */
    protected int beyondTheEnd(int step) {
        return Math.clamp(step, first, last);
    }

    private Button stepButton(int x, String label, String narrationKey, int steps) {
        return Button.builder(Component.literal(label), button -> move(steps)).bounds(x, getY(), HEIGHT, HEIGHT)
                .createNarration(message -> Component.translatable(narrationKey, Component.translatable(nameKey))).build();
    }

    /** Adds the slider and its buttons to a screen, from left to right. */
    void addTo(Consumer<AbstractWidget> screen) {
        screen.accept(less);
        screen.accept(this);
        screen.accept(more);
    }

    /** Shows or hides the slider together with its buttons. */
    void show(boolean visible) {
        less.setVisible(visible);
        setVisible(visible);
        more.setVisible(visible);
    }

    private int step() {
        return first + (int) Math.round(value * (last - first));
    }

    private double valueOf(int step) {
        return (double) (step - first) / (last - first);
    }

    /** Some steps to the left or to the right. */
    private void move(int steps) {
        int step = step() + steps;
        setValue(valueOf(step < first || step > last ? beyondTheEnd(step) : step));
    }

    /** Shows the number of the server. Somebody else may have changed it. */
    void follow() {
        int step = current.getAsInt();
        if (!dragging && step != step()) {
            value = valueOf(step);
            updateMessage();
        }
    }

    /** The handle snaps to the closest step. */
    @Override
    protected void setValue(double newValue) {
        double steps = last - first;
        super.setValue(Math.round(Math.clamp(newValue, 0, 1) * steps) / steps);
    }

    @Override
    protected void applyValue() {
        choose.accept(step());
    }

    @Override
    protected void updateMessage() {
        setMessage(describe(step()));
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
