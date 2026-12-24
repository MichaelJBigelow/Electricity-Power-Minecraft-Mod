package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.RobotLawnmowerMenu;
import io.github.michaeljbigelow.electricitypower.menu.RobotMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.narration.GroupNarration;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The dialog of the Robot Lawnmower. Two buttons lead to the page with the collector and to the one with the plants. */
public class RobotLawnmowerScreen extends RobotScreen<RobotLawnmowerMenu> {
    private static final String KEY = "container.electricitypower.robot_lawnmower.";
    public static final String COLLECTOR_KEY = KEY + "collector";
    public static final String PLANTS_KEY = KEY + "plants";
    public static final String CHOOSE_KEY = KEY + "plants.choose";
    public static final String ALL_KEY = KEY + "plants.all";
    public static final String NONE_KEY = KEY + "plants.none";
    public static final String DEFAULT_KEY = KEY + "plants.default";
    /** With the name of the plant. */
    public static final String CUT_KEY = KEY + "plants.cut";
    public static final String SPARED_KEY = KEY + "plants.spared";

    private static final Identifier SETTINGS_BACKGROUND = ElectricityPower.id("textures/gui/container/robot_lawnmower.png");
    private static final Identifier BIN_BACKGROUND = ElectricityPower.id("textures/gui/container/robot_lawnmower_collector.png");
    private static final Identifier PLANTS_BACKGROUND = ElectricityPower.id("textures/gui/container/robot_lawnmower_plants.png");

    private static final int GAP = 2;
    private static final int PAGE_BUTTONS_Y = 164;
    private static final int PRESETS_Y = 143;

    // The same buttons as in the dialog of the stonecutter.
    private static final WidgetSprites PLANT_SPRITES = new WidgetSprites(
            Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe_highlighted"));
    private static final int PLANT_WIDTH = 16;
    private static final int PLANT_HEIGHT = 18;
    /** Lies over a plant that the mower spares. */
    private static final int SPARED_COLOR = 0xA08B8B8B;
    private static final int CUT_COLOR = 0xFFD9722E;
    private static final AbstractScrollArea.ScrollbarSettings SCROLLBAR = new AbstractScrollArea.ScrollbarSettings(
            Identifier.withDefaultNamespace("container/stonecutter/scroller"),
            Identifier.withDefaultNamespace("container/stonecutter/scroller_disabled"), null, 12, 15, PLANT_HEIGHT, false);
    private static final int SCROLLBAR_GAP = 4;
    // The list and the scrollbar have to be at the same place in the texture.
    private static final int COLUMNS = 9;
    private static final int ROWS = 6;
    private static final int LIST_Y = 31;

    private final List<PlantButton> plantButtons = new ArrayList<>();

    public RobotLawnmowerScreen(RobotLawnmowerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DEFAULT_IMAGE_HEIGHT + RobotLawnmowerMenu.EXTRA_HEIGHT);
    }

    @Override
    protected Identifier background(RobotMenu.Page page) {
        return switch (page) {
            case SETTINGS -> SETTINGS_BACKGROUND;
            case BIN -> BIN_BACKGROUND;
            case PLANTS -> PLANTS_BACKGROUND;
        };
    }

    @Override
    protected void addPages() {
        int width = (imageWidth - 2 * LEFT - GAP) / 2;
        addPageButton(RobotMenu.Page.SETTINGS, RobotMenu.Page.PLANTS, PLANTS_KEY, LEFT, PAGE_BUTTONS_Y, width);
        addPageButton(RobotMenu.Page.SETTINGS, RobotMenu.Page.BIN, COLLECTOR_KEY, LEFT + width + GAP, PAGE_BUTTONS_Y, width);
        addPageButton(RobotMenu.Page.PLANTS, RobotMenu.Page.SETTINGS, SETTINGS_KEY, LEFT + width + GAP, PAGE_BUTTONS_Y, width);

        plantButtons.clear();
        GridLayout grid = new GridLayout();
        GridLayout.RowHelper rows = grid.createRowHelper(COLUMNS);
        for (int i = 0; i < menu.plants().size(); i++) {
            plantButtons.add(rows.addChild(new PlantButton(i)));
        }
        ScrollableLayout list = new ScrollableLayout(minecraft, grid, ROWS * PLANT_HEIGHT, SCROLLBAR, SCROLLBAR_GAP,
                ScrollableLayout.ReserveStrategy.RIGHT, GroupNarration.grid(COLUMNS, "narration.group_navigation.usage.recipe"));
        list.setPosition(leftPos + LEFT, topPos + LIST_Y);
        list.arrangeElements();
        list.visitWidgets(widget -> addToPage(RobotMenu.Page.PLANTS, widget));

        int presetWidth = (imageWidth - 2 * LEFT - 2 * GAP) / 3;
        addPreset(0, presetWidth, ALL_KEY, RobotLawnmowerMenu.ALL_BUTTON);
        addPreset(1, presetWidth, NONE_KEY, RobotLawnmowerMenu.NONE_BUTTON);
        addPreset(2, presetWidth, DEFAULT_KEY, RobotLawnmowerMenu.DEFAULT_BUTTON);
    }

    private void addPreset(int column, int width, String nameKey, int button) {
        addToPage(RobotMenu.Page.PLANTS, Button.builder(Component.translatable(nameKey), pressed -> press(button))
                .bounds(leftPos + LEFT + column * (width + GAP), topPos + PRESETS_Y, width, PAGE_BUTTON_HEIGHT).build());
    }

    @Override
    protected void follow() {
        super.follow();
        plantButtons.forEach(PlantButton::follow);
    }

    @Override
    protected void extractPlants(GuiGraphicsExtractor graphics) {
        graphics.text(font, Component.translatable(CHOOSE_KEY), LEFT, STATUS_Y, TEXT_COLOR, false);
    }

    /** Pressed in and in color if the mower cuts the plant, and pale if it spares it. */
    private final class PlantButton extends Button {
        private final int index;
        private final ItemStack icon;
        private final Component name;
        private boolean isCut;

        PlantButton(int index) {
            super(0, 0, PLANT_WIDTH, PLANT_HEIGHT, Component.empty(), button -> press(RobotLawnmowerMenu.plantButton(index)),
                    DEFAULT_NARRATION);
            Block plant = menu.plants().get(index);
            this.index = index;
            icon = new ItemStack(plant);
            name = plant.getName();
            describe();
        }

        private void follow() {
            if (isCut != menu.isCut(index)) {
                describe();
            }
        }

        private void describe() {
            isCut = menu.isCut(index);
            MutableComponent text = Component.translatable(isCut ? CUT_KEY : SPARED_KEY, name);
            setMessage(text);
            setTooltip(Tooltip.create(text));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            graphics.blitSprite(GuiPipeline.TEXTURED, PLANT_SPRITES.get(isCut, isHighlighted()), getX(), getY(), width, height);
            graphics.item(icon, getX(), getY() + 1);
            if (isCut) {
                graphics.fill(getX() + 1, getBottom() - 3, getRight() - 1, getBottom() - 1, CUT_COLOR);
            } else {
                graphics.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, SPARED_COLOR);
            }
        }
    }
}
