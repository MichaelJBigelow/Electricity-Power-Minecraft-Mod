package io.github.michaeljbigelow.electricitypower.tv;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The videos from YouTube on the channels of a TV. A channel with a {@link TvVideo} shows that instead.
 *
 * @param videos the id of the YouTube video of every channel, or {@link #NOTHING}. The first one belongs to channel 1
 */
public record TvChannels(List<String> videos) {
    public static final int COUNT = 10;
    /** Instead of a video, for a channel without one. */
    public static final String NOTHING = "";
    public static final String DEFAULT_VIDEO = "cYqEEqnL1OQ";
    /** The channels of a new TV. */
    public static final TvChannels DEFAULT = new TvChannels(Collections.nCopies(COUNT, DEFAULT_VIDEO));

    public static final Codec<TvChannels> CODEC = Codec.STRING.listOf().comapFlatMap(videos -> isValid(videos)
            ? DataResult.success(new TvChannels(videos))
            : DataResult.error(() -> "Not the channels of a TV: " + videos), TvChannels::videos);

    public static final StreamCodec<ByteBuf, TvChannels> STREAM_CODEC = ByteBufCodecs.stringUtf8(YouTubeLink.ID_LENGTH)
            .apply(ByteBufCodecs.fixedSizeList(COUNT)).map(TvChannels::new, TvChannels::videos);

    public TvChannels {
        if (!isValid(videos)) {
            throw new IllegalArgumentException("Not the channels of a TV: " + videos);
        }
        videos = List.copyOf(videos);
    }

    private static boolean isValid(List<String> videos) {
        return videos.size() == COUNT
                && videos.stream().allMatch(video -> video.equals(NOTHING) || YouTubeLink.isVideoId(video));
    }

    /** The id of the video on a channel, or {@link #NOTHING}. @param channel from 1 to {@link #COUNT} */
    public String video(int channel) {
        return videos.get(channel - 1);
    }

    public boolean hasVideo(int channel) {
        return !video(channel).equals(NOTHING);
    }
}
