package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ChunkTicketLevelUpdatedEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Connects the power networks to the running game. */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
final class PowerNetworkEvents {
    private PowerNetworkEvents() {
    }

    @SubscribeEvent
    static void afterLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PowerNetwork.get(level).endTick();
        }
    }

    /**
     * Chunk tickets decide whether a chunk can be used. The load and unload events are not enough here: a chunk that is
     * needed again shortly after it was given up becomes usable again without a load event.
     */
    @SubscribeEvent
    static void chunkTicketChanged(ChunkTicketLevelUpdatedEvent event) {
        boolean wasLoaded = isLoaded(event.getOldTicketLevel());
        boolean loading = isLoaded(event.getNewTicketLevel());
        if (wasLoaded != loading) {
            PowerNetwork.chunkChanges(event.getLevel(), event.getChunkPos(), loading);
        }
    }

    private static boolean isLoaded(int ticketLevel) {
        return ChunkLevel.fullStatus(ticketLevel).isOrAfter(FullChunkStatus.FULL);
    }

    @SubscribeEvent
    static void levelUnloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PowerNetwork.remove(level);
        } else if (event.getLevel().isClientSide()) {
            FaceWirings.forgetClientChunks();
        }
    }

    @SubscribeEvent
    static void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            FaceWirings.forgetClientChunk(event.getChunk().getPos().pack());
        }
    }

    @SubscribeEvent
    static void registerCommands(RegisterCommandsEvent event) {
        PowerCommand.register(event.getDispatcher());
    }
}
