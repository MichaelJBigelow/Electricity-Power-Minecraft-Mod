package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.logging.LogUtils;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.tv.TvProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/** All TVs near the player that play a video. */
public final class TvPlayers {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<VintageTvBlockEntity, TvPlayer> PLAYERS = new IdentityHashMap<>();
    /** The pictures need about as much memory as their file has, so they only stay as long as a TV plays them. */
    private static final Map<TvVideo, CompletableFuture<MotionJpeg>> PICTURES = new EnumMap<>(TvVideo.class);

    private TvPlayers() {
    }

    public static void register(IEventBus eventBus) {
        eventBus.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    /** Every TV that is on calls this in every tick. */
    public static void play(VintageTvBlockEntity tv) {
        if (PLAYERS.containsKey(tv)) {
            return;
        }
        TvProgram program = tv.program();
        if (program != null) {
            PLAYERS.put(tv, new TvPlayer(tv, program, PICTURES.computeIfAbsent(program.video(), TvPlayers::load)));
        }
    }

    /** The texture with the picture for this moment, or null if there is none yet. */
    static @Nullable Identifier picture(VintageTvBlockEntity tv) {
        TvPlayer player = PLAYERS.get(tv);
        return player == null ? null : player.picture();
    }

    private static void tick(Minecraft minecraft) {
        boolean ended = PLAYERS.values().removeIf(player -> {
            if (player.isCurrent(minecraft)) {
                player.tick(minecraft);
                return false;
            }
            player.close();
            return true;
        });
        if (ended) {
            PICTURES.keySet().removeIf(video -> PLAYERS.values().stream().noneMatch(player -> player.video() == video));
        }
    }

    private static CompletableFuture<MotionJpeg> load(TvVideo video) {
        var resources = Minecraft.getInstance().getResourceManager();
        CompletableFuture<MotionJpeg> pictures = CompletableFuture.supplyAsync(() -> {
            try (InputStream file = resources.open(video.pictures())) {
                return MotionJpeg.read(file.readAllBytes());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.nonCriticalIoPool());
        pictures.whenComplete((result, error) -> {
            if (error != null) {
                LOGGER.error("Cannot read the video {}", video.pictures(), error);
            }
        });
        return pictures;
    }
}
