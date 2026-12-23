package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.FireplaceStyle;
import io.github.michaeljbigelow.electricitypower.menu.ElectricFireplaceMenu;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Electric Fireplace: a picture of each style to choose from, and how much power the fireplace gets. */
public class ElectricFireplaceScreen extends AbstractContainerScreen<ElectricFireplaceMenu> {
    private static final String KEY = "container.electricitypower.electric_fireplace.";
    public static final String CHOOSE_KEY = KEY + "choose";
    public static final String POWER_KEY = KEY + "power";
    public static final String NO_POWER_KEY = KEY + "no_power";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/electric_fireplace.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int CHOSEN_COLOR = 0xFFD9722E;
    private static final int HOVERED_COLOR = 0xFFFFFFFF;
    private static final int EDGE_COLOR = 0xFF373737;

    private static final int CHOOSE_Y = 20;
    private static final int PICTURE_SIZE = 64;
    private static final int EDGE = 2;
    private static final int BUTTON_SIZE = PICTURE_SIZE + 2 * EDGE;
    private static final int GAP = 12;
    private static final int BUTTONS_Y = 35;
    private static final int NAMES_Y = BUTTONS_Y + BUTTON_SIZE + 5;
    private static final int STATUS_Y = 137;

    public ElectricFireplaceScreen(ElectricFireplaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    public static String nameKey(FireplaceStyle style) {
        return KEY + "style." + style.getSerializedName();
    }

    /** The place of a button in the dialog. */
    private int buttonX(FireplaceStyle style) {
        int width = FireplaceStyle.values().length * (BUTTON_SIZE + GAP) - GAP;
        return (imageWidth - width) / 2 + style.ordinal() * (BUTTON_SIZE + GAP);
    }

    @Override
    protected void init() {
        super.init();
        for (FireplaceStyle style : FireplaceStyle.values()) {
            addRenderableWidget(new StyleButton(leftPos + buttonX(style), topPos + BUTTONS_Y, style));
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
        graphics.text(font, Component.translatable(CHOOSE_KEY), titleLabelX, CHOOSE_Y, TEXT_COLOR, false);
        for (FireplaceStyle style : FireplaceStyle.values()) {
            Component name = Component.translatable(nameKey(style));
            graphics.text(font, name, buttonX(style) + (BUTTON_SIZE - font.width(name)) / 2, NAMES_Y, TEXT_COLOR, false);
        }
        graphics.text(font, describeStatus(), titleLabelX, STATUS_Y, TEXT_COLOR, false);
    }

    private Component describeStatus() {
        if (menu.power() > 0) {
            return Component.translatable(POWER_KEY, menu.power() * 100 / PowerLevel.STEPS);
        }
        return Component.translatable(menu.isOverloaded() ? MachineScreen.OVERLOADED_KEY : NO_POWER_KEY);
    }

    /** A picture of the fireplace. The one that is chosen has a colored edge. */
    private final class StyleButton extends AbstractButton {
        private final FireplaceStyle style;
        private final Identifier picture;

        StyleButton(int x, int y, FireplaceStyle style) {
            super(x, y, BUTTON_SIZE, BUTTON_SIZE, Component.translatable(nameKey(style)));
            this.style = style;
            picture = ElectricityPower.id("container/electric_fireplace/" + style.getSerializedName());
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (menu.clickMenuButton(minecraft.player, style.ordinal())) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, style.ordinal());
            }
        }

        /** The block itself clicks, and only if something changes. */
        @Override
        public void playDownSound(SoundManager soundManager) {
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int color = menu.style() == style ? CHOSEN_COLOR : isHighlighted() ? HOVERED_COLOR : EDGE_COLOR;
            graphics.fill(getX(), getY(), getRight(), getBottom(), color);
            graphics.blitSprite(GuiPipeline.TEXTURED, picture, getX() + EDGE, getY() + EDGE, PICTURE_SIZE, PICTURE_SIZE);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
