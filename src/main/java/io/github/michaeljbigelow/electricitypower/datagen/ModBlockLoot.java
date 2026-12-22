package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

/** What each block drops when it is broken. */
public class ModBlockLoot extends BlockLootSubProvider {
    public ModBlockLoot(LootTableSubProvider.Context output) {
        super(Set.of(), FeatureFlags.DEFAULT_FLAGS, output);
    }

    @Override
    protected void generate() {
        getKnownBlocks().forEach(this::dropSelf);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().<Block>map(holder -> holder.get()).toList();
    }
}
