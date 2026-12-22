package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Groups of items that data packs can change. */
public final class ModItemTags {
    /** What the coal generator accepts. How long an item burns is up to the game. */
    public static final TagKey<Item> COAL_GENERATOR_FUELS =
            TagKey.create(Registries.ITEM, ElectricityPower.id("coal_generator_fuels"));

    private ModItemTags() {
    }
}
