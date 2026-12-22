package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every block the mod adds. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);

    private ModBlocks() {
    }
}
