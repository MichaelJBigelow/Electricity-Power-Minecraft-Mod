package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the charging station. The bar next to the tool fills from the bottom to the top. Below is the dust bin. */
public class ChargingStationScreen extends MachineScreen<ChargingStationMenu> {
    public static final String NO_POWER_KEY = "container.electricitypower.charging_station.no_power";
    public static final String READY_KEY = "container.electricitypower.charging_station.ready";
    public static final String CHARGING_KEY = "container.electricitypower.charging_station.charging";
    public static final String FULL_KEY = "container.electricitypower.charging_station.full";
    public static final String DUST_BIN_KEY = "container.electricitypower.charging_station.dust_bin";

    /** Right above the slots. */
    private static final int DUST_BIN_Y = 73;

    public ChargingStationScreen(ChargingStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "charging_station", DEFAULT_IMAGE_HEIGHT + ChargingStationMenu.EXTRA_HEIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        graphics.text(font, Component.translatable(DUST_BIN_KEY), titleLabelX, DUST_BIN_Y, TEXT_COLOR, false);
    }

    @Override
    protected Component noPowerText() {
        return Component.translatable(NO_POWER_KEY);
    }

    @Override
    protected Component statusText() {
        // Without a tool, it can still charge a robot.
        if (menu.isOn()) {
            return Component.translatable(CHARGING_KEY, (int) (menu.progress() * 100));
        }
        return Component.translatable(menu.hasTool() ? FULL_KEY : READY_KEY);
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor graphics, float progress) {
        int bottom = topPos + 54;
        graphics.fill(leftPos + 105, bottom - Math.round(progress * 36), leftPos + 111, bottom, BAR_COLOR);
    }
}
