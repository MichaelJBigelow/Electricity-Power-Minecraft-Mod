package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.handbook.Handbook;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

/**
 * Splits the {@link Handbook} into pages. A text that is too long for a page goes on on the next one, so it does not matter how
 * long the texts of a translation are.
 */
final class HandbookPages {
    /** The same as in {@code BookViewScreen}. */
    static final int LINE_HEIGHT = 9;
    private static final int LINES = 14;
    private static final int WIDTH = 114;
    /** The empty lines that make room for a row of pictures. */
    static final int ICON_LINES = 2;
    /** How many pictures fit next to each other. */
    static final int ICONS_PER_ROW = 5;

    private static final int TITLE_COLOR = 0x8C4834;
    private static final int LINK_COLOR = 0x1F4E9E;

    /**
     * @param icons what is drawn below the title
     * @param iconLine the line of the text where the pictures start
     */
    record Page(Component text, List<ItemStack> icons, int iconLine) {
    }

    private final Font font;
    private final PowerSettings settings;
    private final List<Page> pages = new ArrayList<>();
    /** The number of the first page of every chapter and topic, counted from 1. */
    private final Map<Object, Integer> starts = new HashMap<>();

    private HandbookPages(Font font, PowerSettings settings) {
        this.font = font;
        this.settings = settings;
    }

    static List<Page> create(Font font, PowerSettings settings) {
        // The links need the numbers of pages that come later. The first round finds them out.
        HandbookPages draft = new HandbookPages(font, settings);
        draft.addAll(Map.of());
        HandbookPages book = new HandbookPages(font, settings);
        book.addAll(draft.starts);
        return List.copyOf(book.pages);
    }

    private void addAll(Map<Object, Integer> targets) {
        MutableComponent contents = Component.empty().append(Component.translatable(Handbook.INTRO_KEY)).append("\n");
        Handbook.CHAPTERS.forEach(chapter -> contents.append("\n").append(link(chapter.title(), targets.get(chapter))));
        add(new ItemStack(ModItems.HANDBOOK.get()).getHoverName(), List.of(), contents);
        for (Handbook.Chapter chapter : Handbook.CHAPTERS) {
            starts.put(chapter, pages.size() + 1);
            MutableComponent topics = Component.empty();
            chapter.topics().forEach(topic -> topics.append("\n").append(link(topic.title(), targets.get(topic))));
            add(chapter.title(), List.of(), topics);
            for (Handbook.Topic topic : chapter.topics()) {
                starts.put(topic, pages.size() + 1);
                add(topic.title(), topic.stacks(), topic.text(settings));
            }
        }
    }

    private static Component link(Component title, Integer page) {
        Style style = Style.EMPTY.withColor(LINK_COLOR);
        return title.copy().withStyle(page == null ? style : style.withClickEvent(new ClickEvent.ChangePage(page)));
    }

    private void add(Component title, List<ItemStack> icons, Component text) {
        List<Component> lines = new ArrayList<>(split(title.copy().withStyle(ChatFormatting.BOLD).withColor(TITLE_COLOR)));
        int iconLine = lines.size();
        int iconRows = Math.ceilDiv(icons.size(), ICONS_PER_ROW);
        for (int i = 0; i < iconRows * ICON_LINES; i++) {
            lines.add(CommonComponents.EMPTY);
        }
        lines.addAll(split(text));
        boolean first = true;
        while (!lines.isEmpty()) {
            List<Component> page = lines.subList(0, endOfPage(lines));
            pages.add(new Page(CommonComponents.joinLines(page), first ? icons : List.of(), iconLine));
            first = false;
            page.clear();
            // An empty line between two paragraphs is not needed at the top of a page.
            while (!lines.isEmpty() && isEmpty(lines.getFirst())) {
                lines.removeFirst();
            }
        }
    }

    /** How many lines go on the next page. A paragraph is not torn apart, unless that would leave most of the page empty. */
    private static int endOfPage(List<Component> lines) {
        if (lines.size() <= LINES) {
            return lines.size();
        }
        for (int end = LINES; end > LINES / 2; end--) {
            if (isEmpty(lines.get(end))) {
                return end;
            }
        }
        return LINES;
    }

    private static boolean isEmpty(Component line) {
        return line.getString().isBlank();
    }

    private List<Component> split(Component text) {
        return font.getSplitter().splitLines(text, WIDTH, Style.EMPTY).stream().map(HandbookPages::toComponent).toList();
    }

    private static Component toComponent(FormattedText line) {
        MutableComponent component = Component.empty();
        line.visit((style, part) -> {
            component.append(Component.literal(part).withStyle(style));
            return Optional.empty();
        }, Unit.INSTANCE, Style.EMPTY);
        return component;
    }
}
