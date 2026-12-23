package io.github.michaeljbigelow.electricitypower.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Plays a long sound at a block, but only while the player is close enough to hear it. */
final class BlockSoundPlayer {
    /** Nobody can hear the block from farther away than 16 blocks. The game can only play a few sounds like this at once. */
    private static final double STARTS = 18;
    private static final double ENDS = 24;
    /** How many ticks to wait before trying again, if the game could not play the sound. */
    private static final int RETRY = 40;

    private final Identifier name;
    private final BlockPos pos;
    private final PlaybackClock clock;
    private @Nullable LoopingSound sound;
    private int wait;

    /** @param clock knows which part of the sound is on. The sound corrects it */
    BlockSoundPlayer(Identifier name, BlockPos pos, PlaybackClock clock) {
        this.name = name;
        this.pos = pos;
        this.clock = clock;
    }

    /** Also has to be called while the game is paused. */
    void tick(Minecraft minecraft) {
        clock.setPaused(minecraft.isPaused(), System.nanoTime());
        if (minecraft.isPaused()) {
            return;
        }
        double distance = Math.sqrt(minecraft.gameRenderer.mainCamera().position().distanceToSqr(Vec3.atCenterOf(pos)));
        if (sound != null && distance > ENDS) {
            stop();
        }
        if (wait > 0) {
            wait--;
        } else if (distance < STARTS && (sound == null
                || !sound.hasFailed() && !minecraft.getSoundManager().isActive(sound))) {
            sound = new LoopingSound(name, pos, clock);
            minecraft.getSoundManager().play(sound);
            wait = RETRY;
        }
    }

    void stop() {
        if (sound != null) {
            sound.end();
            sound = null;
        }
    }
}
