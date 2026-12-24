package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.RecessedLightBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;

/** The Recessed Light: which sides power gets through, and where its light goes. */
final class RecessedLightTests {
    private static final BlockPos LIGHT = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;

    private RecessedLightTests() {
    }

    private static void light(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.RECESSED_LIGHT.get());
    }

    /** For each pair of sides: power gets from one to the other, unless one of them is the bottom. */
    static void passesPowerOnFiveSides(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction in : Direction.values()) {
            for (Direction out : Direction.values()) {
                if (in == out) {
                    continue;
                }
                sequence.thenExecute(() -> {
                    light(helper, LIGHT);
                    NetworkTests.source(helper, LIGHT.relative(in));
                    NetworkTests.wire(helper, LIGHT.relative(out), out);
                }).thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(LIGHT, RecessedLightBlock.LIT, in != Direction.DOWN);
                    NetworkTests.assertEnergized(helper, LIGHT.relative(out), in != Direction.DOWN && out != Direction.DOWN);
                    for (BlockPos pos : List.of(LIGHT, LIGHT.relative(in), LIGHT.relative(out))) {
                        helper.setBlock(pos, Blocks.AIR);
                    }
                }).thenIdle(SETTLE);
            }
        }
        sequence.thenSucceed();
    }

    /** Each light in a row uses its own power. Those on the way count like a wire for the range, and the one at the end does not. */
    static void rowOfLights(GameTestHelper helper) {
        RangeTests.setRange(helper, 4);
        BlockPos start = new BlockPos(2, 4, 7);
        NetworkTests.source(helper, start);
        for (int i = 1; i <= 6; i++) {
            light(helper, start.east(i));
        }
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            for (int i = 1; i <= 6; i++) {
                helper.assertBlockProperty(start.east(i), RecessedLightBlock.LIT, i <= 5);
            }
            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(start)).load(), 50L, "load");
        }).thenSucceed();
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
        NetworkTests.wire(helper, LIGHT.above(), Direction.UP);
        NetworkTests.source(helper, LIGHT.above(2));
        helper.startSequence()
                // See UvLightTests about the waiting.
                .thenWaitUntil(() -> assertBlockLight(helper, below, RecessedLightBlock.LIGHT - 1))
                .thenExecuteAfter(20, () -> {
                    for (Direction side : Direction.values()) {
                        if (side != Direction.DOWN) {
                            assertBlockLight(helper, LIGHT.relative(side), 0);
                        }
                    }
                    helper.setBlock(LIGHT.above(2), Blocks.AIR);
                })
                .thenWaitUntil(() -> assertBlockLight(helper, below, 0))
                .thenSucceed();
    }

    private static void assertBlockLight(GameTestHelper helper, BlockPos pos, int expected) {
        helper.assertValueEqual(helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos)), expected,
                "light at " + pos);
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, wire, iron, wire, new ItemStack(Items.GLOWSTONE_DUST), wire,
                iron, new ItemStack(Items.GLASS), iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.RECESSED_LIGHT.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
