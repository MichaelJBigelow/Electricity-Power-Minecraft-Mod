package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlockEntity;
import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** All radios near the player that are on. */
public final class RadioPlayers {
    private static final Map<VintageRadioBlockEntity, Player> PLAYERS = new IdentityHashMap<>();

    /** One program on one radio. It ends when the radio goes to another channel or off. */
    private record Player(RadioProgram program, long startedAt, BlockSoundPlayer sound) {
        /** Whether this is still what the radio plays. */
        private boolean isCurrent(VintageRadioBlockEntity radio, Minecraft minecraft) {
            return !radio.isRemoved() && radio.getLevel() == minecraft.level
                    && VintageRadioBlock.playing(radio.getBlockState()) == program && radio.startedAt() == startedAt;
        }
    }

    private RadioPlayers() {
    }

    public static void register(IEventBus eventBus) {
        eventBus.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    /** Every radio that is on calls this in every tick. */
    public static void play(VintageRadioBlockEntity radio) {
        RadioProgram program = VintageRadioBlock.playing(radio.getBlockState());
        if (program != null && !PLAYERS.containsKey(radio)) {
            PlaybackClock clock = new PlaybackClock(program.seconds(), radio.secondsSinceStart(), System.nanoTime());
            PLAYERS.put(radio, new Player(program, radio.startedAt(),
                    new BlockSoundPlayer(program.sound(), radio.getBlockPos(), clock)));
        }
    }

    private static void tick(Minecraft minecraft) {
        PLAYERS.entrySet().removeIf(entry -> {
            BlockSoundPlayer sound = entry.getValue().sound();
            if (entry.getValue().isCurrent(entry.getKey(), minecraft)) {
                sound.tick(minecraft);
                return false;
            }
            sound.stop();
            return true;
        });
    }
}
