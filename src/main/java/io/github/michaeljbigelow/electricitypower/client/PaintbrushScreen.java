package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.PaintbrushItem;
import io.github.michaeljbigelow.electricitypower.menu.PaintbrushMenu;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.inventory.IconRadioButton;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.narration.GroupNarration;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The dialog of the Paintbrush: all facades in a list to scroll through. A click chooses one and closes the dialog. */
public class PaintbrushScreen extends AbstractContainerScreen<PaintbrushMenu> {
    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/paintbrush.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;

    // The same buttons as in the dialog of the stonecutter.
    private static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
            Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
            Identifier.withDefaultNamespace("container/stonecutter/recipe_highlighted"));
    private static final int BUTTON_WIDTH = 16;
    private static final int BUTTON_HEIGHT = 18;
    private static final AbstractScrollArea.ScrollbarSettings SCROLLBAR = new AbstractScrollArea.ScrollbarSettings(
            Identifier.withDefaultNamespace("container/stonecutter/scroller"),
            Identifier.withDefaultNamespace("container/stonecutter/scroller_disabled"), null, 12, 15, BUTTON_HEIGHT, false);
    private static final int SCROLLBAR_GAP = 4;

    // The list and the scrollbar have to be at the same place in the texture.
    private static final int COLUMNS = 9;
    private static final int ROWS = 7;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 18;
    private static final int FACADE_Y = 151;

    private ScrollableLayout list;
    /** The facade that the list was scrolled to. */
    private int shownFacade;

    public PaintbrushScreen(PaintbrushMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        GridLayout grid = new GridLayout();
        GridLayout.RowHelper rows = grid.createRowHelper(COLUMNS);
        for (int i = 0; i < WiredBlocks.ALL.size(); i++) {
            rows.addChild(createButton(i));
        }
        list = new ScrollableLayout(minecraft, grid, ROWS * BUTTON_HEIGHT, SCROLLBAR, SCROLLBAR_GAP,
                ScrollableLayout.ReserveStrategy.RIGHT, GroupNarration.grid(COLUMNS, "narration.group_navigation.usage.recipe"));
        list.setPosition(leftPos + LIST_X, topPos + LIST_Y);
        list.arrangeElements();
        list.visitWidgets(this::addRenderableWidget);
        shownFacade = -1;
        scrollToFacade();
    }

    private IconRadioButton createButton(int index) {
        ItemStack icon = new ItemStack(WiredBlocks.ALL.get(index).original());
        return new IconRadioButton(BUTTON_WIDTH, BUTTON_HEIGHT, icon.getHoverName(), BUTTON_SPRITES,
                new IconRadioButton.ItemIcon(icon), SoundEvents.UI_BUTTON_CLICK, button -> choose(index),
                defaultNarration -> defaultNarration.get(), () -> Tooltip.create(icon.getHoverName()),
                () -> menu.facade() == index);
    }

    private void choose(int index) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
        onClose();
    }

    /** The server tells which facade is chosen shortly after the dialog has opened. */
    @Override
    protected void containerTick() {
        super.containerTick();
        scrollToFacade();
    }

    private void scrollToFacade() {
        if (shownFacade != menu.facade()) {
            shownFacade = menu.facade();
            // In the middle, if there are enough rows above and below it.
            list.setScrollAmount((shownFacade / COLUMNS - ROWS / 2) * BUTTON_HEIGHT);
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
        int facade = menu.facade();
        if (facade >= 0) {
            graphics.text(font, PaintbrushItem.describeFacade(WiredBlocks.ALL.get(facade)), LIST_X, FACADE_Y, TEXT_COLOR, false);
        }
    }
}
