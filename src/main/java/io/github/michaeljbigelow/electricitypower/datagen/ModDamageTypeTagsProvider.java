package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModDamageTypes;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.DamageTypeTagsProvider;
import net.minecraft.tags.DamageTypeTags;

/** What does and does not protect from the mod's kinds of damage. */
public class ModDamageTypeTagsProvider extends DamageTypeTagsProvider {
    public ModDamageTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        tag(DamageTypeTags.BYPASSES_ARMOR).add(ModDamageTypes.RADIATION);
        tag(DamageTypeTags.BYPASSES_ENCHANTMENTS).add(ModDamageTypes.RADIATION);
        tag(DamageTypeTags.NO_KNOCKBACK).add(ModDamageTypes.RADIATION);
    }
}
