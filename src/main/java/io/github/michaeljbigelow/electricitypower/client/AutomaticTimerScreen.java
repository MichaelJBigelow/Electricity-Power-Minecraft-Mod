package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.AutomaticTimerMenu;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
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
    public static final String NOW_KEY = KEY + "now";
    public static final String ON_KEY = KEY + "on";
    public static final String OFF_KEY = KEY + "off";
    public static final String NEVER_ON_KEY = KEY + "never_on";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/automatic_timer.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;

    private static final int LEFT = 8;
    private static final int ON_Y = 20;
    private static final int OFF_Y = 54;
    /** From a line of text to the slider below it. */
    private static final int TEXT_HEIGHT = 11;

    /** It has to be at the same place in the texture. */
    private static final int BAR_Y = 92;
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
        TimeSlider slider = new TimeSlider(leftPos + LEFT, topPos + y + TEXT_HEIGHT, imageWidth - 2 * LEFT, nameKey,
                () -> time.applyAsInt(menu.schedule()), step -> press(buttonOf.applyAsInt(step)));
        slider.addTo(this::addRenderableWidget);
        return slider;
    }

    private void press(int button) {
        if (menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        onSlider.follow();
        offSlider.follow();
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
        DayBar.extract(graphics, font, LEFT, BAR_Y, schedule::isOnAt, menu.minuteOfDay());
        graphics.text(font, Component.translatable(NOW_KEY, DayBar.describeTime(menu.minuteOfDay())), LEFT, NOW_Y, TEXT_COLOR, false);
        graphics.text(font, describeStatus(schedule), LEFT, STATUS_Y, TEXT_COLOR, false);
    }

    private Component describeStatus(TimerSchedule schedule) {
        if (schedule.isNeverOn()) {
            return Component.translatable(NEVER_ON_KEY);
        }
        boolean on = schedule.isOnAt(menu.minuteOfDay());
        return Component.translatable(on ? ON_KEY : OFF_KEY,
                DayBar.describeTime((on ? schedule.off() : schedule.on()) * TimerSchedule.MINUTES_PER_STEP));
    }
}
