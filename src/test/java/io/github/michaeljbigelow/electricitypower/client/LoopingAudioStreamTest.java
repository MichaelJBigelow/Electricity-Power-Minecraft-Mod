package io.github.michaeljbigelow.electricitypower.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import org.junit.jupiter.api.Test;

class LoopingAudioStreamTest {
    /** Ten samples per second, so one second has 20 bytes. */
    private static final int RATE = 10;
    private static final int SECOND = 2 * RATE;

    private int opened;
    private int closed;
    private final List<Double> heard = new ArrayList<>();

    /** Every sample is its own number. As in the game, the pieces do not have the size that was asked for. */
    private class Numbers implements AudioStream {
        private final int samples;
        private int next;

        private Numbers(int samples) {
            this.samples = samples;
            opened++;
        }

        @Override
        public AudioFormat getFormat() {
            return new AudioFormat(RATE, 16, 1, true, false);
        }

        @Override
        public ByteBuffer read(int expectedSize) {
            int count = Math.min(7, samples - next);
            ByteBuffer result = ByteBuffer.allocateDirect(count * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < count; i++) {
                result.putShort((short) next++);
            }
            return result.flip();
        }

        @Override
        public void close() {
            closed++;
        }
    }

    private LoopingAudioStream stream(int samples, double start) throws IOException {
        return new LoopingAudioStream(() -> new Numbers(samples), start, heard::add);
    }

    private static List<Integer> read(LoopingAudioStream stream) throws IOException {
        ByteBuffer part = stream.read(SECOND);
        assertEquals(SECOND, part.remaining());
        List<Integer> samples = new ArrayList<>();
        while (part.hasRemaining()) {
            samples.add((int) part.order(ByteOrder.LITTLE_ENDIAN).getShort());
        }
        return samples;
    }

    @Test
    void beginsAgainWithoutAGap() throws IOException {
        LoopingAudioStream stream = stream(25, 0);
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9), read(stream));
        read(stream);
        assertEquals(List.of(20, 21, 22, 23, 24, 0, 1, 2, 3, 4), read(stream));
        assertEquals(List.of(5, 6, 7, 8, 9, 10, 11, 12, 13, 14), read(stream));
        stream.close();
        assertEquals(opened, closed);
    }

    @Test
    void startsInTheMiddle() throws IOException {
        assertEquals(List.of(12, 13, 14, 15, 16, 17, 18, 19, 20, 21), read(stream(25, 1.2)));
        assertEquals(List.of(24, 0, 1, 2, 3, 4, 5, 6, 7, 8), read(stream(25, 2.4)));
    }

    /** The game has four parts in advance. Whenever it asks for another one, it has finished the oldest. */
    @Test
    void knowsWhatCanBeHeard() throws IOException {
        LoopingAudioStream stream = stream(60, 1);
        for (int i = 0; i < 3; i++) {
            read(stream);
        }
        assertEquals(List.of(), heard);
        for (int i = 0; i < 5; i++) {
            read(stream);
        }
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 5.0), heard);
        read(stream);
        assertEquals(0.0, heard.getLast());
    }

    @Test
    void rejectsAnEmptySound() throws IOException {
        LoopingAudioStream stream = stream(0, 0);
        assertThrows(IOException.class, () -> stream.read(SECOND));
    }
}
