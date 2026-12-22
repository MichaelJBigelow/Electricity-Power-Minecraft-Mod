package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every item the mod adds, including the items that place its blocks. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ElectricityPower.MOD_ID);

    private ModItems() {
    }
}
