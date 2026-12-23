package io.github.michaeljbigelow.electricitypower.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import javax.imageio.ImageIO;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The files of the videos, read in the same way as in the game. */
class TvVideoFilesTest {
    private static byte[] file(String path) throws IOException {
        try (InputStream file = TvVideoFilesTest.class.getResourceAsStream("/assets/electricitypower/" + path)) {
            assertNotNull(file, path);
            return file.readAllBytes();
        }
    }

    private static BufferedImage image(MotionJpeg pictures, int frame) throws IOException {
        ByteBuffer jpeg = pictures.frame(frame);
        byte[] bytes = new byte[jpeg.remaining()];
        jpeg.get(bytes);
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    @ParameterizedTest
    @EnumSource
    void allPicturesAreComplete(TvVideo video) throws IOException {
        MotionJpeg pictures = MotionJpeg.read(file(video.pictures().getPath()));
        for (int frame = 0; frame < pictures.count(); frame += pictures.count() / 20) {
            BufferedImage image = image(pictures, frame);
            assertEquals(288, image.getWidth());
            assertEquals(224, image.getHeight());
        }
        assertNotNull(image(pictures, pictures.count() - 1));
    }

    @ParameterizedTest
    @EnumSource
    void soundIsAsLongAsThePictures(TvVideo video) throws IOException {
        int pictures = MotionJpeg.read(file(video.pictures().getPath())).count();
        try (var sound = new JOrbisAudioStream(new ByteArrayInputStream(file("sounds/" + video.soundFile().getPath() + ".ogg")))) {
            assertEquals(1, sound.getFormat().getChannels(), "The game cannot make stereo sound quieter with the distance");
            double seconds = sound.readAll().remaining() / 2 / (double) sound.getFormat().getSampleRate();
            assertEquals((double) pictures / TvVideo.FRAMES_PER_SECOND, seconds, 0.001);
        }
    }

    @Test
    void rejectsDamagedFiles() throws IOException {
        byte[] file = file(TvVideo.POTATO_JETPACKS.pictures().getPath());
        assertTrue(MotionJpeg.read(file).count() > 1);
        assertThrows(IllegalArgumentException.class, () -> MotionJpeg.read(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> MotionJpeg.read(new byte[100]));
        assertThrows(IllegalArgumentException.class, () -> MotionJpeg.read(Arrays.copyOf(file, 3000)));
    }
}
