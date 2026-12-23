package io.github.michaeljbigelow.electricitypower.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import java.io.IOException;
import java.nio.ByteBuffer;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The files of the radio programs, read in the same way as in the game. */
class RadioProgramFilesTest {
    @ParameterizedTest
    @EnumSource
    void recordingIsAsLongAsTheProgramSays(RadioProgram program) throws IOException {
        String path = "/assets/electricitypower/sounds/" + program.soundFile().getPath() + ".ogg";
        var file = RadioProgramFilesTest.class.getResourceAsStream(path);
        assertNotNull(file, path);
        try (var sound = new JOrbisAudioStream(file)) {
            assertEquals(1, sound.getFormat().getChannels(), "The game cannot make stereo sound quieter with the distance");
            ByteBuffer samples = sound.readAll();
            double seconds = samples.remaining() / 2 / (double) sound.getFormat().getSampleRate();
            assertEquals(program.seconds(), seconds, 0.001);
            assertTrue(loudest(samples) > 5000, "The recording is silent");
        }
    }

    private static int loudest(ByteBuffer samples) {
        int loudest = 0;
        while (samples.remaining() >= 2) {
            loudest = Math.max(loudest, Math.abs(samples.getShort()));
        }
        return loudest;
    }
}
