package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.menu.VariablePistonMenu;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings.Setting;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Variable Piston: a slider for how far it extends, one for the speed in each direction, and a sticky switch. */
public class VariablePistonScreen extends AbstractContainerScreen<VariablePistonMenu> {
    private static final String KEY = "container.electricitypower.variable_piston.";
    public static final String ONE_BLOCK_KEY = KEY + "one_block";
    public static final String BLOCKS_KEY = KEY + "blocks";
    public static final String SPEED_KEY = KEY + "speed";
    public static final String LESS_KEY = KEY + "less";
    public static final String MORE_KEY = KEY + "more";
    public static final String STICKY_KEY = KEY + "sticky";
    public static final String LOAD_KEY = KEY + "load";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/variable_piston.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int WIDTH = 176;
    private static final int HEIGHT = 182;
    private static final int TEXT_COLOR = 0xFF404040;

    private static final int LEFT = 8;
    private static final int SLIDER_WIDTH = WIDTH - 2 * LEFT;
    private static final int FIRST_Y = 20;
    private static final int DISTANCE_Y = 34;
    /** From a line of text to the slider below it. */
    private static final int TEXT_HEIGHT = 11;
    private static final int STICKY_Y = 123;
    /** Between the switch and its position in words. */
    private static final int STICKY_GAP = 6;
    private static final int LOAD_Y = 153;
    private static final int STATUS_Y = 165;

    private static final Setting[] SETTINGS = Setting.values();

    private final List<SettingSlider> sliders = new ArrayList<>();

    public VariablePistonScreen(VariablePistonMenu menu, Inventory inventory, Component title) {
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
        sliders.clear();
        for (int i = 0; i < SETTINGS.length; i++) {
            SettingSlider slider = new SettingSlider(leftPos + LEFT, topPos + FIRST_Y + i * DISTANCE_Y + TEXT_HEIGHT, SETTINGS[i]);
            slider.addTo(this::addRenderableWidget);
            sliders.add(slider);
        }
        addRenderableWidget(new ToggleSwitch(leftPos + WIDTH - LEFT - ToggleSwitch.WIDTH, topPos + STICKY_Y,
                Component.translatable(STICKY_KEY), CommonComponents.OPTION_OFF, CommonComponents.OPTION_ON,
                () -> menu.settings().sticky(), sticky -> choose(
                        sticky ? VariablePistonMenu.STICKY_BUTTON : VariablePistonMenu.NOT_STICKY_BUTTON)));
        setInitialFocus(sliders.getFirst());
    }

    private void choose(int button) {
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
        for (int i = 0; i < SETTINGS.length; i++) {
            graphics.text(font, Component.translatable(settingKey(SETTINGS[i])), LEFT, FIRST_Y + i * DISTANCE_Y, TEXT_COLOR, false);
        }
        int stickyTextY = STICKY_Y + (ToggleSwitch.HEIGHT - font.lineHeight) / 2 + 1;
        graphics.text(font, Component.translatable(STICKY_KEY), LEFT, stickyTextY, TEXT_COLOR, false);
        Component position = menu.settings().sticky() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        graphics.text(font, position, WIDTH - LEFT - ToggleSwitch.WIDTH - STICKY_GAP - font.width(position), stickyTextY, TEXT_COLOR,
                false);
        graphics.text(font, Component.translatable(LOAD_KEY, PowerSettings.configured().variablePistonLoad()), LEFT, LOAD_Y,
                TEXT_COLOR, false);
        graphics.text(font, Component.translatable(statusKey(menu.status())), LEFT, STATUS_Y, TEXT_COLOR, false);
    }

    /** One of the settings. */
    private final class SettingSlider extends StepSlider {
        private final Setting setting;

        SettingSlider(int x, int y, Setting setting) {
            super(x, y, SLIDER_WIDTH, settingKey(setting), LESS_KEY, MORE_KEY, setting.first(), setting.last(),
                    () -> menu.settings().get(setting), value -> choose(VariablePistonMenu.button(setting, value)));
            this.setting = setting;
            // The first time was before the setting was known.
            updateMessage();
        }

        @Override
        protected Component describe(int step) {
            if (setting == null) {
                return Component.empty();
            }
            if (setting != Setting.DISTANCE) {
                // 0.25, 0.5, 1 and so on, without zeros at the end
                return Component.translatable(SPEED_KEY,
                        BigDecimal.valueOf(PistonSettings.blocksPerSecond(step)).stripTrailingZeros().toPlainString());
            }
            return step == 1 ? Component.translatable(ONE_BLOCK_KEY) : Component.translatable(BLOCKS_KEY, step);
        }
    }
}
