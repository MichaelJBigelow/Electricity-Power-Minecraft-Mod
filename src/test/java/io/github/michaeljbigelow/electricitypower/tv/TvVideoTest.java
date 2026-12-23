package io.github.michaeljbigelow.electricitypower.tv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TvVideoTest {
    @Test
    void onlyChannelTwoHasAVideo() {
        for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
            if (channel == 2) {
                assertEquals(TvVideo.POTATO_JETPACKS, TvVideo.onChannel(channel));
            } else {
                assertNull(TvVideo.onChannel(channel));
            }
        }
    }
}
