package io.github.michaeljbigelow.electricitypower.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PlaybackClockTest {
    private static final double EXACT = 1e-6;

    private static long seconds(double seconds) {
        return (long) (seconds * 1e9);
    }

    @Test
    void startsAgainAtTheEnd() {
        PlaybackClock clock = new PlaybackClock(10, 0, seconds(100));
        assertEquals(0, clock.position(seconds(100)), EXACT);
        assertEquals(9.5, clock.position(seconds(109.5)), EXACT);
        assertEquals(0.5, clock.position(seconds(110.5)), EXACT);
        assertEquals(3, clock.position(seconds(143)), EXACT);
    }

    @Test
    void canStartInALaterRound() {
        assertEquals(4, new PlaybackClock(10, 34, 0).position(0), EXACT);
    }

    @Test
    void standsStillDuringAPause() {
        PlaybackClock clock = new PlaybackClock(10, 0, 0);
        clock.setPaused(true, seconds(2));
        assertEquals(2, clock.position(seconds(5)), EXACT);
        clock.setPaused(false, seconds(7));
        assertEquals(3, clock.position(seconds(8)), EXACT);
    }

    @Test
    void followsTheSoundOnlyIfTheDifferenceIsVisible() {
        PlaybackClock clock = new PlaybackClock(10, 5, 0);
        clock.follow(5.05, 0);
        assertEquals(5, clock.position(0), EXACT);
        clock.follow(4.7, 0);
        assertEquals(4.7, clock.position(0), EXACT);
        clock.follow(6, seconds(1));
        assertEquals(6, clock.position(seconds(1)), EXACT);
    }

    /** Just before and just after the start are close together, not a whole video apart. */
    @Test
    void comparesAcrossTheEnd() {
        PlaybackClock clock = new PlaybackClock(10, 9.98, 0);
        clock.follow(0.02, 0);
        assertEquals(9.98, clock.position(0), EXACT);
        clock.follow(0.3, 0);
        assertEquals(0.3, clock.position(0), EXACT);
    }
}
