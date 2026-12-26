package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.client.RedstoneConverterScreen.Side;
import io.github.michaeljbigelow.electricitypower.menu.ConfigToolMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of the Config Tool: the six sides of the block, unwrapped into a cross. A click on a side changes what it does. The
 * pictures are those of the block itself, so they show the markers as well.
 */
public class ConfigToolScreen extends AbstractContainerScreen<ConfigToolMenu> {
    private static final String KEY = "container.electricitypower.config_tool.";
    public static final String LOCKED_KEY = KEY + "locked";
    public static final String LOCKED_TOOLTIP_KEY = KEY + "locked.tooltip";
    /** The name of a side and what it does. */
    public static final String SIDE_KEY = KEY + "side";
    public static final String CLICK_KEY = KEY + "click";
    public static final String LOCKED_HINT_KEY = KEY + "locked_hint";
    public static final String FRONT_HINT_KEY = KEY + "front_hint";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/config_tool.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int WIDTH = 228;
    private static final int HEIGHT = 184;
    private static final int TEXT_COLOR = 0xFF404040;

    /** The corner of the first field in the background, and the distance to the next one. */
    private static final int LEFT = 10;
    private static final int TOP = 20;
    private static final int FIELD = 52;
    /** The space between the edge of a field and the side in it. */
    private static final int EDGE = 2;
    private static final int SIDE_SIZE = FIELD - 2 * EDGE;

    /** The hints are in the two empty corners at the right. */
    private static final int HINT_X = LEFT + 2 * FIELD + 5;
    private static final int HINT_WIDTH = 2 * FIELD - 8;
    private static final int UPPER_HINT_Y = TOP + 4;
    private static final int LOWER_HINT_Y = TOP + 2 * FIELD + 6;

    private static final int LABEL_HEIGHT = 11;
    private static final int LABEL_BACKGROUND = 0xB0101014;
    private static final int LOCKED_COVER = 0xA08B8B8B;
    private static final int HIGHLIGHT = 0xFFFFFFFF;

    /** The side of the block that is in the middle of the cross, seen from outside of the block. */
    private final Direction look;
    private final boolean hasFront;
    private final List<SideButton> buttons = new ArrayList<>();

    public ConfigToolScreen(ConfigToolMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        Direction front = frontOf(menu.state());
        hasFront = front != null;
        look = hasFront ? front.getOpposite() : inventory.player.getDirection();
    }

    /** A front that points up or down cannot be in the middle, because the top and the bottom have a place of their own. */
    private static @Nullable Direction frontOf(BlockState state) {
        Direction front = state.getBlock() instanceof PowerNode node ? node.front(state) : null;
        return front != null && front.getAxis().isHorizontal() ? front : null;
    }

    public static String settingKey(FaceSetting setting) {
        return KEY + "setting." + setting.name().toLowerCase(Locale.ROOT);
    }

    public static String tooltipKey(FaceSetting setting) {
        return settingKey(setting) + ".tooltip";
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        addSide(Side.TOP, 1, 0);
        addSide(Side.LEFT, 0, 1);
        addSide(Side.FRONT, 1, 1);
        addSide(Side.RIGHT, 2, 1);
        addSide(Side.BACK, 3, 1);
        addSide(Side.BOTTOM, 1, 2);
    }

    private void addSide(Side side, int column, int row) {
        SideButton button = new SideButton(leftPos + LEFT + EDGE + column * FIELD, topPos + TOP + EDGE + row * FIELD, side);
        button.update();
        buttons.add(addRenderableWidget(button));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        buttons.forEach(SideButton::update);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        // The names of some wired blocks are too long.
        graphics.text(font, font.split(title, imageWidth - 2 * titleLabelX).getFirst(), titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.textWithWordWrap(font, Component.translatable(CLICK_KEY), HINT_X, UPPER_HINT_Y, HINT_WIDTH, TEXT_COLOR, false);
        List<Component> hints = new ArrayList<>();
        if (!hasFront) {
            hints.add(Component.translatable(FRONT_HINT_KEY));
        }
        if (buttons.stream().anyMatch(button -> !button.active)) {
            hints.add(Component.translatable(LOCKED_HINT_KEY));
        }
        int y = LOWER_HINT_Y;
        for (Component hint : hints) {
            graphics.textWithWordWrap(font, hint, HINT_X, y, HINT_WIDTH, TEXT_COLOR, false);
            y += font.wordWrapHeight(hint, HINT_WIDTH) + 3;
        }
    }

    /** One side of the block. A left click goes to the next setting, and a right click to the one before. */
    private final class SideButton extends AbstractWidget {
        private final Component name;
        private final Direction direction;
        private final BlockFacePicture picture;
        private @Nullable Component shownTooltip;

        SideButton(int x, int y, Side side) {
            super(x, y, SIDE_SIZE, SIDE_SIZE, Component.empty());
            name = Component.translatable(side.key());
            direction = side.direction(look);
            picture = new BlockFacePicture(direction, look);
        }

        /** Somebody else may change the block while the dialog is open. */
        void update() {
            active = !menu.options(direction).isEmpty();
            FaceSetting setting = menu.setting(direction);
            setMessage(Component.translatable(SIDE_KEY, name, settingName()));
            Component tooltip = Component.translatable(active ? tooltipKey(setting) : LOCKED_TOOLTIP_KEY);
            if (!tooltip.equals(shownTooltip)) {
                shownTooltip = tooltip;
                setTooltip(Tooltip.create(tooltip));
            }
        }

        /** A locked side that has something to do with power says what, such as the back of a Motion Sensor. */
        private Component settingName() {
            FaceSetting setting = menu.setting(direction);
            return Component.translatable(active || setting != FaceSetting.DISABLED ? settingKey(setting) : LOCKED_KEY);
        }

        private void choose(int step) {
            Set<FaceSetting> options = menu.options(direction);
            if (!options.isEmpty()) {
                FaceSetting next = menu.setting(direction).next(options, step);
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ConfigToolMenu.button(direction, next));
            }
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
            return buttonInfo.isLeftMouse() || buttonInfo.isRightMouse();
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            choose(event.buttonInfo().isRightMouse() ? -1 : 1);
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!isActive() || !event.isSelection()) {
                return false;
            }
            choose(event.hasShiftDown() ? -1 : 1);
            return true;
        }

        /** The block makes a sound instead. */
        @Override
        public void playDownSound(SoundManager soundManager) {
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            picture.extract(graphics, menu.level(), menu.pos(), menu.state(), getX(), getY(), SIDE_SIZE);
            if (!active) {
                graphics.fill(getX(), getY(), getRight(), getBottom(), LOCKED_COVER);
            }
            int center = getX() + SIDE_SIZE / 2;
            graphics.fill(getX(), getY(), getRight(), getY() + LABEL_HEIGHT, LABEL_BACKGROUND);
            graphics.centeredText(font, name, center, getY() + 2, getLabelTextColor());
            graphics.fill(getX(), getBottom() - LABEL_HEIGHT, getRight(), getBottom(), LABEL_BACKGROUND);
            graphics.centeredText(font, settingName(), center, getBottom() - LABEL_HEIGHT + 2, getLabelTextColor());
            if (active && isHighlighted()) {
                graphics.outline(getX() - 1, getY() - 1, SIDE_SIZE + 2, SIDE_SIZE + 2, HIGHLIGHT);
                graphics.requestCursor(CursorTypes.POINTING_HAND);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
