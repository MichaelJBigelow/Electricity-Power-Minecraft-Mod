package io.github.michaeljbigelow.electricitypower.tv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TvVideoTest {
    @Test
    void channelOneIsStatic() {
        assertNull(TvVideo.onChannel(1));
    }

    @Test
    void allOtherChannelsHaveTheirOwnVideo() {
        TvVideo[] videos = TvVideo.values();
        assertEquals(9, videos.length);
        for (int channel = 2; channel <= 10; channel++) {
            assertEquals(videos[channel - 2], TvVideo.onChannel(channel));
        }
    }
}
