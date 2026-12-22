package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

/** Groups of blocks, for example "mineable with a pickaxe". */
public class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(
                ModBlocks.COAL_GENERATOR.unwrapKey().orElseThrow(),
                ModBlocks.SWITCH.unwrapKey().orElseThrow(),
                ModBlocks.BOOSTER.unwrapKey().orElseThrow(),
                ModBlocks.NOT_GATE.unwrapKey().orElseThrow(),
                ModBlocks.AND_GATE.unwrapKey().orElseThrow(),
                ModBlocks.OR_GATE.unwrapKey().orElseThrow(),
                ModBlocks.OUTLET.unwrapKey().orElseThrow(),
                ModBlocks.LAMP.unwrapKey().orElseThrow(),
                ModBlocks.CREATIVE_POWER_SOURCE.unwrapKey().orElseThrow());
    }
}
