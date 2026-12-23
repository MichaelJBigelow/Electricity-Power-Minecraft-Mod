package io.github.michaeljbigelow.electricitypower.tv;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * The videos that are a part of the mod. {@code tools/convert_tv_video.py} makes their files. docs/blocks.md says where the
 * movies come from. Channel 1 has no video on purpose and always shows static.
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
    GULLIVERS_TRAVELS("gullivers_travels", 10);

    /** The same number as in the script. */
    public static final int FRAMES_PER_SECOND = 15;

    private final String name;
    private final int channel;

    TvVideo(String name, int channel) {
        this.name = name;
        this.channel = channel;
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
