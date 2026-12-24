package io.github.michaeljbigelow.electricitypower.tv;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/**
 * The videos that are a part of the mod: the programs of the TV and the cartoons on the VHS tapes. {@code
 * tools/convert_tv_video.py} makes their files. docs/blocks.md says where they come from. Channel 1 has no video on purpose and
 * always shows static.
 */
public enum TvVideo {
    POTATO_JETPACKS("potato_jetpacks", 2),
    FIDDLESTICKS("fiddlesticks", 3),
    ANIMAL_CRACKERS("animal_crackers", 4),
    HOG_WILD("hog_wild", 5),
    THE_BIG_TRAIL("the_big_trail", 6),
    WHITE_ZOMBIE("white_zombie", 7),
    DISORDER_IN_THE_COURT("disorder_in_the_court", 8),
    THE_LITTLE_PRINCESS("the_little_princess", 9),
    GULLIVERS_TRAVELS("gullivers_travels", 10),
    THE_SUNSHINE_MAKERS("the_sunshine_makers", DyeColor.YELLOW),
    BALLOON_LAND("balloon_land", DyeColor.RED),
    THE_GOLDEN_EGG("the_golden_egg", DyeColor.ORANGE),
    THE_COBWEB_HOTEL("the_cobweb_hotel", DyeColor.PURPLE),
    PLAY_SAFE("play_safe", DyeColor.BLUE),
    CHRISTMAS_ONCE_A_YEAR("christmas_once_a_year", DyeColor.GREEN),
    PIGS_IN_A_POLKA("pigs_in_a_polka", DyeColor.PINK),
    THE_FRIENDLY_GHOST("the_friendly_ghost", DyeColor.WHITE),
    DOGGONE_TIRED("doggone_tired", DyeColor.BROWN),
    A_IS_FOR_ATOM("a_is_for_atom", DyeColor.LIME);

    /** The same number as in the script. */
    public static final int FRAMES_PER_SECOND = 15;

    /** All videos that are on a VHS tape. */
    public static final List<TvVideo> TAPES = Arrays.stream(values()).filter(video -> video.label != null).toList();
    private static final int NO_CHANNEL = 0;

    private final String name;
    private final int channel;
    private final @Nullable DyeColor label;

    /** A program of the TV. */
    TvVideo(String name, int channel) {
        this.name = name;
        this.channel = channel;
        label = null;
    }

    /** A cartoon on a VHS tape. */
    TvVideo(String name, DyeColor label) {
        this.name = name;
        channel = NO_CHANNEL;
        this.label = label;
    }

    /** The video that always runs on a channel, or null if there is none. */
    public static @Nullable TvVideo onChannel(int channel) {
        for (TvVideo video : values()) {
            if (video.channel == channel) {
                return video;
            }
        }
        return null;
    }

    /** The name of the item with this video. Only for {@link #TAPES}. */
    public String tapeId() {
        return "vhs_tape_" + name;
    }

    /** The color of the label on the tape, or null if there is no tape. */
    public @Nullable DyeColor label() {
        return label;
    }

    /** The title in the language file. Only for {@link #TAPES}. */
    public String titleKey() {
        return "tape.electricitypower." + name;
    }

    /** The file with all pictures. */
    public Identifier pictures() {
        return ElectricityPower.id("tv/" + name + ".mjpeg");
    }

    /** The name of the sound in sounds.json. */
    public Identifier sound() {
        return ElectricityPower.id("tv." + name);
    }

    /** The file with the sound, without the folder "sounds" and the ending. */
    public Identifier soundFile() {
        return ElectricityPower.id("tv/" + name);
    }
}
