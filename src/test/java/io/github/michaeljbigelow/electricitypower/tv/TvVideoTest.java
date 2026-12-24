package io.github.michaeljbigelow.electricitypower.tv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import org.junit.jupiter.api.Test;

class TvVideoTest {
    @Test
    void channelOneIsStatic() {
        assertNull(TvVideo.onChannel(1));
    }

    @Test
    void allOtherChannelsHaveTheirOwnVideo() {
        TvVideo[] videos = TvVideo.values();
        for (int channel = 2; channel <= 10; channel++) {
            assertEquals(videos[channel - 2], TvVideo.onChannel(channel));
        }
    }

    @Test
    void allOtherVideosAreOnTapes() {
        TvVideo[] videos = TvVideo.values();
        assertEquals(10, TvVideo.TAPES.size());
        assertEquals(List.of(videos).subList(9, videos.length), TvVideo.TAPES);
    }

    /** The color is the only difference between the recipes. */
    @Test
    void everyTapeHasAnotherColor() {
        assertEquals(TvVideo.TAPES.size(), TvVideo.TAPES.stream().map(TvVideo::label).distinct().count());
    }
}
