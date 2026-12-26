package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * The front of a Computer, as big as the game window: the case with the power button, and the screen with a desktop from the
 * 1980s. A click on one of its icons opens a {@link ComputerProgram}.
 */
public class ComputerScreen extends Screen implements MenuAccess<ComputerMenu> {
    static final String KEY = "container.electricitypower.computer.";
    /** What the menu bar at the top of the desktop says. */
    public static final String DESKTOP_KEY = KEY + "desktop";
    public static final String POWER_KEY = KEY + "power";
    public static final String TURN_ON_KEY = KEY + "turn_on";
    public static final String TURN_OFF_KEY = KEY + "turn_off";
    public static final String OFF_KEY = KEY + "off";
    public static final String NO_POWER_KEY = KEY + "no_power";
    public static final String CLOSE_KEY = KEY + "close";

    // The screen can only show a few colors.
    static final int BLACK = 0xFF101018;
    static final int WHITE = 0xFFF4F4F0;
    static final int GRAY = 0xFF9A9A9A;
    static final int BLUE = 0xFF1C55A8;
    static final int ORANGE = 0xFFF49A30;
    private static final int DARK_BLUE = 0xFF174A96;

    private static final int CASE_COLOR = 0xFFB9BBBE;
    private static final int CASE_LIGHT_COLOR = 0xFFDADCDF;
    private static final int CASE_DARK_COLOR = 0xFF8E9094;
    private static final int CASE_TEXT_COLOR = 0xFF303236;
    private static final int WARNING_COLOR = 0xFFA02020;
    private static final int FRAME_COLOR = 0xFF1B1B1D;
    private static final int FRAME_LIGHT_COLOR = 0xFF3C3C40;
    private static final int GLASS_COLOR = 0xFF151B19;
    private static final int GLASS_LIGHT_COLOR = 0xFF222B28;
    private static final int LED_ON_COLOR = 0xFFFF4030;
    private static final int LED_OFF_COLOR = 0xFF5A2420;

    private static final int CASE_MARGIN = 8;
    /** The strip below the screen, with the power button. */
    private static final int CASE_BOTTOM = 26;
    private static final int FRAME_WIDTH = 6;
    private static final int POWER_BUTTON_WIDTH = 50;
    private static final int POWER_BUTTON_HEIGHT = 16;

    private static final int BAR_HEIGHT = 11;
    private static final int TITLE_HEIGHT = 11;
    private static final int WINDOW_BORDER = 1;
    private static final int ICON_SIZE = 32;
    private static final int ICON_WIDTH = 60;
    private static final int ICON_HEIGHT = 46;
    private static final int ICON_MARGIN = 6;

    private final ComputerMenu menu;
    private @Nullable ComputerProgram program;
    /** The contents of the window of the {@link #program}. */
    private ScreenRectangle programArea = ScreenRectangle.empty();
    private boolean wasRunning;

    public ComputerScreen(ComputerMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    public ComputerMenu getMenu() {
        return menu;
    }

    /** The glass of the screen. */
    private ScreenRectangle glass() {
        int border = CASE_MARGIN + FRAME_WIDTH;
        return new ScreenRectangle(border, border, width - 2 * border, height - 2 * FRAME_WIDTH - CASE_MARGIN - CASE_BOTTOM);
    }

    /** Also called when the window changes its size, and when a program starts or ends. */
    @Override
    protected void init() {
        wasRunning = menu.isRunning();
        addRenderableWidget(createPowerButton());
        if (!wasRunning) {
            return;
        }
        ScreenRectangle glass = glass();
        if (program == null) {
            addIcons();
            return;
        }
        int maxHeight = glass.height() - BAR_HEIGHT - TITLE_HEIGHT - 2 * WINDOW_BORDER;
        ScreenRectangle size = program.measure(glass.width() - 2 * WINDOW_BORDER, maxHeight);
        // In the middle, or farther to the right if the icons stay visible then.
        int left = glass.left() + (glass.width() - size.width()) / 2;
        int besideIcons = glass.left() + 2 * ICON_MARGIN + ICON_WIDTH + WINDOW_BORDER;
        if (besideIcons + size.width() + WINDOW_BORDER <= glass.right()) {
            left = Math.max(left, besideIcons);
            addIcons();
        }
        programArea = new ScreenRectangle(left,
                glass.top() + BAR_HEIGHT + TITLE_HEIGHT + WINDOW_BORDER + (maxHeight - size.height()) / 2,
                size.width(), size.height());
        addRenderableWidget(new ComputerButton(programArea.left() + 2, programArea.top() - TITLE_HEIGHT + 1, 9, 9,
                Component.translatable(CLOSE_KEY), () -> run(null), (graphics, button) -> {
                    button.fill(graphics, button.isHighlighted() ? ORANGE : WHITE);
                    graphics.outline(button.getX(), button.getY(), button.getWidth(), button.getHeight(), BLACK);
                    graphics.fill(button.getX() + 3, button.getY() + 3, button.getRight() - 3, button.getBottom() - 3, BLACK);
                }));
        program.open(programArea, this::addRenderableWidget);
    }

    private ComputerButton createPowerButton() {
        ComputerButton power = new ComputerButton(width - CASE_MARGIN - POWER_BUTTON_WIDTH,
                height - (CASE_BOTTOM + POWER_BUTTON_HEIGHT) / 2, POWER_BUTTON_WIDTH, POWER_BUTTON_HEIGHT,
                Component.translatable(POWER_KEY), () -> pressButton(ComputerMenu.POWER_BUTTON), this::extractPowerButton);
        power.setTooltip(Tooltip.create(Component.translatable(menu.isOn() ? TURN_OFF_KEY : TURN_ON_KEY)));
        return power;
    }

    private void addIcons() {
        addIcon(0, WeatherProgram.TITLE_KEY, "weather", () -> new WeatherProgram(menu));
        addIcon(1, PaintProgram.TITLE_KEY, "paint", () -> new PaintProgram(menu));
    }

    private void addIcon(int index, String nameKey, String sprite, Supplier<ComputerProgram> start) {
        Identifier icon = ElectricityPower.id("container/computer/" + sprite);
        ScreenRectangle glass = glass();
        addRenderableWidget(new ComputerButton(glass.left() + ICON_MARGIN,
                glass.top() + BAR_HEIGHT + ICON_MARGIN + index * (ICON_HEIGHT + ICON_MARGIN), ICON_WIDTH, ICON_HEIGHT,
                Component.translatable(nameKey), () -> run(start.get()), (graphics, button) -> {
                    int middle = button.getX() + ICON_WIDTH / 2;
                    graphics.blitSprite(GuiPipeline.TEXTURED, icon, middle - ICON_SIZE / 2, button.getY(), ICON_SIZE, ICON_SIZE);
                    int half = font.width(button.getMessage()) / 2;
                    int textY = button.getY() + ICON_SIZE + 3;
                    boolean lit = button.isHighlighted();
                    graphics.fill(middle - half - 2, textY - 2, middle + half + 2, textY + 9, lit ? ORANGE : WHITE);
                    graphics.text(font, button.getMessage(), middle - half, textY, BLACK, false);
                }));
    }

    /** @param program null for only the desktop */
    private void run(@Nullable ComputerProgram program) {
        closeProgram();
        this.program = program;
        rebuildWidgets();
    }

    private void closeProgram() {
        if (program != null) {
            program.close();
            program = null;
        }
    }

    private void pressButton(int button) {
        pressButton(menu, button);
    }

    /** The server does the work, and the menu tells the result. */
    static void pressButton(ComputerMenu menu, int button) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, button)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!minecraft.player.isAlive() || minecraft.player.isRemoved()) {
            minecraft.player.closeContainer();
            return;
        }
        if (menu.isRunning() != wasRunning) {
            closeProgram();
            rebuildWidgets();
        }
        if (program != null) {
            program.tick();
        }
    }

    /** The key for the inventory closes the dialog, like that of other blocks. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) {
            return true;
        }
        if (minecraft.options.keyInventory.isActiveAndMatches(event)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void onClose() {
        minecraft.player.closeContainer();
        super.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        closeProgram();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        extractCase(graphics);
        ScreenRectangle glass = glass();
        if (!menu.isRunning()) {
            extractDarkGlass(graphics, glass);
            return;
        }
        graphics.enableScissor(glass.left(), glass.top(), glass.right(), glass.bottom());
        extractDesktop(graphics, glass);
        if (program != null) {
            extractWindow(graphics, program);
        }
        graphics.disableScissor();
    }

    private void extractCase(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, CASE_COLOR);
        graphics.fill(0, 0, width, 2, CASE_LIGHT_COLOR);
        graphics.fill(0, 0, 2, height, CASE_LIGHT_COLOR);
        graphics.fill(0, height - 2, width, height, CASE_DARK_COLOR);
        graphics.fill(width - 2, 0, width, height, CASE_DARK_COLOR);

        ScreenRectangle glass = glass();
        int left = glass.left() - FRAME_WIDTH;
        int top = glass.top() - FRAME_WIDTH;
        int right = glass.right() + FRAME_WIDTH;
        int bottom = glass.bottom() + FRAME_WIDTH;
        graphics.fill(left, top, right, bottom, FRAME_COLOR);
        graphics.outline(left, top, right - left, bottom - top, CASE_DARK_COLOR);
        // The frame goes back to the glass, so that light falls on its lower and right part.
        graphics.fill(glass.left() - 1, glass.bottom(), glass.right() + 1, glass.bottom() + 1, FRAME_LIGHT_COLOR);
        graphics.fill(glass.right(), glass.top() - 1, glass.right() + 1, glass.bottom() + 1, FRAME_LIGHT_COLOR);

        Component status = status();
        graphics.text(font, status, CASE_MARGIN + 2, height - (CASE_BOTTOM + font.lineHeight) / 2 + 1,
                menu.isPowered() ? CASE_TEXT_COLOR : WARNING_COLOR, false);
    }

    /** What the case says next to the power button. */
    private Component status() {
        if (menu.isPowered()) {
            return menu.isOn() ? title : Component.translatable(OFF_KEY);
        }
        return Component.translatable(menu.isOverloaded() ? MachineScreen.OVERLOADED_KEY : NO_POWER_KEY);
    }

    private void extractPowerButton(GuiGraphicsExtractor graphics, ComputerButton button) {
        boolean on = menu.isOn();
        int x = button.getX();
        int y = button.getY();
        graphics.fill(x, y, button.getRight(), button.getBottom(), FRAME_COLOR);
        // The button sinks in while it is pressed.
        graphics.fill(x + 1, y + 1, button.getRight() - 1, button.getBottom() - 1, on ? CASE_DARK_COLOR : CASE_LIGHT_COLOR);
        graphics.fill(x + 2, y + 2, button.getRight() - 1, button.getBottom() - 1, on ? CASE_COLOR : CASE_DARK_COLOR);
        graphics.fill(x + 2, y + 2, button.getRight() - 2, button.getBottom() - 2, CASE_COLOR);
        if (button.isHighlighted()) {
            graphics.outline(x, y, button.getWidth(), button.getHeight(), 0xFFFFFFFF);
        }
        int shift = on ? 1 : 0;
        graphics.fill(x + 5 + shift, y + 6 + shift, x + 9 + shift, y + 10 + shift, FRAME_COLOR);
        graphics.fill(x + 6 + shift, y + 7 + shift, x + 8 + shift, y + 9 + shift, menu.isRunning() ? LED_ON_COLOR : LED_OFF_COLOR);
        graphics.text(font, button.getMessage(), x + 13 + shift, y + 4 + shift, CASE_TEXT_COLOR, false);
    }

    /** The glass is a little brighter in the middle, because it is curved. */
    private static void extractDarkGlass(GuiGraphicsExtractor graphics, ScreenRectangle glass) {
        int middle = glass.top() + glass.height() / 3;
        graphics.fillGradient(glass.left(), glass.top(), glass.right(), middle, GLASS_COLOR, GLASS_LIGHT_COLOR);
        graphics.fillGradient(glass.left(), middle, glass.right(), glass.bottom(), GLASS_LIGHT_COLOR, GLASS_COLOR);
    }

    private void extractDesktop(GuiGraphicsExtractor graphics, ScreenRectangle glass) {
        graphics.fill(glass.left(), glass.top(), glass.right(), glass.bottom(), BLUE);
        // The lines of an old screen.
        for (int y = glass.top() + BAR_HEIGHT + 1; y < glass.bottom(); y += 2) {
            graphics.fill(glass.left(), y, glass.right(), y + 1, DARK_BLUE);
        }
        int bottom = glass.top() + BAR_HEIGHT;
        graphics.fill(glass.left(), glass.top(), glass.right(), bottom - 1, WHITE);
        graphics.fill(glass.left(), bottom - 1, glass.right(), bottom, BLACK);
        graphics.text(font, Component.translatable(DESKTOP_KEY), glass.left() + 4, glass.top() + 1, BLACK, false);
        Component time = DayBar.describeTime(AutomaticTimerBlock.minuteOfDay(minecraft.level));
        graphics.text(font, time, glass.right() - 4 - font.width(time), glass.top() + 1, BLACK, false);
    }

    private void extractWindow(GuiGraphicsExtractor graphics, ComputerProgram program) {
        int left = programArea.left() - WINDOW_BORDER;
        int right = programArea.right() + WINDOW_BORDER;
        int top = programArea.top() - TITLE_HEIGHT;
        int bottom = programArea.bottom() + WINDOW_BORDER;
        graphics.fill(left, top, right, bottom, BLACK);
        graphics.fill(left + 1, top + 1, right - 1, programArea.top() - 1, WHITE);
        // Stripes on both sides of the title.
        for (int y = top + 2; y < programArea.top() - 2; y += 2) {
            graphics.fill(left + 13, y, right - 3, y + 1, BLUE);
        }
        int textWidth = font.width(program.title());
        int textX = (left + right - textWidth) / 2;
        graphics.fill(textX - 3, top + 1, textX + textWidth + 3, programArea.top() - 1, WHITE);
        graphics.text(font, program.title(), textX, top + 1, BLACK, false);
        graphics.fill(programArea.left(), programArea.top(), programArea.right(), programArea.bottom(), WHITE);
        program.extract(graphics, programArea);
    }
}
