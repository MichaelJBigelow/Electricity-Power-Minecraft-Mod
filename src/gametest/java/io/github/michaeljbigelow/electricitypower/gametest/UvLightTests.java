package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.UvLightBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The UV Light: where its light goes, and what it does to crops. */
final class UvLightTests {
    private static final BlockPos LIGHT = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;
    /** The game works out light in the background, which takes a moment longer. */
    private static final int SETTLE_LIGHT = 20;

    private UvLightTests() {
    }

    private static void light(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.UV_LIGHT.get());
    }

    /** A wire at the given side of the light, with one end to the light and a source at the other. */
    private static void supply(GameTestHelper helper, Direction side) {
        BlockPos wire = LIGHT.relative(side);
        NetworkTests.wire(helper, wire, side);
        NetworkTests.source(helper, wire.relative(side));
    }

    private static void assertLit(GameTestHelper helper, boolean expected) {
        helper.assertBlockProperty(LIGHT, UvLightBlock.LIT, expected);
    }

    private static void assertBlockLight(GameTestHelper helper, BlockPos pos, int expected) {
        helper.assertValueEqual(helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos)), expected,
                "light at " + pos);
    }

    /** Every kind of wire works at the top and at the four sides, but not at the bottom, where the crop is. */
    static void needsAWireThatIsNotBelow(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Block kind : List.of(ModBlocks.WIRE.get(), ModBlocks.WIRE_JUNCTION.get(),
                WiredBlocks.ALL.getFirst().junction().block().get())) {
            for (Direction side : Direction.values()) {
                boolean works = side != Direction.DOWN;
                BlockPos wire = LIGHT.relative(side);
                sequence.thenExecute(() -> {
                    light(helper, LIGHT);
                    assertLit(helper, false);
                    supply(helper, side);
                    if (kind != ModBlocks.WIRE.get()) {
                        helper.setBlock(wire, kind);
                    }
                }).thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, wire, true);
                    assertLit(helper, works);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(wire)).load(),
                            works ? 10L : 0L, "load");
                    helper.setBlock(wire.relative(side), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, false);
                    helper.setBlock(wire, Blocks.AIR);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** The space below the light is closed, so that light around it could only come out of the housing. */
    static void shinesOnlyDownwards(GameTestHelper helper) {
        BlockPos below = LIGHT.below();
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                helper.setBlock(below.relative(side), Blocks.STONE);
            }
        }
        light(helper, LIGHT);
        supply(helper, Direction.UP);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_LIGHT, () -> {
                    assertLit(helper, true);
                    // A torch lights up the block next to it with 13.
                    assertBlockLight(helper, below, 3);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        assertBlockLight(helper, LIGHT.relative(side), 0);
                    }
                    // With a wire at the side, the top is free.
                    helper.setBlock(LIGHT.above(), Blocks.AIR);
                    helper.setBlock(LIGHT.above(2), Blocks.AIR);
                    supply(helper, Direction.EAST);
                })
                .thenExecuteAfter(SETTLE_LIGHT, () -> {
                    assertLit(helper, true);
                    assertBlockLight(helper, below, 3);
                    assertBlockLight(helper, LIGHT.above(), 0);
                    helper.setBlock(LIGHT.east(2), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE_LIGHT, () -> {
                    assertLit(helper, false);
                    assertBlockLight(helper, below, 0);
                })
                .thenSucceed();
    }

    /** Two rows of wheat below UV lights, one with power. Counts how often the wheat grows while the game ticks the blocks. */
    static void cropsGrowTwiceAsFast(GameTestHelper helper) {
        int length = 12;
        BlockPos litCrop = new BlockPos(2, 2, 4);
        BlockPos darkCrop = new BlockPos(2, 2, 11);
        for (BlockPos start : List.of(litCrop, darkCrop)) {
            for (int i = 0; i < length; i++) {
                BlockPos crop = start.east(i);
                helper.setBlock(crop.below(), farmland());
                helper.setBlock(crop, Blocks.WHEAT);
                light(helper, crop.above());
                helper.setBlock(crop.above(2), ModBlocks.WIRE_JUNCTION.get());
            }
        }
        // 12 lights need more than a coal generator supplies, but this source has no limit.
        NetworkTests.source(helper, litCrop.above(2).west());
        helper.startSequence()
                .thenExecuteAfter(SETTLE_LIGHT, () -> {
                    for (int i = 0; i < length; i++) {
                        helper.assertBlockProperty(litCrop.east(i).above(), UvLightBlock.LIT, true);
                        helper.assertBlockProperty(darkCrop.east(i).above(), UvLightBlock.LIT, false);
                    }
                    ServerLevel level = helper.getLevel();
                    List<BlockPos> crops = List.of(litCrop, darkCrop);
                    int[] growth = new int[2];
                    for (int round = 0; round < 800; round++) {
                        crops.stream().flatMap(start -> BlockPos.betweenClosedStream(start, start.east(length - 1)))
                                .map(pos -> level.getChunkAt(helper.absolutePos(pos))).distinct().toList()
                                .forEach(chunk -> level.tickChunk(chunk, 3000));
                        for (int row = 0; row < 2; row++) {
                            for (int i = 0; i < length; i++) {
                                BlockPos crop = crops.get(row).east(i);
                                growth[row] += helper.getBlockState(crop).getValue(CropBlock.AGE);
                                helper.setBlock(crop, Blocks.WHEAT);
                                helper.setBlock(crop.below(), farmland());
                            }
                        }
                    }
                    double ratio = (double) growth[0] / growth[1];
                    helper.assertTrue(growth[1] > 1000 && ratio > 1.6 && ratio < 2.4,
                            "Wheat grew " + growth[0] + " times with UV light and " + growth[1] + " times without");
                })
                .thenSucceed();
    }

    private static BlockState farmland() {
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
    }

    /** The light gives its random ticks to the crop directly below it, and to nothing else. */
    static void helpsOnlyTheCropDirectlyBelow(GameTestHelper helper) {
        BlockPos below = LIGHT.below();
        light(helper, LIGHT);
        supply(helper, Direction.UP);
        helper.startSequence()
                .thenExecuteAfter(SETTLE_LIGHT, () -> {
                    // A plant that is no crop
                    helper.setBlock(below.below(), Blocks.GRASS_BLOCK);
                    helper.setBlock(below, Blocks.OAK_SAPLING);
                    BlockState sapling = helper.getBlockState(below);
                    tickLight(helper);
                    helper.assertValueEqual(helper.getBlockState(below), sapling, "sapling");
                    // A crop with a gap
                    helper.setBlock(below, Blocks.AIR);
                    helper.setBlock(below.below(2), farmland());
                    helper.setBlock(below.below(), Blocks.WHEAT);
                    tickLight(helper);
                    helper.assertBlockProperty(below.below(), CropBlock.AGE, 0);
                    // A crop directly below, which stops when it is fully grown
                    helper.setBlock(below.below(), farmland());
                    helper.setBlock(below, Blocks.WHEAT);
                    tickLight(helper);
                    helper.assertBlockProperty(below, CropBlock.AGE, CropBlock.MAX_AGE);
                    helper.assertFalse(ModBlocks.UV_LIGHT.get().defaultBlockState().isRandomlyTicking(),
                            "A light without power does something");
                })
                .thenSucceed();
    }

    /** As many random ticks as the light gets in several hours. */
    private static void tickLight(GameTestHelper helper) {
        for (int i = 0; i < 1000; i++) {
            helper.getBlockState(LIGHT).randomTick(helper.getLevel(), helper.absolutePos(LIGHT), helper.getLevel().getRandom());
        }
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI);
        ItemStack glass = new ItemStack(Items.GLASS);
        CraftingInput input = CraftingInput.of(3, 3,
                List.of(iron, iron, iron, lapis, new ItemStack(Items.GLOWSTONE_DUST), lapis, glass, glass, glass));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.UV_LIGHT.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
