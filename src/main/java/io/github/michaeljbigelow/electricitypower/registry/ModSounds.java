package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The sounds that the server plays. Those that only a client knows about, such as the ones of the TV, are not here. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, ElectricityPower.MOD_ID);

    /** One note of the doorbell. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DOORBELL =
            SOUND_EVENTS.register("block.doorbell", SoundEvent::createVariableRangeEvent);

    private ModSounds() {
    }
}
