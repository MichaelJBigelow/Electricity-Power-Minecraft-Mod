package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.registry.ModDamageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

/** Hooks the mod's data providers into {@code ./gradlew runData}, which writes to {@code src/generated/resources}. */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class ModDataGenerators {
    private ModDataGenerators() {
    }

    /** Loot tables, recipes and kinds of damage are datapack registry entries, so they are gathered separately from the other files. */
    @SubscribeEvent
    static void gatherRegistries(GatherDataRegistryEntriesEvent event) {
        event.lootTable(new LootTableProvider.SubProviderEntry(ModBlockLoot::new, LootContextParamSets.BLOCK))
                .recipe(ModRecipeProvider::new)
                .add(Registries.DAMAGE_TYPE, ModDamageTypes::bootstrap);
    }

    @SubscribeEvent
    static void gatherData(GatherDataEvent.Client event) {
        event.addProvider(ModModelProvider::new);
        event.addProvider(ModEquipmentAssetProvider::new);
        event.addProvider(ModLanguageProvider::new);
        event.addProvider(ModSoundDefinitionsProvider::new);
        event.addProvider(ModBlockTagsProvider::new);
        event.addProvider(ModItemTagsProvider::new);
        event.addProvider(ModDamageTypeTagsProvider::new);
    }
}
