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
                ModBlocks.PORTABLE_REACTOR.unwrapKey().orElseThrow(),
                ModBlocks.SWITCH.unwrapKey().orElseThrow(),
                ModBlocks.DIMMER_SWITCH.unwrapKey().orElseThrow(),
                ModBlocks.AUTOMATIC_TIMER.unwrapKey().orElseThrow(),
                ModBlocks.DAYLIGHT_SENSOR.unwrapKey().orElseThrow(),
                ModBlocks.MOTION_SENSOR.unwrapKey().orElseThrow(),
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
                ModBlocks.RECESSED_LIGHT.unwrapKey().orElseThrow(),
                ModBlocks.UV_LIGHT.unwrapKey().orElseThrow(),
                ModBlocks.SMALL_WIND_TURBINE.unwrapKey().orElseThrow(),
                ModBlocks.LARGE_WIND_TURBINE.unwrapKey().orElseThrow(),
                ModBlocks.SOLAR_PANEL.unwrapKey().orElseThrow(),
                ModBlocks.POWER_BANK.unwrapKey().orElseThrow(),
                ModBlocks.ENERGY_CONVERTER.unwrapKey().orElseThrow(),
                ModBlocks.WASHING_MACHINE.unwrapKey().orElseThrow(),
                ModBlocks.MICROWAVE.unwrapKey().orElseThrow(),
                ModBlocks.CHARGING_STATION.unwrapKey().orElseThrow(),
                ModBlocks.VCR.unwrapKey().orElseThrow(),
                ModBlocks.COMPUTER.unwrapKey().orElseThrow(),
                ModBlocks.PRINTER.unwrapKey().orElseThrow(),
                ModBlocks.TELEPORTER.unwrapKey().orElseThrow(),
                ModBlocks.VARIABLE_PISTON.unwrapKey().orElseThrow(),
                ModBlocks.VARIABLE_PISTON_ARM.unwrapKey().orElseThrow(),
                ModBlocks.CREATIVE_POWER_SOURCE.unwrapKey().orElseThrow());

        tag(BlockTags.MINEABLE_WITH_AXE).add(
                ModBlocks.VINTAGE_TV.unwrapKey().orElseThrow(),
                ModBlocks.VINTAGE_RADIO.unwrapKey().orElseThrow(),
                ModBlocks.ELECTRIC_FIREPLACE.unwrapKey().orElseThrow());

        // The game finds out from this tag whether a block is solid. Without it, rain falls through a roof, for example.
        ModBlocks.BLOCKS.getEntries().forEach(block -> tag(BlockTags.BLOCKS_MOTION_NO_LEAVES).add(block.unwrapKey().orElseThrow()));
        tag(BlockTags.BLOCKS_MOTION_NO_LEAVES).addTag(ModBlockTags.WIRED_BLOCKS);
        tag(BlockTags.BLOCKS_MOTION_NO_LEAVES).add(ModBlocks.VARIABLE_PISTON_ARM.unwrapKey().orElseThrow(),
                ModBlocks.VARIABLE_PISTON_MOVING.unwrapKey().orElseThrow());

        // Like the moving blocks of a normal piston
        tag(BlockTags.DRAGON_IMMUNE).add(ModBlocks.VARIABLE_PISTON_MOVING.unwrapKey().orElseThrow());
        tag(BlockTags.WITHER_IMMUNE).add(ModBlocks.VARIABLE_PISTON_MOVING.unwrapKey().orElseThrow());
        tag(BlockTags.MAINTAINS_FARMLAND).add(ModBlocks.VARIABLE_PISTON_MOVING.unwrapKey().orElseThrow());

        // The light of a flashlight behaves like air: blocks can be placed there, and water flows through it.
        tag(BlockTags.REPLACEABLE).add(ModBlocks.BEAM_LIGHT.unwrapKey().orElseThrow());
        tag(BlockTags.WASHED_AWAY_BY_FLUIDS).add(ModBlocks.BEAM_LIGHT.unwrapKey().orElseThrow());

        // Flowers, saplings and crops are only cut on request, so a garden next to the lawn is safe.
        tag(ModBlockTags.MOWABLE).add(
                BlockItemIds.SHORT_GRASS.block(),
                BlockItemIds.TALL_GRASS.block(),
                BlockItemIds.FERN.block(),
                BlockItemIds.LARGE_FERN.block(),
                BlockItemIds.SHORT_DRY_GRASS.block(),
                BlockItemIds.TALL_DRY_GRASS.block());
        // In the order of the dialog
        tag(ModBlockTags.MOWABLE_ON_REQUEST).add(
                BlockItemIds.BUSH.block(),
                BlockItemIds.FIREFLY_BUSH.block(),
                BlockItemIds.DEAD_BUSH.block(),
                BlockItemIds.LEAF_LITTER.block(),
                BlockItemIds.DANDELION.block(),
                BlockItemIds.GOLDEN_DANDELION.block(),
                BlockItemIds.POPPY.block(),
                BlockItemIds.BLUE_ORCHID.block(),
                BlockItemIds.ALLIUM.block(),
                BlockItemIds.AZURE_BLUET.block(),
                BlockItemIds.RED_TULIP.block(),
                BlockItemIds.ORANGE_TULIP.block(),
                BlockItemIds.WHITE_TULIP.block(),
                BlockItemIds.PINK_TULIP.block(),
                BlockItemIds.OXEYE_DAISY.block(),
                BlockItemIds.CORNFLOWER.block(),
                BlockItemIds.LILY_OF_THE_VALLEY.block(),
                BlockItemIds.TORCHFLOWER.block(),
                BlockItemIds.WITHER_ROSE.block(),
                BlockItemIds.OPEN_EYEBLOSSOM.block(),
                BlockItemIds.CLOSED_EYEBLOSSOM.block(),
                BlockItemIds.PINK_PETALS.block(),
                BlockItemIds.WILDFLOWERS.block(),
                BlockItemIds.SUNFLOWER.block(),
                BlockItemIds.LILAC.block(),
                BlockItemIds.ROSE_BUSH.block(),
                BlockItemIds.PEONY.block(),
                BlockItemIds.PITCHER_PLANT.block(),
                BlockItemIds.BROWN_MUSHROOM.block(),
                BlockItemIds.RED_MUSHROOM.block(),
                BlockItemIds.CRIMSON_FUNGUS.block(),
                BlockItemIds.WARPED_FUNGUS.block(),
                BlockItemIds.CRIMSON_ROOTS.block(),
                BlockItemIds.WARPED_ROOTS.block(),
                BlockItemIds.NETHER_SPROUTS.block(),
                BlockItemIds.OAK_SAPLING.block(),
                BlockItemIds.SPRUCE_SAPLING.block(),
                BlockItemIds.BIRCH_SAPLING.block(),
                BlockItemIds.JUNGLE_SAPLING.block(),
                BlockItemIds.ACACIA_SAPLING.block(),
                BlockItemIds.DARK_OAK_SAPLING.block(),
                BlockItemIds.MANGROVE_PROPAGULE.block(),
                BlockItemIds.CHERRY_SAPLING.block(),
                BlockItemIds.PALE_OAK_SAPLING.block(),
                BlockItemIds.POPLAR_SAPLING.block(),
                BlockItemIds.WHEAT_CROP.block(),
                BlockItemIds.CARROT_CROP.block(),
                BlockItemIds.POTATO_CROP.block(),
                BlockItemIds.BEETROOT_CROP.block());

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
