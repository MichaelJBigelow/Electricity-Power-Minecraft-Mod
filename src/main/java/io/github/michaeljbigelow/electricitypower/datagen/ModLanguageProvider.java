package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModCreativeTabs;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** The English names and messages shown to players. */
public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModCreativeTabs.MAIN_TITLE_KEY, "Electricity Power");

        add("electricitypower.configuration.title", "Electricity Power Settings");
        add("electricitypower.configuration.section.electricitypower.synced.toml", "World Settings");
        add("electricitypower.configuration.section.electricitypower.synced.toml.title", "World Settings");
        addSetting("maxWireRange", "Maximum wire range",
                "How many wires power can cross before it needs a booster. 0 means any number.");

        addBlock(ModBlocks.WIRE, "Wire");
        addBlock(ModBlocks.WIRE_CORNER, "Corner Wire");
        addBlock(ModBlocks.WIRE_JUNCTION, "Wire Junction");
        addBlock(ModBlocks.SWITCH, "Switch");
        addBlock(ModBlocks.BOOSTER, "Booster");
        addBlock(ModBlocks.NOT_GATE, "NOT Gate");
        addBlock(ModBlocks.AND_GATE, "AND Gate");
        addBlock(ModBlocks.OR_GATE, "OR Gate");
        addBlock(ModBlocks.COAL_GENERATOR, "Coal Generator");
        add(CoalGeneratorBlockEntity.STATUS_KEY, "Stored fuel: %s. The current piece burns for %s seconds");
        addBlock(ModBlocks.OUTLET, "Outlet");
        addBlock(ModBlocks.LAMP, "Lamp");
        addBlock(ModBlocks.CREATIVE_POWER_SOURCE, "Creative Power Source");
    }

    /** The name of a setting from {@code ServerConfig} and the text that explains it on the settings screen. */
    private void addSetting(String key, String name, String explanation) {
        add("electricitypower.configuration." + key, name);
        add("electricitypower.configuration." + key + ".tooltip", explanation);
    }
}
