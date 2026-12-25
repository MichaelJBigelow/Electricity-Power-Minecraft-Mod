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

    /** All copies of vanilla blocks with a wire inside. */
    public static final TagKey<Item> WIRED_BLOCKS = TagKey.create(Registries.ITEM, ElectricityPower.id("wired_blocks"));

    /** What repairs the parts of a hazmat suit in an anvil. */
    public static final TagKey<Item> REPAIRS_HAZMAT_SUIT =
            TagKey.create(Registries.ITEM, ElectricityPower.id("repairs_hazmat_suit"));

    private ModItemTags() {
    }
}
