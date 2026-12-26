package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity.Side;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PaintColor;
import io.github.michaeljbigelow.electricitypower.computer.PaintTip;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A simple paint program: the canvas on the left, the tool bar on the right, and below the canvas what the Printers are doing. The
 * canvas is as big as a map, and the painting stays in the Computer.
 */
public final class PaintProgram extends ComputerProgram {
    public static final String TITLE_KEY = ComputerScreen.KEY + "paint";
    private static final String KEY = TITLE_KEY + ".";
    public static final String CANVAS_KEY = KEY + "canvas";
    public static final String CLEAR_KEY = KEY + "clear";
    public static final String PRINT_KEY = KEY + "print";
    public static final String PRINT_LEFT_KEY = KEY + "print_left";
    public static final String PRINT_RIGHT_KEY = KEY + "print_right";
    /** %s is a {@link PrinterStatus}. */
    public static final String PRINTER_KEY = KEY + "printer";
    /** The first %s is the {@link PrinterStatus} of the left Printer, the second one that of the right one. */
    public static final String PRINTERS_KEY = KEY + "printers";

    private static final int GAP = 4;
    private static final int TOOLS_WIDTH = 58;
    private static final int TOOL_GAP = 2;
    private static final int TIP_HEIGHT = 16;
    private static final int COLOR_COLUMNS = 2;
    private static final int COLOR_HEIGHT = 11;
    private static final int BUTTON_HEIGHT = 13;
    /** The line below the canvas. */
    private static final int STATUS_HEIGHT = 12;

    private final ComputerMenu menu;
    private final PaintCanvasWidget canvas;
    private float zoom = 1;
    /** For the only Printer. The other two are there if there is one on both sides. */
    private @Nullable ComputerButton print;
    private @Nullable ComputerButton printLeft;
    private @Nullable ComputerButton printRight;

    PaintProgram(ComputerMenu menu) {
        super(Component.translatable(TITLE_KEY));
        this.menu = menu;
        canvas = new PaintCanvasWidget(menu, Component.translatable(CANVAS_KEY));
    }

    /** The canvas gets as big as possible, but all of its pixels have the same size. */
    @Override
    ScreenRectangle measure(int maxWidth, int maxHeight) {
        int guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        int space = Math.min(maxWidth - TOOLS_WIDTH - 3 * GAP, maxHeight - STATUS_HEIGHT - 2 * GAP);
        zoom = (float) Math.max(1, space * guiScale / Canvas.SIZE) / guiScale;
        int size = Mth.ceil(Canvas.SIZE * zoom);
        return new ScreenRectangle(0, 0, size + TOOLS_WIDTH + 3 * GAP, size + STATUS_HEIGHT + 2 * GAP);
    }

    @Override
    void open(ScreenRectangle area, Consumer<AbstractWidget> widgets) {
        canvas.place(area.left() + GAP, area.top() + GAP, zoom);
        widgets.accept(canvas);

        int left = area.right() - GAP - TOOLS_WIDTH;
        int y = area.top() + GAP;
        PaintTip[] tips = PaintTip.values();
        int tipWidth = (TOOLS_WIDTH - TOOL_GAP * (tips.length - 1)) / tips.length;
        for (PaintTip tip : tips) {
            widgets.accept(createTip(tip, left + tip.ordinal() * (tipWidth + TOOL_GAP), y, tipWidth));
        }
        y += TIP_HEIGHT + GAP;

        int colorWidth = (TOOLS_WIDTH - TOOL_GAP * (COLOR_COLUMNS - 1)) / COLOR_COLUMNS;
        for (PaintColor color : PaintColor.values()) {
            widgets.accept(createColor(color, left + color.ordinal() % COLOR_COLUMNS * (colorWidth + TOOL_GAP),
                    y + color.ordinal() / COLOR_COLUMNS * (COLOR_HEIGHT + TOOL_GAP), colorWidth));
        }

        // The buttons are at the bottom.
        y = area.bottom() - GAP - BUTTON_HEIGHT;
        print = createPrintButton(PRINT_KEY, left, y, () -> print(onlyPrinter()));
        printRight = createPrintButton(PRINT_RIGHT_KEY, left, y, () -> print(Side.RIGHT));
        y -= BUTTON_HEIGHT + TOOL_GAP;
        printLeft = createPrintButton(PRINT_LEFT_KEY, left, y, () -> print(Side.LEFT));
        y -= BUTTON_HEIGHT + TOOL_GAP;
        widgets.accept(ComputerButton.withText(left, y, TOOLS_WIDTH, BUTTON_HEIGHT, Component.translatable(CLEAR_KEY), canvas::clear));
        widgets.accept(printLeft);
        widgets.accept(printRight);
        widgets.accept(print);
        updatePrintButtons();
    }

    private ComputerButton createTip(PaintTip tip, int x, int y, int width) {
        ComputerButton button = new ComputerButton(x, y, width, TIP_HEIGHT, Component.translatable(tip.nameKey()),
                () -> canvas.setTip(tip), (graphics, self) -> {
                    boolean chosen = canvas.tip() == tip;
                    self.fill(graphics, chosen ? ComputerScreen.BLACK : self.isHighlighted() ? ComputerScreen.ORANGE : ComputerScreen.WHITE);
                    graphics.outline(self.getX(), self.getY(), self.getWidth(), self.getHeight(), ComputerScreen.BLACK);
                    extractTip(graphics, tip, self.getX() + self.getWidth() / 2, self.getY() + self.getHeight() / 2,
                            chosen ? ComputerScreen.WHITE : ComputerScreen.BLACK);
                });
        button.setTooltip(Tooltip.create(button.getMessage()));
        return button;
    }

    private static void extractTip(GuiGraphicsExtractor graphics, PaintTip tip, int middleX, int middleY, int ink) {
        for (int dy = -tip.radius(); dy <= tip.radius(); dy++) {
            for (int dx = -tip.radius(); dx <= tip.radius(); dx++) {
                if (tip.covers(dx, dy)) {
                    graphics.fill(middleX + dx, middleY + dy, middleX + dx + 1, middleY + dy + 1, ink);
                }
            }
        }
    }

    private ComputerButton createColor(PaintColor color, int x, int y, int width) {
        ComputerButton button = new ComputerButton(x, y, width, COLOR_HEIGHT, Component.translatable(color.nameKey()),
                () -> canvas.setColor(color), (graphics, self) -> {
                    boolean chosen = canvas.color() == color;
                    self.fill(graphics, chosen || self.isHighlighted() ? ComputerScreen.BLACK : ComputerScreen.GRAY);
                    if (chosen) {
                        graphics.outline(self.getX() + 1, self.getY() + 1, self.getWidth() - 2, self.getHeight() - 2, ComputerScreen.WHITE);
                    }
                    int border = chosen ? 2 : 1;
                    graphics.fill(self.getX() + border, self.getY() + border, self.getRight() - border, self.getBottom() - border,
                            color.argb());
                });
        button.setTooltip(Tooltip.create(button.getMessage()));
        return button;
    }

    private static ComputerButton createPrintButton(String textKey, int x, int y, Runnable press) {
        return ComputerButton.withText(x, y, TOOLS_WIDTH, BUTTON_HEIGHT, Component.translatable(textKey), press);
    }

    private void print(Side side) {
        canvas.finishStroke(); // The server has to know all of the painting first.
        ComputerScreen.pressButton(menu, ComputerMenu.printButton(side));
    }

    private boolean hasPrinter(Side side) {
        return menu.printerStatus(side) != PrinterStatus.NONE;
    }

    private boolean hasTwoPrinters() {
        return hasPrinter(Side.LEFT) && hasPrinter(Side.RIGHT);
    }

    /** The side with the Printer, if there are not two of them. */
    private Side onlyPrinter() {
        return hasPrinter(Side.RIGHT) ? Side.RIGHT : Side.LEFT;
    }

    /** A Printer can come, go and run out of paper while the program is open. */
    private void updatePrintButtons() {
        if (print == null || printLeft == null || printRight == null) {
            return;
        }
        boolean two = hasTwoPrinters();
        print.setVisible(!two);
        printLeft.setVisible(two);
        printRight.setVisible(two);
        print.active = menu.printerStatus(onlyPrinter()) == PrinterStatus.READY;
        printLeft.active = menu.printerStatus(Side.LEFT) == PrinterStatus.READY;
        printRight.active = menu.printerStatus(Side.RIGHT) == PrinterStatus.READY;
    }

    private Component describePrinters() {
        if (hasTwoPrinters()) {
            return Component.translatable(PRINTERS_KEY, describe(Side.LEFT), describe(Side.RIGHT));
        }
        return hasPrinter(onlyPrinter()) ? Component.translatable(PRINTER_KEY, describe(onlyPrinter())) : describe(onlyPrinter());
    }

    private Component describe(Side side) {
        return Component.translatable(menu.printerStatus(side).nameKey());
    }

    @Override
    void extract(GuiGraphicsExtractor graphics, ScreenRectangle area) {
        graphics.outline(canvas.getX() - 1, canvas.getY() - 1, canvas.getWidth() + 2, canvas.getHeight() + 2, ComputerScreen.BLACK);
        graphics.text(Minecraft.getInstance().font, describePrinters(), canvas.getX(), canvas.getBottom() + 5, ComputerScreen.BLACK,
                false);
    }

    @Override
    void tick() {
        canvas.sendStroke();
        updatePrintButtons();
    }

    @Override
    void close() {
        canvas.close();
    }
}
