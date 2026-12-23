package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

/** Plays one video on one TV. It ends when the TV goes to another channel or off, and a new one begins the next time. */
final class TvPlayer {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Nobody can hear a TV that is farther away than 16 blocks. The game can only play a few sounds like this at once. */
    private static final double SOUND_STARTS = 18;
    private static final double SOUND_ENDS = 24;
    /** How many ticks to wait before trying again, if the game could not play the sound. */
    private static final int SOUND_RETRY = 40;
    private static final int COLOR_CHANNELS = 4;

    private final VintageTvBlockEntity tv;
    private final TvVideo video;
    private final long startedAt;
    private final CompletableFuture<MotionJpeg> pictures;
    private final Identifier textureId;
    private @Nullable PlaybackClock clock;
    private @Nullable TextureResources texture;
    private int shownFrame = -1;
    private boolean failed;
    private @Nullable TvSound sound;
    private int soundWait;

    TvPlayer(VintageTvBlockEntity tv, TvVideo video, CompletableFuture<MotionJpeg> pictures) {
        this.tv = tv;
        this.video = video;
        this.pictures = pictures;
        startedAt = tv.startedAt();
        BlockPos pos = tv.getBlockPos();
        textureId = ElectricityPower.id("tv_screen/" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ());
    }

    /** Whether this is still what the TV shows. */
    boolean isCurrent(Minecraft minecraft) {
        return !tv.isRemoved() && tv.getLevel() == minecraft.level && VintageTvBlock.playing(tv.getBlockState()) == video
                && tv.startedAt() == startedAt;
    }

    /** Also called while the game is paused. */
    void tick(Minecraft minecraft) {
        if (clock == null) {
            if (!pictures.isDone() || pictures.isCompletedExceptionally() || tv.getLevel() == null) {
                return;
            }
            // Players who come later do not see the video from the start, but the same part as everybody else.
            double position = Math.max(0, tv.getLevel().getGameTime() - startedAt) / (double) SharedConstants.TICKS_PER_SECOND;
            clock = new PlaybackClock((double) pictures.join().count() / TvVideo.FRAMES_PER_SECOND, position, System.nanoTime());
        }
        clock.setPaused(minecraft.isPaused(), System.nanoTime());
        if (!minecraft.isPaused()) {
            tickSound(minecraft, clock);
        }
    }

    private void tickSound(Minecraft minecraft, PlaybackClock clock) {
        double distance = Math.sqrt(minecraft.gameRenderer.mainCamera().position().distanceToSqr(Vec3.atCenterOf(tv.getBlockPos())));
        if (sound != null && distance > SOUND_ENDS) {
            stopSound();
        }
        if (soundWait > 0) {
            soundWait--;
        } else if (distance < SOUND_STARTS && (sound == null
                || !sound.hasFailed() && !minecraft.getSoundManager().isActive(sound))) {
            sound = new TvSound(video, tv.getBlockPos(), clock);
            minecraft.getSoundManager().play(sound);
            soundWait = SOUND_RETRY;
        }
    }

    private void stopSound() {
        if (sound != null) {
            sound.end();
            sound = null;
        }
    }

    /** The texture with the picture for this moment, or null if there is none yet. Only for the render thread. */
    @Nullable Identifier picture() {
        if (clock == null || failed) {
            return null;
        }
        MotionJpeg frames = pictures.join();
        int frame = Math.min((int) (clock.position(System.nanoTime()) * TvVideo.FRAMES_PER_SECOND), frames.count() - 1);
        if (frame != shownFrame) {
            show(frames.frame(frame));
            shownFrame = frame;
        }
        return failed ? null : textureId;
    }

    private void show(ByteBuffer jpeg) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(jpeg, width, height, stack.mallocInt(1), COLOR_CHANNELS);
            if (pixels == null) {
                LOGGER.error("Cannot show the video {}: {}", video.pictures(), STBImage.stbi_failure_reason());
                failed = true;
                return;
            }
            try {
                if (texture == null) {
                    texture = createTexture(width.get(0), height.get(0));
                    Minecraft.getInstance().getTextureManager().registerProvider(textureId, new ExternalTextureProvider(texture));
                }
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.texture(), pixels, 0, 0, 0, 0,
                        width.get(0), height.get(0));
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        }
    }

    private TextureResources createTexture(int width, int height) {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture picture = device.createTexture(textureId::toString,
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        return new TextureResources(picture, device.createTextureView(picture),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    void close() {
        stopSound();
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(textureId);
            texture.close();
            texture = null;
        }
    }
}
