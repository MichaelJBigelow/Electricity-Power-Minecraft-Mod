package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.RobotMenu;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The dialog of a robot: what it is doing, a button for each mode, two sliders for the times of the schedule, and a
 * bar that shows when it works.
 */
public class RobotScreen<M extends RobotMenu> extends AbstractContainerScreen<M> {
    private static final String KEY = "container.electricitypower.robot.";
    public static final String BATTERY_KEY = KEY + "battery";
    public static final String STARTS_KEY = KEY + "starts";
    public static final String STOPS_KEY = KEY + "stops";
    /** The schedule starts and stops at the same time. */
    public static final String NEVER_KEY = KEY + "never";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/robot.png");
    private static final int TEXTURE_SIZE = 256;
    protected static final int TEXT_COLOR = 0xFF404040;
    private static final int WARNING_COLOR = 0xFFA02020;

    protected static final int LEFT = 8;
    private static final int STATUS_Y = 18;
    private static final int MODES_Y = 30;
    private static final int GAP = 2;
    private static final int BUTTON_HEIGHT = 18;
    private static final int STARTS_Y = 53;
    private static final int STOPS_Y = 86;
    /** From a line of text to the slider below it. */
    private static final int TEXT_HEIGHT = 11;
    /** In the middle of the space for the sliders. */
    private static final int EXPLANATION_Y = 70;
    /** It has to be at the same place in the texture. */
    private static final int BAR_Y = 121;
    private static final int NOW_Y = 151;

    private final Map<RobotMode, Button> modes = new EnumMap<>(RobotMode.class);
    /** The name of the robot in the registry. */
    private final String robot;
    private TimeSlider startsSlider;
    private TimeSlider stopsSlider;

    public RobotScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        robot = BuiltInRegistries.MENU.getKey(menu.getType()).getPath();
    }

    /** The name of a mode on its button. */
    public static String nameKey(RobotMode mode) {
        return KEY + "mode." + mode.getSerializedName();
    }

    /** What a mode does. The schedule needs no explanation, because its times are there instead. */
    public static String explanationKey(String robot, RobotMode mode) {
        return "container.electricitypower." + robot + ".mode." + mode.getSerializedName();
    }

    /** Whether everything is there. A robot can have another page. */
    protected boolean showsSettings() {
        return true;
    }

    protected Identifier background() {
        return BACKGROUND;
    }

    @Override
    protected void init() {
        super.init();
        int count = RobotMode.values().length;
        int width = (imageWidth - 2 * LEFT - (count - 1) * GAP) / count;
        for (RobotMode mode : RobotMode.values()) {
            modes.put(mode, addRenderableWidget(Button.builder(Component.translatable(nameKey(mode)),
                            button -> press(RobotMenu.modeButton(mode)))
                    .bounds(leftPos + LEFT + mode.ordinal() * (width + GAP), topPos + MODES_Y, width, BUTTON_HEIGHT).build()));
        }
        startsSlider = addTime(STARTS_Y, STARTS_KEY, TimerSchedule::on, RobotMenu::startButton);
        stopsSlider = addTime(STOPS_Y, STOPS_KEY, TimerSchedule::off, RobotMenu::stopButton);
        follow();
    }

    private TimeSlider addTime(int y, String nameKey, ToIntFunction<TimerSchedule> time, IntUnaryOperator buttonOf) {
        TimeSlider slider = new TimeSlider(leftPos + LEFT, topPos + y + TEXT_HEIGHT, imageWidth - 2 * LEFT, nameKey,
                () -> time.applyAsInt(menu.settings().schedule()), step -> press(buttonOf.applyAsInt(step)));
        slider.addTo(this::addRenderableWidget);
        return slider;
    }

    private void press(int button) {
        if (menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
        follow();
    }

    private boolean hasSchedule() {
        return menu.settings().mode() == RobotMode.SCHEDULE;
    }

    /** Shows the settings of the server. Somebody else may have changed them. */
    protected void follow() {
        // The button of the current mode looks pressed.
        modes.forEach((mode, button) -> {
            button.active = menu.settings().mode() != mode;
            button.setVisible(showsSettings());
        });
        for (TimeSlider slider : new TimeSlider[] {startsSlider, stopsSlider}) {
            slider.show(showsSettings() && hasSchedule());
            slider.follow();
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        follow();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, background(), leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** The settings have no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        Component battery = Component.translatable(BATTERY_KEY, menu.charge());
        graphics.text(font, battery, imageWidth - LEFT - font.width(battery), titleLabelY, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(menu.status().key(robot)), LEFT, STATUS_Y,
                menu.status().isProblem() ? WARNING_COLOR : TEXT_COLOR, false);
        if (showsSettings()) {
            extractSettings(graphics);
        }
    }

    private void extractSettings(GuiGraphicsExtractor graphics) {
        if (hasSchedule()) {
            graphics.text(font, Component.translatable(STARTS_KEY), LEFT, STARTS_Y, TEXT_COLOR, false);
            graphics.text(font, Component.translatable(STOPS_KEY), LEFT, STOPS_Y, TEXT_COLOR, false);
        } else {
            graphics.textWithWordWrap(font, Component.translatable(explanationKey(robot, menu.settings().mode())), LEFT, EXPLANATION_Y,
                    imageWidth - 2 * LEFT, TEXT_COLOR, false);
        }
        DayBar.extract(graphics, font, LEFT, BAR_Y, menu.settings()::isActiveAt, menu.minuteOfDay());
        boolean never = hasSchedule() && menu.settings().schedule().isNeverOn();
        graphics.text(font, never ? Component.translatable(NEVER_KEY)
                        : Component.translatable(AutomaticTimerScreen.NOW_KEY, DayBar.describeTime(menu.minuteOfDay())),
                LEFT, NOW_Y, TEXT_COLOR, false);
    }
}
