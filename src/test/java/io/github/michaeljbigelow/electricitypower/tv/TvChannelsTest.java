package io.github.michaeljbigelow.electricitypower.tv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class TvChannelsTest {
    private static TvChannels onlyFirstAndLast() {
        List<String> videos = new ArrayList<>(Collections.nCopies(TvChannels.COUNT, TvChannels.NOTHING));
        videos.set(0, "aaaaaaaaaaa");
        videos.set(TvChannels.COUNT - 1, "-_-_-_-_-_9");
        return new TvChannels(videos);
    }

    @Test
    void newTvHasTheDefaultVideoOnAllTenChannels() {
        assertEquals(10, TvChannels.DEFAULT.videos().size());
        assertTrue(TvChannels.DEFAULT.videos().stream().allMatch(YouTubeLink.videoId(
                "https://www.youtube.com/watch?v=cYqEEqnL1OQ")::equals));
    }

    @Test
    void channelsStartAtOne() {
        TvChannels channels = onlyFirstAndLast();
        assertEquals("aaaaaaaaaaa", channels.video(1));
        assertFalse(channels.hasVideo(2));
        assertEquals("-_-_-_-_-_9", channels.video(10));
    }

    @Test
    void rejectsWrongNumberOfChannelsAndWrongVideos() {
        assertThrows(IllegalArgumentException.class, () -> new TvChannels(List.of("aaaaaaaaaaa")));
        assertThrows(IllegalArgumentException.class, () -> new TvChannels(Collections.nCopies(11, "")));
        assertThrows(IllegalArgumentException.class, () -> new TvChannels(Collections.nCopies(10, "../evil?x=1")));
    }

    @Test
    void savedChannelsCanBeLoadedAgain() {
        JsonElement saved = TvChannels.CODEC.encodeStart(JsonOps.INSTANCE, onlyFirstAndLast()).getOrThrow();
        assertEquals(onlyFirstAndLast(), TvChannels.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        assertTrue(TvChannels.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("[\"no\"]")).isError());
    }

    @Test
    void sentChannelsArriveUnchanged() {
        ByteBuf buffer = Unpooled.buffer();
        TvChannels.STREAM_CODEC.encode(buffer, onlyFirstAndLast());
        assertEquals(onlyFirstAndLast(), TvChannels.STREAM_CODEC.decode(buffer));
        assertFalse(buffer.isReadable());
    }
}
