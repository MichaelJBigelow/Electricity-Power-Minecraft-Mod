package io.github.michaeljbigelow.electricitypower.tv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class YouTubeLinkTest {
    private static final String ID = "cYqEEqnL1OQ";

    @Test
    void findsTheVideoInEveryKindOfLink() {
        for (String link : new String[] {
                "https://www.youtube.com/watch?v=" + ID,
                "http://youtube.com/watch?v=" + ID,
                "youtube.com/watch?v=" + ID,
                "HTTPS://WWW.YouTube.com/watch?v=" + ID,
                "https://m.youtube.com/watch?v=" + ID,
                "https://music.youtube.com/watch?v=" + ID + "&feature=share",
                "https://www.youtube.com/watch?v=" + ID + "&t=42s",
                "https://www.youtube.com/watch?list=PL123&v=" + ID,
                "https://www.youtube.com/watch?v=" + ID + "#comments",
                "https://youtu.be/" + ID,
                "https://youtu.be/" + ID + "?si=abc_DEF",
                "https://www.youtube.com/shorts/" + ID,
                "https://www.youtube.com/live/" + ID + "?feature=share",
                "https://www.youtube.com/embed/" + ID,
                "https://www.youtube-nocookie.com/embed/" + ID,
                "  https://youtu.be/" + ID + " "}) {
            assertEquals(ID, YouTubeLink.videoId(link), link);
        }
    }

    @Test
    void rejectsEverythingElse() {
        for (String text : new String[] {
                "",
                ID,
                "https://www.youtube.com",
                "https://www.youtube.com/@somebody",
                "https://www.youtube.com/playlist?list=PL123",
                "https://www.youtube.com/watch?v=tooShort",
                "https://www.youtube.com/watch?v=" + ID + "X",
                "https://www.youtube.com/watch?xv=" + ID,
                "https://youtu.be/cYqEE nL1OQ",
                "https://example.com/watch?v=" + ID,
                "https://youtube.com.example.com/watch?v=" + ID,
                "https://example.com/https://youtu.be/" + ID,
                "https://notyoutube.com/watch?v=" + ID,
                "javascript:youtu.be/" + ID,
                "https://youtu.be/" + ID + "?" + "x".repeat(YouTubeLink.MAX_LENGTH)}) {
            assertNull(YouTubeLink.videoId(text), text);
        }
    }

    @Test
    void understandsItsOwnLinks() {
        assertEquals(ID, YouTubeLink.videoId(YouTubeLink.shortLink(ID)));
    }
}
