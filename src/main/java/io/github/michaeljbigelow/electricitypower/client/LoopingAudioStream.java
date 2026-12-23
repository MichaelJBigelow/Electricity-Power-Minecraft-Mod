package io.github.michaeljbigelow.electricitypower.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.DoubleConsumer;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;

/**
 * A long sound, which can start anywhere and begins again without a gap at the end.
 *
 * <p>The game asks for the first {@value #BUFFERS} parts before it starts to play, and then for another one whenever one is over.
 * From that, this class knows what can be heard, and tells it to the clock.
 */
final class LoopingAudioStream implements AudioStream {
    /** The same number as in {@link com.mojang.blaze3d.audio.Channel}. */
    static final int BUFFERS = 4;

    private final Source source;
    private final DoubleConsumer heard;
    private final AudioFormat format;
    /** Where each part begins that the game has, but has not finished yet. In seconds after the start of the sound. */
    private final Deque<Double> waiting = new ArrayDeque<>();
    private AudioStream stream;
    /** What was read, but not used yet. */
    private ByteBuffer rest = ByteBuffer.allocateDirect(0);
    /** How many bytes of the sound were used since it began the last time. */
    private long position;

    /** Opens the sound at its beginning. */
    @FunctionalInterface
    interface Source {
        AudioStream open() throws IOException;
    }

    /** @param start where to start, in seconds. @param heard gets the part that can be heard now, in seconds */
    LoopingAudioStream(Source source, double start, DoubleConsumer heard) throws IOException {
        this.source = source;
        this.heard = heard;
        stream = source.open();
        format = stream.getFormat();
        skipTo(start);
    }

    @Override
    public AudioFormat getFormat() {
        return format;
    }

    private double bytesPerSecond() {
        return (double) format.getFrameSize() * format.getSampleRate();
    }

    /** There is no table with the places in the file, so everything before has to be read. That takes less than a second. */
    private void skipTo(double seconds) throws IOException {
        long bytes = (long) (seconds * format.getSampleRate()) * format.getFrameSize();
        while (position < bytes) {
            if (!rest.hasRemaining() && !readMore()) {
                // The sound is shorter than the clock says, so it begins again.
                return;
            }
            int skipped = (int) Math.min(rest.remaining(), bytes - position);
            rest.position(rest.position() + skipped);
            position += skipped;
        }
    }

    /** Reads the next piece. At the end, the sound begins again. @return whether it is still the same round */
    private boolean readMore() throws IOException {
        rest = stream.read((int) bytesPerSecond());
        if (rest.hasRemaining()) {
            return true;
        }
        stream.close();
        stream = source.open();
        position = 0;
        rest = stream.read((int) bytesPerSecond());
        if (!rest.hasRemaining()) {
            throw new IOException("The sound is empty");
        }
        return false;
    }

    @Override
    public ByteBuffer read(int size) throws IOException {
        if (!rest.hasRemaining()) {
            readMore();
        }
        waiting.add(position / bytesPerSecond());
        ByteBuffer result = ByteBuffer.allocateDirect(size).order(rest.order());
        while (result.hasRemaining()) {
            if (!rest.hasRemaining()) {
                readMore();
            }
            int length = Math.min(rest.remaining(), result.remaining());
            result.put(rest.slice(rest.position(), length));
            rest.position(rest.position() + length);
            position += length;
        }
        while (waiting.size() > BUFFERS) {
            waiting.remove();
        }
        if (waiting.size() == BUFFERS) {
            heard.accept(waiting.element());
        }
        return result.flip();
    }

    @Override
    public void close() throws IOException {
        stream.close();
    }
}
