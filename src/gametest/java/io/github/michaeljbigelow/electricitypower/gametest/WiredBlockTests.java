package io.github.michaeljbigelow.electricitypower.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.catalog.CatalogRules;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/** Tests of the copies of vanilla blocks with a wire inside. Most of them check every block of the catalog. */
final class WiredBlockTests {
    private static final BlockPos POS = new BlockPos(7, 2, 7);

    private WiredBlockTests() {
    }

    private static Block original(WiredBlocks.Copies copies) {
        return BuiltInRegistries.BLOCK.getValue(copies.entry().source());
    }

    private static WiredBlocks.Copies copiesOf(String vanillaBlock) {
        return WiredBlocks.ALL.stream().filter(copies -> copies.entry().source().equals(Identifier.withDefaultNamespace(vanillaBlock)))
                .findFirst().orElseThrow();
    }

    static void catalogIsRegistered(GameTestHelper helper) {
        Set<Identifier> sources = new HashSet<>();
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            Identifier source = copies.entry().source();
            helper.assertValueEqual(source.getNamespace(), "minecraft", "namespace of " + source);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(source), "unknown block " + source);
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(source), "no item for " + source);
            helper.assertTrue(sources.add(source), source + " is in the catalog twice");
            CatalogRules.Decision decision = CatalogRules.decide(original(copies));
            helper.assertTrue(decision.included(), source + " should not be in the catalog: " + decision.reason());
            Map<String, WiredBlocks.Copy<?>> expected = Map.of(
                    "", copies.straight(), "_corner", copies.corner(), "_junction", copies.junction(),
                    "_outlet", copies.outlet(), "_switch", copies.toggle(), "_doorbell", copies.doorbell());
            expected.forEach((suffix, copy) -> {
                Identifier id = ElectricityPower.id("wired_" + source.getPath() + suffix);
                helper.assertValueEqual(BuiltInRegistries.BLOCK.getValue(id), copy.block().get(), "block " + id);
                helper.assertValueEqual(BuiltInRegistries.ITEM.getValue(id), copy.item().get(), "item " + id);
                // Only an outlet and a doorbell react to power, so the network has to know where they are.
                helper.assertValueEqual(copy.block().get().defaultBlockState().hasBlockEntity(),
                        copy == copies.outlet() || copy == copies.doorbell(),
                        "block entity of " + id);
                if (copy.block().get() instanceof WiringBlock) {
                    helper.assertValueEqual(copy.block().get().getStateDefinition().getProperties().size(), 1, "properties of " + id);
                }
            });
        }
        List<Identifier> inOrder = WiredBlocks.ALL.stream().map(copies -> copies.entry().source()).toList();
        helper.assertValueEqual(inOrder, inOrder.stream().sorted().toList(), "order of the catalog");
        for (Identifier excluded : CatalogRules.OVERRIDES.forceExclude().keySet()) {
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(excluded), "unknown block " + excluded + " in the overrides");
            helper.assertFalse(sources.contains(excluded), excluded + " is in the catalog");
        }
        helper.succeed();
    }

    static void namesContainTheOriginal(GameTestHelper helper) {
        WiredBlocks.Copies stone = copiesOf("stone");
        helper.assertValueEqual(stone.straight().item().toStack().getHoverName().getString(), "Wired Stone", "name");
        helper.assertValueEqual(stone.corner().item().toStack().getHoverName().getString(), "Wired Stone (Corner)", "name");
        helper.assertValueEqual(stone.junction().item().toStack().getHoverName().getString(), "Wired Stone (Junction)", "name");
        helper.assertValueEqual(stone.junction().block().get().getName().getString(), "Wired Stone (Junction)", "name");
        helper.assertValueEqual(stone.outlet().item().toStack().getHoverName().getString(), "Wired Stone (Outlet)", "name");
        helper.assertValueEqual(stone.toggle().item().toStack().getHoverName().getString(), "Wired Stone (Switch)", "name");
        helper.assertValueEqual(stone.doorbell().item().toStack().getHoverName().getString(), "Wired Stone (Doorbell)", "name");
        helper.succeed();
    }

    /** Compares everything that a player or a creature notices about a block with the original. */
    static void propertiesAreTheSame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        List<ItemStack> tools = List.of(ItemStack.EMPTY, new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.IRON_AXE),
                new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE), new ItemStack(Items.SHEARS), new ItemStack(Items.IRON_SWORD));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            BlockState original = original(copies).defaultBlockState();
            for (WiredBlocks.Copy<?> wired : copies.all()) {
                String name = wired.block().getId().getPath();
                BlockState copy = wired.block().get().defaultBlockState();
                helper.assertValueEqual(copy.getSounds(level, pos, null), original.getSounds(level, pos, null), "sound of " + name);
                helper.assertValueEqual(copy.getMapColor(level, pos), original.getMapColor(level, pos), "map colour of " + name);
                helper.assertValueEqual(copy.getLightEmission(), original.getLightEmission(), "light of " + name);
                helper.assertValueEqual(copy.getLightDampening(), original.getLightDampening(), "light dampening of " + name);
                helper.assertValueEqual(copy.canOcclude(), original.canOcclude(), "occlusion of " + name);
                helper.assertValueEqual(copy.isRedstoneConductor(level, pos), original.isRedstoneConductor(level, pos), "conductor " + name);
                helper.assertValueEqual(copy.isSuffocating(level, pos), original.isSuffocating(level, pos), "suffocating " + name);
                helper.assertValueEqual(copy.is(BlockTags.BLOCKS_MOTION), original.is(BlockTags.BLOCKS_MOTION), "solid " + name);
                helper.assertValueEqual(copy.is(BlockTags.BLOCKS_MOTION_NO_LEAVES), original.is(BlockTags.BLOCKS_MOTION_NO_LEAVES),
                        "solid " + name);
                helper.assertValueEqual(
                        copy.shouldDisplayFluidOverlay(level, pos, Fluids.WATER.defaultFluidState()),
                        original.shouldDisplayFluidOverlay(level, pos, Fluids.WATER.defaultFluidState()), "water behind " + name);
                helper.assertValueEqual(copy.getBlock().getExplosionResistance(), original.getBlock().getExplosionResistance(),
                        "explosion resistance of " + name);
                helper.assertValueEqual(copy.requiresCorrectToolForDrops(), original.requiresCorrectToolForDrops(), "tool for " + name);
                helper.assertValueEqual(copy.getDestroySpeed(level, pos), original.getDestroySpeed(level, pos), "hardness of " + name);
                for (ItemStack tool : tools) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, tool);
                    helper.assertValueEqual(copy.getDestroyProgress(player, level, pos), original.getDestroyProgress(player, level, pos),
                            "mining speed of " + name + " with " + tool);
                    helper.assertValueEqual(player.hasCorrectToolForDrops(copy), player.hasCorrectToolForDrops(original),
                            "correct tool for " + name + ": " + tool);
                }
            }
        }
        helper.succeed();
    }

    /** Checks the generated tags, loot tables and recipes the way the game uses them. */
    static void tagsLootAndRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            Item source = original(copies).asItem();
            Map<WiredBlocks.Copy<?>, Item> wires = Map.of(copies.straight(), ModItems.WIRE.get(),
                    copies.corner(), ModItems.WIRE_CORNER.get(), copies.junction(), ModItems.WIRE_JUNCTION.get(),
                    copies.outlet(), ModItems.OUTLET.get(), copies.toggle(), ModItems.SWITCH.get(),
                    copies.doorbell(), ModItems.DOORBELL.get());
            wires.forEach((copy, wire) -> {
                String name = copy.block().getId().getPath();
                BlockState state = copy.block().get().defaultBlockState();
                helper.assertTrue(state.is(ModBlockTags.WIRED_BLOCKS), name + " is not in the block tag");
                helper.assertTrue(copy.item().toStack().is(ModItemTags.WIRED_BLOCKS), name + " is not in the item tag");
                // A netherite pickaxe is enough for everything that needs one.
                List<ItemStack> drops = Block.getDrops(state, level, helper.absolutePos(POS), null, null, new ItemStack(Items.NETHERITE_PICKAXE));
                helper.assertTrue(drops.size() == 1 && drops.getFirst().is(copy.item().get()) && drops.getFirst().getCount() == 1,
                        name + " drops " + drops);
                CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(source), new ItemStack(wire)));
                CraftingRecipe recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value();
                ItemStack result = recipe.assemble(input);
                helper.assertTrue(result.is(copy.item().get()) && result.getCount() == 1,
                        source + " and " + wire + " make " + result + " instead of " + name);
                helper.assertValueEqual(recipe.group(), "wired_" + copies.entry().source().getPath(), "group of " + name);
            });
        }
        helper.succeed();
    }

    /** A copy of a netherite block does not burn in lava, just like the original. */
    static void itemsBurnLikeTheOriginals(GameTestHelper helper) {
        DamageSources sources = helper.getLevel().damageSources();
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            ItemStack source = new ItemStack(original(copies));
            for (WiredBlocks.Copy<?> copy : copies.all()) {
                for (DamageSource damage : List.of(sources.inFire(), sources.lava(), sources.explosion(null, null))) {
                    helper.assertValueEqual(copy.item().toStack().canBeHurtBy(damage), source.canBeHurtBy(damage),
                            damage.getMsgId() + " and " + copy.item().getId().getPath());
                }
            }
        }
        helper.assertFalse(copiesOf("netherite_block").straight().item().toStack().canBeHurtBy(sources.lava()), "Lava destroys netherite");
        helper.succeed();
    }

    /** The looks come from vanilla models and a few shared ones: checks the files, because a server does not load them. */
    static void looksAreShared(GameTestHelper helper) {
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            Set<String> baseModels = copies.entry().baseModel().stream().map(model -> model.model().toString()).collect(Collectors.toSet());
            for (WiredBlocks.Copy<?> copy : copies.all()) {
                String name = copy.block().getId().getPath();
                JsonArray parts = readAsset("blockstates/" + name + ".json").getAsJsonArray("multipart");
                JsonObject base = parts.get(0).getAsJsonObject();
                helper.assertFalse(base.has("when"), "the base of " + name + " has a condition");
                helper.assertValueEqual(models(base.get("apply")), baseModels, "base of " + name);
                Set<String> markers = new HashSet<>();
                for (JsonElement part : parts.asList().subList(1, parts.size())) {
                    // The markers of a doorbell are always at the same sides.
                    boolean isAlwaysThere = copy == copies.doorbell()
                            && models(part.getAsJsonObject().get("apply")).stream().allMatch(model -> model.contains("marker"));
                    helper.assertTrue(part.getAsJsonObject().has("when") != isAlwaysThere, "wrong condition for a marker of " + name);
                    markers.addAll(models(part.getAsJsonObject().get("apply")));
                }
                String suffix = original(copies) instanceof HalfTransparentBlock ? "_translucent" : "";
                Set<String> expected = Stream.concat(Stream.of(copy == copies.doorbell() ? "marker_input" : "marker"),
                                copy == copies.outlet() ? Stream.of("outlet_cover", "outlet_cover_on", "outlet_cover_overloaded")
                                        : copy == copies.toggle() ? Stream.of("switch_cover", "switch_cover_on")
                                        : copy == copies.doorbell() ? Stream.of("doorbell_cover", "doorbell_cover_on",
                                                "doorbell_cover_pressed", "doorbell_cover_on_pressed") : Stream.of())
                        .map(part -> "electricitypower:block/wired_block_part_" + part + suffix).collect(Collectors.toSet());
                helper.assertValueEqual(markers, expected, "markers of " + name);
                helper.assertTrue(asset("items/" + name + ".json") != null, "no item definition for " + name);
                helper.assertTrue(asset("models/block/" + name + ".json") == null, name + " has a model of its own");
                helper.assertTrue(asset("models/item/" + name + ".json") == null, name + " has a model of its own");
            }
        }
        helper.succeed();
    }

    private static Set<String> models(JsonElement apply) {
        List<JsonElement> variants = apply.isJsonArray() ? apply.getAsJsonArray().asList() : List.of(apply);
        return variants.stream().map(variant -> variant.getAsJsonObject().get("model").getAsString()).collect(Collectors.toSet());
    }

    private static InputStream asset(String path) {
        return ElectricityPower.class.getResourceAsStream("/assets/electricitypower/" + path);
    }

    private static JsonObject readAsset(String path) {
        try (InputStream file = asset(path)) {
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Source, three straight blocks, a corner and a junction, all inside of stone. */
    static void stoneCarriesPower(GameTestHelper helper) {
        WiredBlocks.Copies stone = copiesOf("stone");
        BlockPos start = new BlockPos(2, 4, 4);
        helper.setBlock(start, ModBlocks.CREATIVE_POWER_SOURCE.get());
        BlockState straight = stone.straight().block().get().defaultBlockState().setValue(StraightWiringBlock.FACING, Direction.EAST);
        for (int i = 1; i <= 3; i++) {
            helper.setBlock(start.east(i), straight);
        }
        BlockPos corner = start.east(4);
        BlockPos junction = corner.south();
        helper.setBlock(corner, stone.corner().block().get().defaultBlockState()
                .setValue(CornerWiringBlock.BEND, WireBend.of(Direction.WEST, Direction.SOUTH)));
        helper.setBlock(junction, stone.junction().block().get().defaultBlockState()
                .setValue(JunctionWiringBlock.FACING, Direction.NORTH));
        for (Direction side : Direction.values()) {
            if (side != Direction.NORTH) {
                NetworkTests.wire(helper, junction.relative(side), side);
            }
        }
        // This one touches the corner at a side without an output.
        NetworkTests.wire(helper, corner.east(), Direction.EAST);
        helper.startSequence().thenExecuteAfter(NetworkTests.SETTLE, () -> {
            for (int i = 1; i <= 3; i++) {
                NetworkTests.assertEnergized(helper, start.east(i), true);
            }
            NetworkTests.assertEnergized(helper, junction, true);
            for (Direction side : Direction.values()) {
                if (side != Direction.NORTH) {
                    NetworkTests.assertEnergized(helper, junction.relative(side), true);
                }
            }
            NetworkTests.assertEnergized(helper, corner.east(), false);
            helper.setBlock(start.east(2), Blocks.STONE);
        }).thenExecuteAfter(NetworkTests.SETTLE, () -> NetworkTests.assertEnergized(helper, junction, false)).thenSucceed();
    }

    /** They are placed the same way as the thin wires. */
    static void endFacesThePlayer(GameTestHelper helper) {
        WiredBlocks.Copies stone = copiesOf("stone");
        for (WiredBlocks.Copy<? extends WiringBlock> copy : List.of(stone.straight(), stone.corner(), stone.junction())) {
            for (Direction look : Direction.values()) {
                WireTests.placeLooking(helper, copy.item().toStack(), POS, look);
                BlockState state = helper.getBlockState(POS);
                helper.assertValueEqual(state.getBlock(), copy.block().get(), "placed block");
                helper.assertTrue(Faces.directions(copy.block().get().describeNode(state).inputs()).contains(look.getOpposite()), "end when looking " + look);
                helper.setBlock(POS, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    /** Rain and snow stop at the highest block that the game thinks is solid. */
    static void blocksKeepTheRainOut(GameTestHelper helper) {
        // Every test has a ceiling of barriers, which would stop the rain as well.
        BlockPos pos = helper.absolutePos(POS).atY(helper.absolutePos(new BlockPos(0, ModGameTests.HEIGHT + 4, 0)).getY());
        List<Block> blocks = Stream.concat(ModBlocks.BLOCKS.getEntries().stream(), WiredBlocks.BLOCKS.getEntries().stream())
                .<Block>map(holder -> holder.get()).toList();
        for (Block block : blocks) {
            helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            helper.assertValueEqual(helper.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()), pos.getY() + 1,
                    "height with " + block);
        }
        helper.getLevel().removeBlock(pos, false);
        helper.succeed();
    }

    /** Places all straight copies in the world, a part of them at a time, breaks them and looks at what is on the ground. */
    static void allCanBePlacedAndBroken(GameTestHelper helper) {
        List<BlockPos> positions = BlockPos.betweenClosedStream(1, 2, 1, 14, 2, 14).map(BlockPos::immutable).toList();
        var sequence = helper.startSequence();
        for (int start = 0; start < WiredBlocks.ALL.size(); start += positions.size()) {
            List<WiredBlocks.Copies> batch =
                    WiredBlocks.ALL.subList(start, Math.min(start + positions.size(), WiredBlocks.ALL.size()));
            sequence.thenExecute(() -> {
                for (int i = 0; i < batch.size(); i++) {
                    helper.setBlock(positions.get(i), batch.get(i).straight().block().get());
                }
            }).thenExecuteAfter(NetworkTests.SETTLE, () -> {
                for (int i = 0; i < batch.size(); i++) {
                    helper.assertBlockPresent(batch.get(i).straight().block().get(), positions.get(i));
                    helper.getLevel().destroyBlock(helper.absolutePos(positions.get(i)), true);
                    helper.assertBlockPresent(Blocks.AIR, positions.get(i));
                }
                Map<Item, Integer> dropped = helper.getEntities(EntityTypes.ITEM).stream()
                        .collect(Collectors.toMap(item -> item.getItem().getItem(), item -> item.getItem().getCount(), Integer::sum));
                Map<Item, Integer> expected = batch.stream()
                        .collect(Collectors.toMap(copies -> copies.straight().item().get(), copies -> 1));
                helper.assertValueEqual(dropped, expected, "dropped items");
                helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
            });
        }
        sequence.thenSucceed();
    }
}
