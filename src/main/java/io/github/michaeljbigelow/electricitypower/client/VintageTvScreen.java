package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.VintageTvMenu;
import io.github.michaeljbigelow.electricitypower.tv.SaveTvChannels;
import io.github.michaeljbigelow.electricitypower.tv.TvChannels;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import io.github.michaeljbigelow.electricitypower.tv.YouTubeLink;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of the Vintage TV: a text field with a link to YouTube for every channel. A channel with a video of the mod only
 * shows its title.
 */
public class VintageTvScreen extends AbstractContainerScreen<VintageTvMenu> {
    public static final String FIELD_KEY = "container.electricitypower.vintage_tv.field";
    public static final String EMPTY_KEY = "container.electricitypower.vintage_tv.empty";
    public static final String INVALID_KEY = "container.electricitypower.vintage_tv.invalid";
    public static final String INCLUDED_KEY = "container.electricitypower.vintage_tv.included";
    public static final String SAVE_KEY = "container.electricitypower.vintage_tv.save";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/vintage_tv.png");
    private static final int TEXTURE_SIZE = 256;
    /** Higher than other dialogs, but it still fits into the smallest window. */
    private static final int HEIGHT = 230;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int INVALID_COLOR = 0xFFFF6060;

    private static final int FIELDS_Y = 18;
    private static final int ROW_HEIGHT = 18;
    private static final int FIELD_X = 24;
    private static final int FIELD_WIDTH = 144;
    private static final int FIELD_HEIGHT = 16;
    /** The numbers of the channels end here. */
    private static final int NUMBER_RIGHT = 20;
    private static final int BUTTON_X = 24;
    private static final int BUTTON_Y = 203;
    private static final int BUTTON_WIDTH = 144;
    private static final int BUTTON_HEIGHT = 18;

    private final List<EditBox> fields = new ArrayList<>();
    private Button save;

    public VintageTvScreen(VintageTvMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        // The game also calls this when the size of the window changes. What was typed so far stays.
        List<EditBox> oldFields = List.copyOf(fields);
        fields.clear();
        save = Button.builder(Component.translatable(SAVE_KEY), button -> save())
                .bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
            String text = !oldFields.isEmpty() ? oldFields.get(channel - 1).getValue()
                    : menu.channels().hasVideo(channel) ? YouTubeLink.shortLink(menu.channels().video(channel)) : "";
            fields.add(addField(channel, text));
        }
        addRenderableWidget(save);
        check();
    }

    private EditBox addField(int channel, String text) {
        EditBox field = new EditBox(font, leftPos + FIELD_X, topPos + rowY(channel), FIELD_WIDTH, FIELD_HEIGHT,
                Component.translatable(FIELD_KEY, channel));
        TvVideo included = TvVideo.onChannel(channel);
        if (included != null) {
            field.setValue(Component.translatable(included.titleKey()).getString());
            field.setEditable(false);
            field.setTooltip(Tooltip.create(Component.translatable(INCLUDED_KEY)));
            return addRenderableWidget(field);
        }
        field.setMaxLength(YouTubeLink.MAX_LENGTH);
        field.setHint(Component.translatable(EMPTY_KEY).withStyle(EditBox.DEFAULT_HINT_STYLE));
        field.setValue(text);
        field.moveCursorToStart(false);
        field.setResponder(value -> check());
        return addRenderableWidget(field);
    }

    private static int rowY(int channel) {
        return FIELDS_Y + (channel - 1) * ROW_HEIGHT;
    }

    /**
     * The id of the video that the field of a channel leads to, {@link TvChannels#NOTHING} if it is empty, or null if it is wrong.
     * The id of a channel with a video of the mod stays as it is.
     */
    private @Nullable String video(int channel) {
        if (TvVideo.onChannel(channel) != null) {
            return menu.channels().video(channel);
        }
        EditBox field = fields.get(channel - 1);
        return field.getValue().isBlank() ? TvChannels.NOTHING : YouTubeLink.videoId(field.getValue());
    }

    /** Marks the fields that are wrong. As long as there is one, nothing can be saved. */
    private void check() {
        boolean allValid = true;
        for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
            if (TvVideo.onChannel(channel) != null) {
                continue;
            }
            EditBox field = fields.get(channel - 1);
            boolean valid = video(channel) != null;
            field.setTextColor(valid ? EditBox.DEFAULT_TEXT_COLOR : INVALID_COLOR);
            field.setTooltip(valid ? null : Tooltip.create(Component.translatable(INVALID_KEY)));
            allValid &= valid;
        }
        save.active = allValid;
    }

    private void save() {
        ClientPacketDistributor.sendToServer(new SaveTvChannels(menu.containerId,
                new TvChannels(IntStream.rangeClosed(1, TvChannels.COUNT).mapToObj(this::video).toList())));
        onClose();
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
        for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
            String number = Integer.toString(channel);
            graphics.text(font, number, NUMBER_RIGHT - font.width(number), rowY(channel) + (FIELD_HEIGHT - font.lineHeight) / 2 + 1,
                    TEXT_COLOR, false);
        }
    }
}
