package io.github.michaeljbigelow.electricitypower.client;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** All pictures of a video. The file is nothing but one JPEG file directly after the other. */
final class MotionJpeg {
    private static final int START_OF_IMAGE = 0xD8;
    private static final int END_OF_IMAGE = 0xD9;
    private static final int START_OF_SCAN = 0xDA;

    private final List<ByteBuffer> frames;

    private MotionJpeg(List<ByteBuffer> frames) {
        this.frames = frames;
    }

    /** @throws IllegalArgumentException if the file is damaged or empty */
    static MotionJpeg read(byte[] file) {
        // The decoder of the game can only read memory that does not belong to Java.
        ByteBuffer data = ByteBuffer.allocateDirect(file.length).put(file).flip();
        List<ByteBuffer> frames = new ArrayList<>();
        try {
            for (int start = 0; start < file.length; ) {
                int end = endOfImage(data, start);
                frames.add(data.slice(start, end - start));
                start = end;
            }
        } catch (IndexOutOfBoundsException e) {
            throw new IllegalArgumentException("The last picture is not complete", e);
        }
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("There are no pictures");
        }
        return new MotionJpeg(frames);
    }

    private static int endOfImage(ByteBuffer data, int start) {
        if (marker(data, start) != START_OF_IMAGE) {
            throw new IllegalArgumentException("No picture starts at byte " + start);
        }
        // First there are several parts that begin with their length. They can have any bytes, so they are skipped.
        int position = start + 2;
        int marker;
        do {
            marker = marker(data, position);
            position += 2 + Short.toUnsignedInt(data.getShort(position + 2));
        } while (marker != START_OF_SCAN);
        // Then comes the picture itself, where the byte 0xFF is always marked, so the end cannot be mistaken.
        while (data.get(position) != (byte) 0xFF || Byte.toUnsignedInt(data.get(position + 1)) != END_OF_IMAGE) {
            position++;
        }
        return position + 2;
    }

    private static int marker(ByteBuffer data, int position) {
        if (data.get(position) != (byte) 0xFF) {
            throw new IllegalArgumentException("Damaged picture at byte " + position);
        }
        return Byte.toUnsignedInt(data.get(position + 1));
    }

    int count() {
        return frames.size();
    }

    /** One picture as a JPEG file. */
    ByteBuffer frame(int index) {
        return frames.get(index).duplicate();
    }
}
