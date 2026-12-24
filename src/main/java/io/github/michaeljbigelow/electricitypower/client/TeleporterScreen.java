package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.menu.TeleporterMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.teleporter.RenameTeleporterPayload;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterTexts;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The dialog of the Teleporter: its identifier, a field for its name, and a list of all other Teleporters. A click chooses the
 * destination, and a click on the chosen one forgets it.
 */
public class TeleporterScreen extends AbstractContainerScreen<TeleporterMenu> {
    private static final String KEY = "container.electricitypower.teleporter.";
    /** %s are the coordinates. */
    public static final String IDENTIFIER_KEY = KEY + "identifier";
    public static final String NAME_KEY = KEY + "name";
    public static final String NAME_HINT_KEY = KEY + "name_hint";
    public static final String DESTINATION_KEY = KEY + "destination";
    public static final String UNNAMED_KEY = KEY + "unnamed";
    public static final String MISSING_KEY = KEY + "missing";
    /** The first %s is the name, and the second is the place. */
    public static final String ENTRY_KEY = KEY + "entry";
    public static final String NO_OTHERS_KEY = KEY + "no_others";
    public static final String POWER_KEY = KEY + "power";
    /** %s are the watts that it needs. */
    public static final String NO_POWER_KEY = KEY + "no_power";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/teleporter.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int WIDTH = 200;
    private static final int HEIGHT = 202;

    private static final int TEXT_COLOR = 0xFF404040;
    private static final int WARNING_COLOR = 0xFFA02020;
    private static final int CHOSEN_COLOR = 0xFFD9722E;
    private static final int NAME_COLOR = 0xFFFFFFFF;
    private static final int PLACE_COLOR = 0xFFC8C8C8;

    private static final int LEFT = 8;
    private static final int IDENTIFIER_Y = 18;
    private static final int NAME_X = 44;
    private static final int NAME_Y = 30;
    private static final int NAME_HEIGHT = 16;
    private static final int DESTINATION_Y = 50;
    private static final int STATUS_Y = 188;

    // The list and the scrollbar have to be at the same place in the texture.
    private static final int LIST_Y = 61;
    private static final int LIST_WIDTH = 168;
    private static final int ROWS = 5;
    private static final int ROW_HEIGHT = 24;
    private static final AbstractScrollArea.ScrollbarSettings SCROLLBAR = new AbstractScrollArea.ScrollbarSettings(
            Identifier.withDefaultNamespace("container/stonecutter/scroller"),
            Identifier.withDefaultNamespace("container/stonecutter/scroller_disabled"), null, 12, 15, ROW_HEIGHT, false);
    private static final int SCROLLBAR_GAP = 4;

    public TeleporterScreen(TeleporterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    /** Also called when the window changes its size. The menu still knows the name then. */
    @Override
    protected void init() {
        super.init();
        EditBox name = new EditBox(font, leftPos + NAME_X, topPos + NAME_Y, imageWidth - NAME_X - LEFT, NAME_HEIGHT,
                Component.translatable(NAME_KEY));
        name.setMaxLength(TeleporterBlockEntity.MAX_NAME_LENGTH);
        name.setHint(Component.translatable(NAME_HINT_KEY));
        name.setValue(menu.name());
        name.setResponder(this::rename);
        addRenderableWidget(name);

        LinearLayout rows = LinearLayout.vertical();
        for (int i = 0; i < menu.destinations().size(); i++) {
            rows.addChild(new DestinationButton(i));
        }
        ScrollableLayout list = new ScrollableLayout(minecraft, rows, ROWS * ROW_HEIGHT, SCROLLBAR, SCROLLBAR_GAP,
                ScrollableLayout.ReserveStrategy.RIGHT, null);
        list.setMinWidth(LIST_WIDTH);
        list.setMinHeight(ROWS * ROW_HEIGHT);
        list.setPosition(leftPos + LEFT, topPos + LIST_Y);
        list.arrangeElements();
        list.visitWidgets(this::addRenderableWidget);
        // In the middle, if there are enough rows above and below it.
        list.setScrollAmount((menu.chosen() - ROWS / 2) * ROW_HEIGHT);
    }

    private void rename(String name) {
        menu.rename(name);
        ClientPacketDistributor.sendToServer(new RenameTeleporterPayload(menu.containerId, name));
    }

    private void choose(int index) {
        if (menu.clickMenuButton(minecraft.player, index)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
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
        graphics.text(font, Component.translatable(IDENTIFIER_KEY, TeleporterTexts.coordinates(menu.place().pos())),
                LEFT, IDENTIFIER_Y, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(NAME_KEY), LEFT, NAME_Y + (NAME_HEIGHT - font.lineHeight) / 2 + 1, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(DESTINATION_KEY), LEFT, DESTINATION_Y, TEXT_COLOR, false);
        if (menu.destinations().isEmpty()) {
            graphics.textWithWordWrap(font, Component.translatable(NO_OTHERS_KEY), LEFT + 6, LIST_Y + 6, LIST_WIDTH - 12, NAME_COLOR);
        }
        graphics.text(font, status(), LEFT, STATUS_Y, menu.isPowered() ? TEXT_COLOR : WARNING_COLOR, false);
    }

    private Component status() {
        if (menu.isPowered()) {
            return Component.translatable(POWER_KEY);
        }
        return menu.isOverloaded() ? Component.translatable(MachineScreen.OVERLOADED_KEY)
                : Component.translatable(NO_POWER_KEY, PowerSettings.configured().teleporterLoad());
    }

    /** One of the other Teleporters: its name, and below it the coordinates. */
    private final class DestinationButton extends Button.Plain {
        private static final int MARGIN = 5;
        private static final int NAME_LINE = 3;
        private static final int PLACE_LINE = 13;

        private final int index;
        private final Component name;
        private final Component place;

        DestinationButton(int index) {
            super(0, 0, LIST_WIDTH, ROW_HEIGHT, message(index), button -> choose(index), DEFAULT_NARRATION);
            this.index = index;
            this.name = nameOf(index);
            this.place = placeOf(index);
            if (!fits(name) || !fits(place)) {
                setTooltip(Tooltip.create(getMessage()));
            }
        }

        private boolean fits(Component text) {
            return font.width(text) <= LIST_WIDTH - 2 * MARGIN;
        }

        /** The three dots at the end are only for a text that does not fit. */
        private FormattedCharSequence clip(Component text) {
            return fits(text) ? text.getVisualOrderText() : ComponentRenderUtils.clipText(text, font, LIST_WIDTH - 2 * MARGIN);
        }

        /** Two lines do not fit in the label of a normal button. */
        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            extractDefaultSprite(graphics);
            if (index == menu.chosen()) {
                graphics.outline(getX(), getY(), getWidth(), getHeight(), CHOSEN_COLOR);
                graphics.outline(getX() + 1, getY() + 1, getWidth() - 2, getHeight() - 2, CHOSEN_COLOR);
            }
            graphics.text(font, clip(name), getX() + MARGIN, getY() + NAME_LINE, NAME_COLOR);
            graphics.text(font, clip(place), getX() + MARGIN, getY() + PLACE_LINE, PLACE_COLOR);
        }
    }

    private Component nameOf(int index) {
        TeleporterMenu.Destination destination = menu.destinations().get(index);
        if (!destination.exists()) {
            return Component.translatable(MISSING_KEY).withStyle(ChatFormatting.RED);
        }
        return destination.name().isEmpty() ? Component.translatable(UNNAMED_KEY).withStyle(ChatFormatting.ITALIC)
                : Component.literal(destination.name());
    }

    private Component placeOf(int index) {
        return TeleporterTexts.place(menu.destinations().get(index).place(), menu.place().dimension());
    }

    private Component message(int index) {
        return Component.translatable(ENTRY_KEY, nameOf(index), placeOf(index));
    }
}
