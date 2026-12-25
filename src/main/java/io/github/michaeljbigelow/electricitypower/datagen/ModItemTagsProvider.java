package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.references.BlockItemIds;
import net.minecraft.references.ItemIds;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

/** Groups of items, for example "accepted as fuel". */
public class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        tag(ModItemTags.COAL_GENERATOR_FUELS).add(ItemIds.COAL, ItemIds.CHARCOAL, BlockItemIds.COAL_BLOCK.item());
        tag(ModItemTags.REPAIRS_HAZMAT_SUIT).add(ItemIds.SLIME_BALL);
        // With these, the parts of the suit can be enchanted and trimmed like any other armor.
        tag(ItemTags.HEAD_ARMOR).add(ModItems.HAZMAT_HOOD.unwrapKey().orElseThrow());
        tag(ItemTags.CHEST_ARMOR).add(ModItems.HAZMAT_JACKET.unwrapKey().orElseThrow());
        tag(ItemTags.LEG_ARMOR).add(ModItems.HAZMAT_PANTS.unwrapKey().orElseThrow());
        tag(ItemTags.FOOT_ARMOR).add(ModItems.HAZMAT_BOOTS.unwrapKey().orElseThrow());
        tag(Tags.Items.TOOLS_WRENCH).add(ModItems.WRENCH.unwrapKey().orElseThrow());
        WiredBlocks.ITEMS.getEntries().forEach(item -> tag(ModItemTags.WIRED_BLOCKS).add(item.unwrapKey().orElseThrow()));
    }
}
