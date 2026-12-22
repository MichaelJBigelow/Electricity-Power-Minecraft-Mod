package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.references.BlockItemIds;
import net.minecraft.references.ItemIds;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

/** Groups of items, for example "accepted as fuel". */
public class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        tag(ModItemTags.COAL_GENERATOR_FUELS).add(ItemIds.COAL, ItemIds.CHARCOAL, BlockItemIds.COAL_BLOCK.item());
        WiredBlocks.ITEMS.getEntries().forEach(item -> tag(ModItemTags.WIRED_BLOCKS).add(item.unwrapKey().orElseThrow()));
    }
}
