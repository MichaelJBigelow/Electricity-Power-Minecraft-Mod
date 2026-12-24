package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Groups of blocks that data packs can change. */
public final class ModBlockTags {
    /** All copies of vanilla blocks with a wire inside. */
    public static final TagKey<Block> WIRED_BLOCKS = TagKey.create(Registries.BLOCK, ElectricityPower.id("wired_blocks"));

    /** What a Robot Lawnmower cuts, unless a player chooses something else. */
    public static final TagKey<Block> MOWABLE = TagKey.create(Registries.BLOCK, ElectricityPower.id("mowable"));

    /** What a Robot Lawnmower only cuts if a player chooses it. */
    public static final TagKey<Block> MOWABLE_ON_REQUEST =
            TagKey.create(Registries.BLOCK, ElectricityPower.id("mowable_on_request"));

    private ModBlockTags() {
    }
}
