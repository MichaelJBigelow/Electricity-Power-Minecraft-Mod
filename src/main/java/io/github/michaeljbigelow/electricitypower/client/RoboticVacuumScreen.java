package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.RobotMenu;
import io.github.michaeljbigelow.electricitypower.menu.RoboticVacuumMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Robotic Vacuum. A button changes between the settings and the page with the dust bin. */
public class RoboticVacuumScreen extends RobotScreen<RoboticVacuumMenu> {
    public static final String BIN_KEY = "container.electricitypower.robotic_vacuum.bin";

    private static final Identifier SETTINGS_BACKGROUND = ElectricityPower.id("textures/gui/container/robot.png");
    private static final Identifier BIN_BACKGROUND = ElectricityPower.id("textures/gui/container/robotic_vacuum.png");
    private static final int BUTTON_WIDTH = 50;
    /** Below the bar with the day. */
    private static final int BIN_BUTTON_Y = 148;

    public RoboticVacuumScreen(RoboticVacuumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DEFAULT_IMAGE_HEIGHT);
    }

    @Override
    protected Identifier background(RobotMenu.Page page) {
        return page == RobotMenu.Page.BIN ? BIN_BACKGROUND : SETTINGS_BACKGROUND;
    }

    @Override
    protected void addPages() {
        addPageButton(RobotMenu.Page.SETTINGS, RobotMenu.Page.BIN, BIN_KEY, imageWidth - LEFT - BUTTON_WIDTH, BIN_BUTTON_Y, BUTTON_WIDTH);
    }
}
