package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.handbook.Handbook;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shows the {@link Handbook} like a written book, with pictures and a button that leads back to the contents. */
public class HandbookScreen extends BookViewScreen {
    private static final int ICON_SIZE = 16;
    private static final int ICON_DISTANCE = 20;
    private static final int BUTTON_WIDTH = 98;
    private static final int BUTTONS_WIDTH = 200;

    /** Where the player stopped reading. The book opens there again until the game is closed. */
    private static int lastPage;

    private final List<HandbookPages.Page> pages;
    /** The same as the page of the vanilla screen, which keeps it to itself. */
    private int page;

    private HandbookScreen(List<HandbookPages.Page> pages) {
        super(new BookAccess(pages.stream().map(HandbookPages.Page::text).toList()));
        this.pages = pages;
    }

    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new HandbookScreen(HandbookPages.create(minecraft.font, PowerSettings.configured())));
    }

    @Override
    protected void init() {
        super.init();
        setPage(lastPage);
    }

    @Override
    protected void createMenuControls() {
        int left = (width - BUTTONS_WIDTH) / 2;
        addRenderableWidget(Button.builder(Component.translatable(Handbook.CONTENTS_KEY), button -> setPage(0))
                .pos(left, menuControlsTop()).width(BUTTON_WIDTH).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .pos(left + BUTTONS_WIDTH - BUTTON_WIDTH, menuControlsTop()).width(BUTTON_WIDTH).build());
    }

    @Override
    public boolean setPage(int page) {
        turnedTo(page);
        return super.setPage(page);
    }

    @Override
    protected void pageBack() {
        turnedTo(page - 1);
        super.pageBack();
    }

    @Override
    protected void pageForward() {
        turnedTo(page + 1);
        super.pageForward();
    }

    private void turnedTo(int page) {
        this.page = Math.clamp(page, 0, pages.size() - 1);
        lastPage = this.page;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        HandbookPages.Page shown = pages.get(page);
        int left = (width - IMAGE_WIDTH) / 2 + PAGE_TEXT_X_OFFSET;
        int top = menuControlsTop() - IMAGE_HEIGHT - 2 + PAGE_TEXT_Y_OFFSET + shown.iconLine() * HandbookPages.LINE_HEIGHT;
        for (int i = 0; i < shown.icons().size(); i++) {
            ItemStack icon = shown.icons().get(i);
            int x = left + i % HandbookPages.ICONS_PER_ROW * ICON_DISTANCE;
            int y = top + i / HandbookPages.ICONS_PER_ROW * HandbookPages.ICON_LINES * HandbookPages.LINE_HEIGHT;
            graphics.fakeItem(icon, x, y);
            if (mouseX >= x && mouseX < x + ICON_SIZE && mouseY >= y && mouseY < y + ICON_SIZE) {
                graphics.setTooltipForNextFrame(font, icon.getHoverName(), mouseX, mouseY);
            }
        }
    }
}
