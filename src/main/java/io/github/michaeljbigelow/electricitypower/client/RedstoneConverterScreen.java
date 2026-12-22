package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.RedstoneConverterMenu;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The dialog of the Redstone Converter: one group of buttons for the electricity side and one for the redstone side. */
public class RedstoneConverterScreen extends AbstractContainerScreen<RedstoneConverterMenu> {
    private static final String KEY = "container.electricitypower.redstone_converter.";
    public static final String ELECTRICITY_IN_KEY = KEY + "electricity_in";
    public static final String ELECTRICITY_OUT_KEY = KEY + "electricity_out";
    public static final String REDSTONE_IN_KEY = KEY + "redstone_in";
    public static final String REDSTONE_OUT_KEY = KEY + "redstone_out";
    public static final String SWAP_KEY = KEY + "swap";
    public static final String HINT_KEY = KEY + "hint";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/redstone_converter.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int ELECTRICITY_COLOR = 0xFF8C4834;
    private static final int REDSTONE_COLOR = 0xFFB01810;

    private static final int COLUMNS = 3;
    private static final int LEFT = 8;
    private static final int BUTTON_WIDTH = 52;
    private static final int BUTTON_HEIGHT = 18;
    private static final int GAP = 2;
    private static final int ELECTRICITY_Y = 20;
    private static final int REDSTONE_Y = 74;
    /** From a line of text to the buttons below it. */
    private static final int TEXT_HEIGHT = 11;
    private static final int SWAP_Y = 128;
    private static final int HINT_Y = 151;

    /** The sides as the player sees them, in the order of the buttons. */
    public enum Side {
        LEFT, FRONT, RIGHT, TOP, BACK, BOTTOM;

        public String key() {
            return KEY + "side." + name().toLowerCase(Locale.ROOT);
        }

        /** @param look the direction that the player looks in */
        Direction direction(Direction look) {
            return switch (this) {
                case LEFT -> look.getCounterClockWise();
                case FRONT -> look.getOpposite();
                case RIGHT -> look.getClockWise();
                case TOP -> Direction.UP;
                case BACK -> look;
                case BOTTOM -> Direction.DOWN;
            };
        }
    }

    private final Direction look;
    private final Map<Direction, Button> electricityButtons = new EnumMap<>(Direction.class);
    private final Map<Direction, Button> redstoneButtons = new EnumMap<>(Direction.class);

    public RedstoneConverterScreen(RedstoneConverterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        look = inventory.player.getDirection();
    }

    @Override
    protected void init() {
        super.init();
        for (Side side : Side.values()) {
            Direction direction = side.direction(look);
            electricityButtons.put(direction, addSideButton(side, ELECTRICITY_Y, RedstoneConverterMenu.electricityButton(direction)));
        }
        for (Side side : Side.values()) {
            Direction direction = side.direction(look);
            redstoneButtons.put(direction, addSideButton(side, REDSTONE_Y, RedstoneConverterMenu.redstoneButton(direction)));
        }
        addRenderableWidget(Button.builder(Component.translatable(SWAP_KEY), button -> press(RedstoneConverterMenu.SWAP_BUTTON))
                .bounds(leftPos + LEFT, topPos + SWAP_Y, imageWidth - 2 * LEFT, BUTTON_HEIGHT).build());
        updateButtons();
    }

    private Button addSideButton(Side side, int groupY, int buttonId) {
        int x = LEFT + side.ordinal() % COLUMNS * (BUTTON_WIDTH + GAP);
        int y = groupY + TEXT_HEIGHT + side.ordinal() / COLUMNS * (BUTTON_HEIGHT + GAP);
        return addRenderableWidget(Button.builder(Component.translatable(side.key()), button -> press(buttonId))
                .bounds(leftPos + x, topPos + y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void press(int buttonId) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    /** The side that is chosen cannot be pressed again. */
    private void updateButtons() {
        electricityButtons.forEach((side, button) -> button.active = side != menu.electricitySide());
        redstoneButtons.forEach((side, button) -> button.active = side != menu.redstoneSide());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** Everything that is drawn on top of the buttons. There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        boolean electricityInput = menu.isElectricityInput();
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(electricityInput ? ELECTRICITY_IN_KEY : ELECTRICITY_OUT_KEY),
                LEFT, ELECTRICITY_Y, ELECTRICITY_COLOR, false);
        graphics.text(font, Component.translatable(electricityInput ? REDSTONE_OUT_KEY : REDSTONE_IN_KEY),
                LEFT, REDSTONE_Y, REDSTONE_COLOR, false);
        graphics.text(font, Component.translatable(HINT_KEY), LEFT, HINT_Y, TEXT_COLOR, false);
        outline(graphics, electricityButtons.get(menu.electricitySide()), ELECTRICITY_COLOR);
        outline(graphics, redstoneButtons.get(menu.redstoneSide()), REDSTONE_COLOR);
    }

    /** Marks the side that is chosen. */
    private void outline(GuiGraphicsExtractor graphics, Button button, int color) {
        graphics.outline(button.getX() - leftPos, button.getY() - topPos, button.getWidth(), button.getHeight(), color);
    }
}
