package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/** Ways to get hurt. The game reads them from files, which {@code ./gradlew runData} makes from {@link #bootstrap}. */
public final class ModDamageTypes {
    /** From a running Portable Reactor. Only a hazmat suit helps. */
    public static final ResourceKey<DamageType> RADIATION =
            ResourceKey.create(Registries.DAMAGE_TYPE, ElectricityPower.id("radiation"));

    private ModDamageTypes() {
    }

    public static void bootstrap(BootstrapContext<DamageType> context) {
        context.register(RADIATION, new DamageType(messageId(), 0.0F));
    }

    /** The part of the keys in the language file that says how somebody died. */
    public static String messageId() {
        return RADIATION.identifier().toLanguageKey();
    }
}
