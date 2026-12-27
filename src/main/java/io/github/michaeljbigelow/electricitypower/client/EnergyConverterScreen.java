package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.EnergyConverterMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Energy Converter: a toggle switch for the direction, and what the converter does right now. */
public class EnergyConverterScreen extends AbstractContainerScreen<EnergyConverterMenu> {
    private static final String KEY = "container.electricitypower.energy_converter.";
    public static final String DIRECTION_KEY = KEY + "direction";
    public static final String MAKE_FE_KEY = KEY + "make_fe";
    public static final String MAKE_WATTS_KEY = KEY + "make_watts";
    public static final String WATTS_TO_FE_KEY = KEY + "watts_to_fe";
    public static final String FE_TO_WATTS_KEY = KEY + "fe_to_watts";
    public static final String STORED_KEY = KEY + "stored";
    public static final String RATE_KEY = KEY + "rate";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/energy_converter.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    /** The position that is not chosen, and the rate. */
    private static final int PALE_COLOR = 0xFF8A8A8A;

    private static final int DIRECTION_Y = 24;
    private static final int SWITCH_Y = 38;
    /** The middle of each text below the switch, seen from the middle of the dialog. */
    private static final int LABEL_DISTANCE = 42;
    private static final int LABELS_Y = 68;
    private static final int STATUS_Y = 94;
    private static final int FLOW_Y = 108;
    private static final int STORED_Y = 122;
    private static final int RATE_Y = 146;

    public EnergyConverterScreen(EnergyConverterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        setInitialFocus(addRenderableWidget(new ToggleSwitch(leftPos + (imageWidth - ToggleSwitch.WIDTH) / 2, topPos + SWITCH_Y,
                Component.translatable(DIRECTION_KEY), Component.translatable(MAKE_FE_KEY), Component.translatable(MAKE_WATTS_KEY),
                () -> !menu.makesFe(), makeWatts -> choose(
                        makeWatts ? EnergyConverterMenu.MAKE_WATTS_BUTTON : EnergyConverterMenu.MAKE_FE_BUTTON)) {
            /** The block itself clicks. */
            @Override
            public void playDownSound(SoundManager soundManager) {
            }
        }));
    }

    private void choose(int buttonId) {
        if (menu.clickMenuButton(minecraft.player, buttonId)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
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
        int middle = imageWidth / 2;
        boolean makesFe = menu.makesFe();
        centered(graphics, Component.translatable(DIRECTION_KEY), middle, DIRECTION_Y, TEXT_COLOR);
        centered(graphics, Component.translatable(MAKE_FE_KEY), middle - LABEL_DISTANCE, LABELS_Y, makesFe ? TEXT_COLOR : PALE_COLOR);
        centered(graphics, Component.translatable(MAKE_WATTS_KEY), middle + LABEL_DISTANCE, LABELS_Y,
                makesFe ? PALE_COLOR : TEXT_COLOR);
        int rate = PowerSettings.configured().fePerWatt();
        int watts = menu.watts();
        long fe = (long) watts * rate;
        centered(graphics, Component.translatable(menu.status().key()), middle, STATUS_Y, TEXT_COLOR);
        centered(graphics, makesFe ? Component.translatable(WATTS_TO_FE_KEY, watts, fe)
                : Component.translatable(FE_TO_WATTS_KEY, fe, watts), middle, FLOW_Y, TEXT_COLOR);
        centered(graphics, Component.translatable(STORED_KEY, menu.percent()), middle, STORED_Y, TEXT_COLOR);
        centered(graphics, Component.translatable(RATE_KEY, rate), middle, RATE_Y, PALE_COLOR);
    }

    private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        graphics.text(font, text, x - font.width(text) / 2, y, color, false);
    }
}
