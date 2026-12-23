package io.github.michaeljbigelow.electricitypower.tv;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Finds out which video a link to YouTube leads to. The mod only ever keeps the id of the video and never the text that
 * somebody typed, so a TV on a server cannot lead the other players to any other website.
 */
public final class YouTubeLink {
    /** How many characters the id of a video has. */
    public static final int ID_LENGTH = 11;
    /** Longer links are not accepted. Those that YouTube makes itself are much shorter, even with a playlist. */
    public static final int MAX_LENGTH = 256;

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{" + ID_LENGTH + "}");
    private static final Pattern LINK = Pattern.compile("(?:https?://)?(?:(?:www|m|music)\\.)?"
            + "(?:youtu\\.be/|youtube(?:-nocookie)?\\.com/(?:(?:embed|shorts|live)/|watch/?\\?(?:[^#]*&)?v=))"
            + "(" + ID.pattern() + ")(?:[/?&#].*)?", Pattern.CASE_INSENSITIVE);

    private YouTubeLink() {
    }

    /** The id of the video, or null if the text is not a link to a video on YouTube. */
    public static @Nullable String videoId(String text) {
        String link = text.strip();
        if (link.length() > MAX_LENGTH) {
            return null;
        }
        Matcher matcher = LINK.matcher(link);
        return matcher.matches() ? matcher.group(1) : null;
    }

    static boolean isVideoId(String text) {
        return ID.matcher(text).matches();
    }

    /** The shortest link to a video. */
    public static String shortLink(String videoId) {
        return "youtu.be/" + videoId;
    }
}
