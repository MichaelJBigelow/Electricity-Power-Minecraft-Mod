package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.RoboticVacuumMenu;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Robotic Vacuum. A button changes between the settings and the page with the dust bin. */
public class RoboticVacuumScreen extends RobotScreen<RoboticVacuumMenu> {
    private static final String KEY = "container.electricitypower.robotic_vacuum.";
    public static final String BIN_KEY = KEY + "bin";
    public static final String SETTINGS_KEY = KEY + "settings";

    private static final Identifier BIN_BACKGROUND = ElectricityPower.id("textures/gui/container/robotic_vacuum.png");
    private static final int BUTTON_WIDTH = 50;
    private static final int BUTTON_HEIGHT = 14;
    /** Below the bar with the day on one page, and below the bin on the other one. */
    private static final int SETTINGS_BUTTON_Y = 148;
    private static final int BIN_BUTTON_Y = 58;

    private Button pageButton;
    /** The first page depends on the status, which the client gets a moment after the dialog opens. */
    private boolean hasChosenPage;

    public RoboticVacuumScreen(RoboticVacuumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        menu.setBinPage(false);
    }

    @Override
    protected void init() {
        pageButton = Button.builder(Component.empty(), button -> showBin(!menu.isBinPage()))
                .bounds(leftPos, topPos, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        super.init();
        addRenderableWidget(pageButton);
        follow();
    }

    private void showBin(boolean binPage) {
        hasChosenPage = true;
        menu.setBinPage(binPage);
        follow();
    }

    @Override
    protected boolean showsSettings() {
        return !menu.isBinPage();
    }

    @Override
    protected Identifier background() {
        return menu.isBinPage() ? BIN_BACKGROUND : super.background();
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        super.extractLabels(graphics);
        if (menu.isBinPage()) {
            graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);
        }
    }

    @Override
    protected void follow() {
        // Somebody who opens it then wants to empty it.
        if (!hasChosenPage && menu.status() == RobotStatus.BIN_FULL) {
            showBin(true);
            return;
        }
        super.follow();
        showSlots(menu.isBinPage());
        pageButton.setPosition(leftPos + imageWidth - LEFT - BUTTON_WIDTH,
                topPos + (menu.isBinPage() ? BIN_BUTTON_Y : SETTINGS_BUTTON_Y));
        pageButton.setMessage(Component.translatable(menu.isBinPage() ? SETTINGS_KEY : BIN_KEY));
    }

    /**
     * A group of slots catches every click in its area, even if none of its slots is active. On the page with the settings, the
     * groups would lie in front of the buttons.
     */
    private void showSlots(boolean visible) {
        for (GuiEventListener child : children()) {
            if (child instanceof SlotGroup group) {
                group.setVisible(visible);
            }
        }
    }
}
