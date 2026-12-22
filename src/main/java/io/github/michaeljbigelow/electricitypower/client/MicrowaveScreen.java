package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.menu.MicrowaveMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the microwave oven. */
public class MicrowaveScreen extends MachineScreen<MicrowaveMenu> {
    public static final String NO_POWER_KEY = "container.electricitypower.microwave.no_power";
    public static final String READY_KEY = "container.electricitypower.microwave.ready";
    public static final String COOKING_KEY = "container.electricitypower.microwave.cooking";

    public MicrowaveScreen(MicrowaveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "microwave");
    }

    @Override
    protected Component noPowerText() {
        return Component.translatable(NO_POWER_KEY);
    }

    @Override
    protected Component statusText() {
        return Component.translatable(menu.isOn() ? COOKING_KEY : READY_KEY);
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor graphics, float progress) {
        graphics.fill(leftPos + 69, topPos + 33, leftPos + 69 + Math.round(progress * 38), topPos + 39, BAR_COLOR);
    }
}
