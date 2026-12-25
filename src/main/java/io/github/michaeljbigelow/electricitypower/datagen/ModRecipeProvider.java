package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.registries.DeferredItem;

/** Crafting recipes. */
public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        super(recipes, advancements, ElectricityPower.MOD_ID);
    }

    @Override
    protected void buildRecipes() {
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            Item source = BuiltInRegistries.ITEM.getValue(copies.entry().source());
            putWireInside(source, ModItems.WIRE, copies.straight());
            putWireInside(source, ModItems.WIRE_CORNER, copies.corner());
            putWireInside(source, ModItems.WIRE_JUNCTION, copies.junction());
            putWireInside(source, ModItems.OUTLET, copies.outlet());
            putWireInside(source, ModItems.SWITCH, copies.toggle());
            putWireInside(source, ModItems.DOORBELL, copies.doorbell());
        }

        shaped(RecipeCategory.REDSTONE, ModItems.WIRE, 6)
                .define('C', Items.COPPER_INGOT)
                .pattern("CCC")
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .save(output);
        shapeless(RecipeCategory.REDSTONE, ModItems.WIRE_CORNER.get())
                .requires(ModItems.WIRE)
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shapeless(RecipeCategory.REDSTONE, ModItems.WIRE.get())
                .requires(ModItems.WIRE_CORNER)
                .unlockedBy(getHasName(ModItems.WIRE_CORNER), has(ModItems.WIRE_CORNER.get()))
                .save(output, ElectricityPower.id("wire_from_wire_corner").toString());
        shapeless(RecipeCategory.REDSTONE, ModItems.WIRE_JUNCTION.get())
                .requires(ModItems.WIRE, 3)
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.SWITCH)
                .define('L', Items.LEVER)
                .define('J', ModItems.WIRE_JUNCTION)
                .pattern("L")
                .pattern("J")
                .unlockedBy(getHasName(ModItems.WIRE_JUNCTION), has(ModItems.WIRE_JUNCTION.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.DOORBELL)
                .define('B', Items.STONE_BUTTON)
                .define('N', Items.NOTE_BLOCK)
                .define('W', ModItems.WIRE)
                .pattern("B")
                .pattern("N")
                .pattern("W")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.DIMMER_SWITCH)
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .define('J', ModItems.WIRE_JUNCTION)
                .pattern("C")
                .pattern("R")
                .pattern("J")
                .unlockedBy(getHasName(ModItems.WIRE_JUNCTION), has(ModItems.WIRE_JUNCTION.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.AUTOMATIC_TIMER)
                .define('C', Items.CLOCK)
                .define('R', Items.REDSTONE)
                .define('J', ModItems.WIRE_JUNCTION)
                .pattern("C")
                .pattern("R")
                .pattern("J")
                .unlockedBy(getHasName(ModItems.WIRE_JUNCTION), has(ModItems.WIRE_JUNCTION.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.DAYLIGHT_SENSOR)
                .define('G', Items.GLASS)
                .define('W', ModItems.WIRE)
                .define('L', Items.LAPIS_LAZULI)
                .define('#', Items.IRON_INGOT)
                .pattern(" G ")
                .pattern("WLW")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.BOOSTER)
                .define('R', Items.REDSTONE)
                .define('W', ModItems.WIRE)
                .define('C', Items.COPPER_INGOT)
                .pattern("R")
                .pattern("W")
                .pattern("C")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.POWER_METER)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('W', ModItems.WIRE)
                .define('R', Items.REDSTONE)
                .pattern("#G#")
                .pattern("WRW")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        logicGate(ModItems.NOT_GATE, Items.IRON_INGOT);
        logicGate(ModItems.AND_GATE, Items.GOLD_INGOT);
        logicGate(ModItems.OR_GATE, Items.COPPER_INGOT);
        shaped(RecipeCategory.REDSTONE, ModItems.REDSTONE_CONVERTER)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .pattern("###")
                .pattern("WCR")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.REDSTONE_RELAY)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .define('R', Items.REDSTONE)
                .pattern("###")
                .pattern("WRW")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.COAL_GENERATOR)
                .define('#', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .define('F', Items.FURNACE)
                .pattern("#C#")
                .pattern("CFC")
                .pattern("#C#")
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.PORTABLE_REACTOR)
                .define('B', Items.IRON_BLOCK)
                .define('G', Items.GLOWSTONE)
                .define('R', Items.REDSTONE_BLOCK)
                .define('D', Items.DIAMOND)
                .define('W', ModItems.WIRE)
                .pattern("BGB")
                .pattern("RDR")
                .pattern("BWB")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.OUTLET)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .pattern(" # ")
                .pattern("#W#")
                .pattern(" # ")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.LAMP)
                .define('G', Items.GLASS)
                .define('D', Items.GLOWSTONE_DUST)
                .define('C', Items.COPPER_INGOT)
                .pattern("G")
                .pattern("D")
                .pattern("C")
                .unlockedBy(getHasName(Items.GLOWSTONE_DUST), has(Items.GLOWSTONE_DUST))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.FLOOR_LAMP)
                .define('L', ModItems.LAMP)
                .define('C', Items.COPPER_INGOT)
                .define('P', ItemTags.PLANKS)
                .pattern("L")
                .pattern("C")
                .pattern("P")
                .unlockedBy(getHasName(ModItems.LAMP), has(ModItems.LAMP.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.CHANDELIER)
                .define('W', ModItems.WIRE)
                .define('C', Items.COPPER_INGOT)
                .define('G', Items.GLASS)
                .define('D', Items.GLOWSTONE_DUST)
                .pattern(" W ")
                .pattern("CCC")
                .pattern("GDG")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.CEILING_FAN)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .define('C', Items.COPPER_INGOT)
                .define('P', ItemTags.PLANKS)
                .pattern("#W#")
                .pattern(" C ")
                .pattern("PPP")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.EXTERIOR_WALL_LAMP)
                .define('C', Items.COPPER_INGOT)
                .define('G', Items.GLASS)
                .define('D', Items.GLOWSTONE_DUST)
                .define('W', ModItems.WIRE)
                .pattern("CCC")
                .pattern("GDG")
                .pattern(" W ")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.RECESSED_LIGHT)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .define('D', Items.GLOWSTONE_DUST)
                .define('G', Items.GLASS)
                .pattern("#W#")
                .pattern("WDW")
                .pattern("#G#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.UV_LIGHT)
                .define('#', Items.IRON_INGOT)
                .define('L', Items.LAPIS_LAZULI)
                .define('D', Items.GLOWSTONE_DUST)
                .define('G', Items.GLASS)
                .pattern("###")
                .pattern("LDL")
                .pattern("GGG")
                .unlockedBy(getHasName(Items.GLOWSTONE_DUST), has(Items.GLOWSTONE_DUST))
                .save(output);
        shaped(RecipeCategory.COMBAT, ModItems.HAZMAT_HOOD)
                .define('#', Items.IRON_INGOT)
                .define('Y', Items.DYE.pick(DyeColor.YELLOW))
                .define('S', Items.SLIME_BALL)
                .define('L', Items.LEATHER_HELMET)
                .define('G', Items.GLASS)
                .pattern("#Y#")
                .pattern("SLS")
                .pattern(" G ")
                .unlockedBy(getHasName(ModItems.PORTABLE_REACTOR), has(ModItems.PORTABLE_REACTOR.get()))
                .save(output);
        shaped(RecipeCategory.COMBAT, ModItems.HAZMAT_JACKET)
                .define('#', Items.IRON_INGOT)
                .define('Y', Items.DYE.pick(DyeColor.YELLOW))
                .define('S', Items.SLIME_BALL)
                .define('L', Items.LEATHER_CHESTPLATE)
                .pattern("#Y#")
                .pattern("SLS")
                .unlockedBy(getHasName(ModItems.PORTABLE_REACTOR), has(ModItems.PORTABLE_REACTOR.get()))
                .save(output);
        shaped(RecipeCategory.COMBAT, ModItems.HAZMAT_PANTS)
                .define('#', Items.IRON_INGOT)
                .define('Y', Items.DYE.pick(DyeColor.YELLOW))
                .define('S', Items.SLIME_BALL)
                .define('L', Items.LEATHER_LEGGINGS)
                .pattern("#Y#")
                .pattern("SLS")
                .unlockedBy(getHasName(ModItems.PORTABLE_REACTOR), has(ModItems.PORTABLE_REACTOR.get()))
                .save(output);
        shaped(RecipeCategory.COMBAT, ModItems.HAZMAT_BOOTS)
                .define('#', Items.IRON_INGOT)
                .define('Y', Items.DYE.pick(DyeColor.YELLOW))
                .define('S', Items.SLIME_BALL)
                .define('L', Items.LEATHER_BOOTS)
                .pattern("#Y#")
                .pattern("SLS")
                .unlockedBy(getHasName(ModItems.PORTABLE_REACTOR), has(ModItems.PORTABLE_REACTOR.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.SMALL_WIND_TURBINE)
                .define('#', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("# #")
                .pattern(" C ")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.LARGE_WIND_TURBINE)
                .define('#', Items.IRON_INGOT)
                .define('B', Items.COPPER_BLOCK.weathering().unaffected())
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern(" B ")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.SOLAR_PANEL)
                .define('G', Items.GLASS)
                .define('L', Items.LAPIS_LAZULI)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("GGG")
                .pattern("LLL")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.POWER_BANK)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE_BLOCK)
                .pattern("#W#")
                .pattern("CRC")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        // Only needs copper, so a player can read about the mod before making anything else.
        shapeless(RecipeCategory.MISC, ModItems.HANDBOOK.get())
                .requires(Items.BOOK)
                .requires(Items.COPPER_INGOT)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.WRENCH)
                .define('#', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .pattern("# #")
                .pattern(" # ")
                .pattern(" C ")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.CONFIG_TOOL)
                .define('C', Items.COPPER_INGOT)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('R', Items.REDSTONE)
                .pattern("C C")
                .pattern("#G#")
                .pattern("#R#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.NAVIGATION_TABLET)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('R', Items.REDSTONE)
                .define('C', Items.COMPASS)
                .define('W', ModItems.WIRE)
                .pattern("#G#")
                .pattern("RCR")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.WIRE_TOOL)
                .define('W', ModItems.WIRE)
                .define('#', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .pattern("W W")
                .pattern(" # ")
                .pattern(" C ")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.WASHING_MACHINE)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('B', Items.BUCKET)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern("GBC")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shapeless(RecipeCategory.MISC, ModItems.WASHING_DETERGENT.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(Items.SLIME_BALL)
                .requires(Items.BONE_MEAL)
                .requires(Items.DYE.pick(DyeColor.BLUE))
                .unlockedBy(getHasName(ModItems.WASHING_MACHINE), has(ModItems.WASHING_MACHINE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.MICROWAVE)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('D', Items.GLOWSTONE_DUST)
                .define('R', Items.REDSTONE)
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern("GDR")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.CHARGING_STATION)
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("CRC")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.FLASHLIGHT)
                .define('G', Items.GLASS)
                .define('#', Items.IRON_INGOT)
                .define('D', Items.GLOWSTONE_DUST)
                .define('R', Items.REDSTONE)
                .pattern(" G ")
                .pattern("#D#")
                .pattern(" R ")
                .unlockedBy(getHasName(Items.GLOWSTONE_DUST), has(Items.GLOWSTONE_DUST))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.VINTAGE_TV)
                .define('P', ItemTags.PLANKS)
                .define('G', Items.GLASS)
                .define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("PPP")
                .pattern("GRC")
                .pattern("PWP")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.VCR)
                .define('#', Items.IRON_INGOT)
                .define('G', Items.GLASS)
                .define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern("GRC")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        // The dye is the label. The dried kelp is the tape on its two reels.
        for (TvVideo video : TvVideo.TAPES) {
            shaped(RecipeCategory.MISC, ModItems.VHS_TAPES.get(video))
                    .define('N', Items.IRON_NUGGET)
                    .define('D', Items.DYE.pick(video.label()))
                    .define('K', Items.DRIED_KELP)
                    .define('P', Items.PAPER)
                    .pattern("NDN")
                    .pattern("KPK")
                    .group("vhs_tape")
                    .unlockedBy(getHasName(ModItems.VCR), has(ModItems.VCR.get()))
                    .save(output);
        }
        shaped(RecipeCategory.REDSTONE, ModItems.VINTAGE_RADIO)
                .define('P', ItemTags.PLANKS)
                .define('F', ItemTags.WOOL)
                .define('R', Items.REDSTONE)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("PPP")
                .pattern("FRC")
                .pattern("PWP")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.ELECTRIC_FIREPLACE)
                .define('P', ItemTags.PLANKS)
                .define('C', Items.COPPER_INGOT)
                .define('D', Items.GLOWSTONE_DUST)
                .define('#', Items.IRON_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("PPP")
                .pattern("CDC")
                .pattern("#W#")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.REDSTONE, ModItems.TELEPORTER)
                .define('C', Items.COPPER_INGOT)
                .define('E', Items.ENDER_PEARL)
                .define('R', Items.REDSTONE)
                .define('W', ModItems.WIRE)
                .define('#', Items.IRON_INGOT)
                .pattern("CEC")
                .pattern("RWR")
                .pattern("###")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.ROBOT_LAWNMOWER)
                .define('#', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('S', Items.SHEARS)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern("RSR")
                .pattern("CWC")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.ROBOTIC_VACUUM)
                .define('#', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('H', Items.HOPPER)
                .define('C', Items.COPPER_INGOT)
                .define('W', ModItems.WIRE)
                .pattern("###")
                .pattern("RHR")
                .pattern("CWC")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
        shaped(RecipeCategory.TOOLS, ModItems.PAINTBRUSH)
                .define('W', ItemTags.WOOL)
                .define('C', Items.COPPER_INGOT)
                .define('S', Items.STICK)
                .pattern("W")
                .pattern("C")
                .pattern("S")
                .unlockedBy(getHasName(ModItems.WIRE), has(ModItems.WIRE.get()))
                .save(output);
    }

    private void logicGate(DeferredItem<BlockItem> gate, Item special) {
        shaped(RecipeCategory.REDSTONE, gate)
                .define('T', Items.REDSTONE_TORCH)
                .define('J', ModItems.WIRE_JUNCTION)
                .define('#', special)
                .pattern("T")
                .pattern("J")
                .pattern("#")
                .unlockedBy(getHasName(ModItems.WIRE_JUNCTION), has(ModItems.WIRE_JUNCTION.get()))
                .save(output);
    }

    private void putWireInside(Item source, DeferredItem<?> wire, WiredBlocks.Copy<?> copy) {
        shapeless(RecipeCategory.REDSTONE, copy.item().get())
                .requires(source)
                .requires(wire)
                // The recipe book shows one entry for all copies of a block.
                .group("wired_" + BuiltInRegistries.ITEM.getKey(source).getPath())
                .unlockedBy(getHasName(wire), has(wire.get()))
                .save(output);
    }
}
