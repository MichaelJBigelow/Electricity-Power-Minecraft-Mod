package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** The sound of a video or a radio program. It comes from a block and gets quieter with the distance. */
final class LoopingSound extends AbstractTickableSoundInstance {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final PlaybackClock clock;
    private volatile boolean failed;
    private volatile boolean ended;

    LoopingSound(Identifier name, BlockPos pos, PlaybackClock clock) {
        super(SoundEvent.createVariableRangeEvent(name), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.clock = clock;
        Vec3 center = Vec3.atCenterOf(pos);
        x = center.x;
        y = center.y;
        z = center.z;
        looping = true;
    }

    /** Otherwise there would be no sound after somebody turns up the volume. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        var resources = Minecraft.getInstance().getResourceManager();
        CompletableFuture<AudioStream> stream = CompletableFuture.supplyAsync(() -> {
            try {
                return new LoopingAudioStream(() -> new JOrbisAudioStream(resources.open(sound.getPath())),
                        clock.position(System.nanoTime()), this::follow);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.nonCriticalIoPool());
        stream.whenComplete((result, error) -> {
            if (error != null) {
                LOGGER.error("Cannot play the sound {}", sound.getPath(), error);
                failed = true;
            }
        });
        return stream;
    }

    private void follow(double heard) {
        // When the game stops a sound, it asks for several parts at once, although nobody has heard the ones before.
        if (!ended) {
            clock.follow(heard, System.nanoTime());
        }
    }

    @Override
    public void tick() {
        if (failed) {
            stop();
        }
    }

    boolean hasFailed() {
        return failed;
    }

    void end() {
        ended = true;
        stop();
    }
}
