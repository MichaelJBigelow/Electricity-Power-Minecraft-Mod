package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.tv.TvProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

/**
 * Plays one video on one TV. It ends when the TV goes off or shows something else, and a new one begins the next time. The sound
 * always comes from the TV, also for the tape of a VCR.
 */
final class TvPlayer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int COLOR_CHANNELS = 4;

    private final VintageTvBlockEntity tv;
    private final TvProgram program;
    private final long startedAt;
    private final CompletableFuture<MotionJpeg> pictures;
    private final Identifier textureId;
    private @Nullable PlaybackClock clock;
    private @Nullable TextureResources texture;
    private int shownFrame = -1;
    private boolean failed;
    private @Nullable BlockSoundPlayer sound;

    TvPlayer(VintageTvBlockEntity tv, TvProgram program, CompletableFuture<MotionJpeg> pictures) {
        this.tv = tv;
        this.program = program;
        this.pictures = pictures;
        startedAt = program.source().startedAt();
        BlockPos pos = tv.getBlockPos();
        textureId = ElectricityPower.id("tv_screen/" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ());
    }

    TvVideo video() {
        return program.video();
    }

    /** Whether this is still what the TV shows. */
    boolean isCurrent(Minecraft minecraft) {
        return !tv.isRemoved() && tv.getLevel() == minecraft.level && program.equals(tv.program())
                && program.source().startedAt() == startedAt;
    }

    /** Also called while the game is paused. */
    void tick(Minecraft minecraft) {
        if (sound == null) {
            if (!pictures.isDone() || pictures.isCompletedExceptionally()) {
                return;
            }
            clock = new PlaybackClock((double) pictures.join().count() / TvVideo.FRAMES_PER_SECOND,
                    program.source().secondsSinceStart(), System.nanoTime());
            sound = new BlockSoundPlayer(video().sound(), tv.getBlockPos(), clock);
        }
        sound.tick(minecraft);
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
                LOGGER.error("Cannot show the video {}: {}", video().pictures(), STBImage.stbi_failure_reason());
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
        if (sound != null) {
            sound.stop();
        }
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(textureId);
            texture.close();
            texture = null;
        }
    }
}
