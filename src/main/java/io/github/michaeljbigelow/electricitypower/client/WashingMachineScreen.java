package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.menu.WashingMachineMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** The dialog of the washing machine. */
public class WashingMachineScreen extends MachineScreen<WashingMachineMenu> {
    public static final String START_KEY = "container.electricitypower.washing_machine.start";
    public static final String NO_POWER_KEY = "container.electricitypower.washing_machine.no_power";
    public static final String READY_KEY = "container.electricitypower.washing_machine.ready";
    public static final String NEEDS_KEY = "container.electricitypower.washing_machine.needs";
    public static final String WASHING_KEY = "container.electricitypower.washing_machine.washing";

    private @Nullable Button startButton;

    public WashingMachineScreen(WashingMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "washing_machine");
    }

    @Override
    protected void init() {
        super.init();
        startButton = addRenderableWidget(Button.builder(Component.translatable(START_KEY),
                        button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WashingMachineMenu.START_BUTTON))
                .bounds(leftPos + 116, topPos + 26, 50, 20).build());
        startButton.active = menu.canStart();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (startButton != null) {
            startButton.active = menu.canStart();
        }
    }

    @Override
    protected Component noPowerText() {
        return Component.translatable(NO_POWER_KEY);
    }

    @Override
    protected Component statusText() {
        return Component.translatable(menu.isOn() ? WASHING_KEY : menu.canStart() ? READY_KEY : NEEDS_KEY);
    }

    @Override
    protected void extractBar(GuiGraphicsExtractor graphics, float progress) {
        graphics.fill(leftPos + 69, topPos + 33, leftPos + 69 + Math.round(progress * 38), topPos + 39, BAR_COLOR);
    }
}
