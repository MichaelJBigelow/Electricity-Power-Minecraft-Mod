package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.menu.Dial;
import io.github.michaeljbigelow.electricitypower.menu.MotionSensorMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Motion Sensor: a dial for the time at the left, and a slider for each direction of its range at the right. */
public class MotionSensorScreen extends AbstractContainerScreen<MotionSensorMenu> {
    private static final String KEY = "container.electricitypower.motion_sensor.";
    public static final String SECONDS_KEY = KEY + "seconds";
    public static final String ONE_MINUTE_KEY = KEY + "one_minute";
    public static final String MINUTES_KEY = KEY + "minutes";
    public static final String ONE_BLOCK_KEY = KEY + "one_block";
    public static final String BLOCKS_KEY = KEY + "blocks";
    public static final String LESS_KEY = KEY + "less";
    public static final String MORE_KEY = KEY + "more";
    public static final String LOAD_KEY = KEY + "load";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/motion_sensor.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int WIDTH = 256;
    private static final int HEIGHT = 166;
    private static final int TEXT_COLOR = 0xFF404040;

    /** The middle of the dial. It has to be at the same place in the texture. */
    private static final int DIAL_X = 74;
    private static final int DIAL_Y = 85;
    private static final int TIME_Y = 151;

    private static final int RANGE_X = 146;
    private static final int RANGE_WIDTH = WIDTH - 8 - RANGE_X;
    private static final int RANGE_Y = 18;
    private static final int RANGE_DISTANCE = 34;
    /** From a line of text to the slider below it. */
    private static final int TEXT_HEIGHT = 11;
    private static final int LOAD_Y = 124;
    private static final int STATUS_Y = 137;

    private static final Setting[] RANGE = {Setting.FORWARD, Setting.UP, Setting.DOWN};

    private final List<BlocksSlider> sliders = new ArrayList<>();

    public MotionSensorScreen(MotionSensorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    /** The name of a setting. */
    public static String settingKey(Setting setting) {
        return KEY + "setting." + setting.name().toLowerCase(Locale.ROOT);
    }

    public static String statusKey(Status status) {
        return KEY + "status." + status.name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void init() {
        super.init();
        setInitialFocus(addRenderableWidget(new DialWidget(leftPos + DIAL_X, topPos + DIAL_Y,
                new Dial(Setting.TIME.first(), Setting.TIME.last()), () -> menu.settings().time(),
                time -> choose(Setting.TIME, time), Integer::toString, MotionSensorScreen::describeTime)));
        sliders.clear();
        for (int i = 0; i < RANGE.length; i++) {
            BlocksSlider slider = new BlocksSlider(leftPos + RANGE_X, topPos + RANGE_Y + i * RANGE_DISTANCE + TEXT_HEIGHT, RANGE[i]);
            slider.addTo(this::addRenderableWidget);
            sliders.add(slider);
        }
    }

    private void choose(Setting setting, int value) {
        int button = MotionSensorMenu.button(setting, value);
        if (menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        sliders.forEach(StepSlider::follow);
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
        SensorSettings settings = menu.settings();
        Component time = describeTime(settings.time());
        graphics.text(font, time, DIAL_X - font.width(time) / 2, TIME_Y, TEXT_COLOR, false);
        for (int i = 0; i < RANGE.length; i++) {
            graphics.text(font, Component.translatable(settingKey(RANGE[i])), RANGE_X, RANGE_Y + i * RANGE_DISTANCE, TEXT_COLOR, false);
        }
        int load = settings.reach() * PowerSettings.configured().motionSensorLoadPerBlock();
        graphics.text(font, Component.translatable(LOAD_KEY, load), RANGE_X, LOAD_Y, TEXT_COLOR, false);
        graphics.textWithWordWrap(font, Component.translatable(statusKey(menu.status())), RANGE_X, STATUS_Y, RANGE_WIDTH, TEXT_COLOR, false);
    }

    /** How long the sensor stays on at a number of the dial. */
    private static Component describeTime(int time) {
        int seconds = SensorSettings.secondsAt(time);
        if (seconds < 60) {
            return Component.translatable(SECONDS_KEY, seconds);
        }
        return seconds == 60 ? Component.translatable(ONE_MINUTE_KEY) : Component.translatable(MINUTES_KEY, seconds / 60);
    }

    /** How far the sensor sees in one direction. */
    private final class BlocksSlider extends StepSlider {
        BlocksSlider(int x, int y, Setting setting) {
            super(x, y, RANGE_WIDTH, settingKey(setting), LESS_KEY, MORE_KEY, setting.first(), setting.last(),
                    () -> menu.settings().get(setting), blocks -> choose(setting, blocks));
        }

        @Override
        protected Component describe(int blocks) {
            return blocks == 1 ? Component.translatable(ONE_BLOCK_KEY) : Component.translatable(BLOCKS_KEY, blocks);
        }
    }
}
