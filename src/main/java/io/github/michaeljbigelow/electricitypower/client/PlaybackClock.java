package io.github.michaeljbigelow.electricitypower.client;

/**
 * Knows which part of a video or a radio program is on right now. It runs by itself, so that a video also works without sound, but the sound
 * corrects it: pictures can wait or skip something without anybody noticing, sound cannot.
 *
 * <p>The sound runs in another thread, so everything here is synchronized.
 */
final class PlaybackClock {
    /** Smaller differences between picture and sound are not visible. Correcting them would only make the picture stutter. */
    static final double TOLERANCE = 0.1;
    private static final double NANOS_PER_SECOND = 1e9;

    private final double length;
    private double position;
    private long updated;
    private boolean paused;

    /**
     * @param length of the whole video or program, in seconds
     * @param position where to start, in seconds. It can be after the end, if it has already started again
     * @param now the time of {@link System#nanoTime()}
     */
    PlaybackClock(double length, double position, long now) {
        this.length = length;
        this.position = wrap(position);
        updated = now;
    }

    private double wrap(double seconds) {
        double rest = seconds % length;
        return rest < 0 ? rest + length : rest;
    }

    synchronized void setPaused(boolean paused, long now) {
        position(now);
        this.paused = paused;
    }

    /** Which part is on, in seconds after the start. */
    synchronized double position(long now) {
        if (!paused) {
            position = wrap(position + (now - updated) / NANOS_PER_SECOND);
        }
        updated = now;
        return position;
    }

    /** @param heard the part that can be heard right now, in seconds */
    synchronized void follow(double heard, long now) {
        double behind = wrap(heard - position(now) + length / 2) - length / 2;
        if (Math.abs(behind) > TOLERANCE) {
            position = wrap(heard);
        }
    }
}
