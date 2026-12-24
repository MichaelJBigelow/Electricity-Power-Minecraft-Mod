package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.references.BlockItemIds;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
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
                ModBlocks.DIMMER_SWITCH.unwrapKey().orElseThrow(),
                ModBlocks.AUTOMATIC_TIMER.unwrapKey().orElseThrow(),
                ModBlocks.DAYLIGHT_SENSOR.unwrapKey().orElseThrow(),
                ModBlocks.BOOSTER.unwrapKey().orElseThrow(),
                ModBlocks.POWER_METER.unwrapKey().orElseThrow(),
                ModBlocks.NOT_GATE.unwrapKey().orElseThrow(),
                ModBlocks.AND_GATE.unwrapKey().orElseThrow(),
                ModBlocks.OR_GATE.unwrapKey().orElseThrow(),
                ModBlocks.REDSTONE_CONVERTER.unwrapKey().orElseThrow(),
                ModBlocks.REDSTONE_RELAY.unwrapKey().orElseThrow(),
                ModBlocks.OUTLET.unwrapKey().orElseThrow(),
                ModBlocks.DOORBELL.unwrapKey().orElseThrow(),
                ModBlocks.LAMP.unwrapKey().orElseThrow(),
                ModBlocks.FLOOR_LAMP.unwrapKey().orElseThrow(),
                ModBlocks.CHANDELIER.unwrapKey().orElseThrow(),
                ModBlocks.CEILING_FAN.unwrapKey().orElseThrow(),
                ModBlocks.EXTERIOR_WALL_LAMP.unwrapKey().orElseThrow(),
                ModBlocks.UV_LIGHT.unwrapKey().orElseThrow(),
                ModBlocks.SMALL_WIND_TURBINE.unwrapKey().orElseThrow(),
                ModBlocks.SOLAR_PANEL.unwrapKey().orElseThrow(),
                ModBlocks.POWER_BANK.unwrapKey().orElseThrow(),
                ModBlocks.WASHING_MACHINE.unwrapKey().orElseThrow(),
                ModBlocks.MICROWAVE.unwrapKey().orElseThrow(),
                ModBlocks.CHARGING_STATION.unwrapKey().orElseThrow(),
                ModBlocks.CREATIVE_POWER_SOURCE.unwrapKey().orElseThrow());

        tag(BlockTags.MINEABLE_WITH_AXE).add(
                ModBlocks.VINTAGE_TV.unwrapKey().orElseThrow(),
                ModBlocks.VINTAGE_RADIO.unwrapKey().orElseThrow(),
                ModBlocks.ELECTRIC_FIREPLACE.unwrapKey().orElseThrow());

        // The game finds out from this tag whether a block is solid. Without it, rain falls through a roof, for example.
        ModBlocks.BLOCKS.getEntries().forEach(block -> tag(BlockTags.BLOCKS_MOTION_NO_LEAVES).add(block.unwrapKey().orElseThrow()));
        tag(BlockTags.BLOCKS_MOTION_NO_LEAVES).addTag(ModBlockTags.WIRED_BLOCKS);

        // The light of a flashlight behaves like air: blocks can be placed there, and water flows through it.
        tag(BlockTags.REPLACEABLE).add(ModBlocks.BEAM_LIGHT.unwrapKey().orElseThrow());
        tag(BlockTags.WASHED_AWAY_BY_FLUIDS).add(ModBlocks.BEAM_LIGHT.unwrapKey().orElseThrow());

        // Flowers, saplings and crops are not in it, so a garden next to the lawn is safe.
        tag(ModBlockTags.MOWABLE).add(
                BlockItemIds.SHORT_GRASS.block(),
                BlockItemIds.TALL_GRASS.block(),
                BlockItemIds.FERN.block(),
                BlockItemIds.LARGE_FERN.block(),
                BlockItemIds.SHORT_DRY_GRASS.block(),
                BlockItemIds.TALL_DRY_GRASS.block());

        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            for (WiredBlocks.Copy<?> copy : copies.all()) {
                tag(ModBlockTags.WIRED_BLOCKS).add(copy.block().unwrapKey().orElseThrow());
                for (Identifier miningTag : copies.entry().miningTags()) {
                    tag(TagKey.create(Registries.BLOCK, miningTag)).add(copy.block().unwrapKey().orElseThrow());
                }
            }
        }
    }
}
