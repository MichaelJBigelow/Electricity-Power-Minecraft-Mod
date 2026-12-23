package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.FloorLampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The Floor Lamp: its two halves, where it can be plugged in, and its light. */
final class FloorLampTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos LOWER = new BlockPos(7, 3, 7);
    private static final BlockPos UPPER = LOWER.above();

    private FloorLampTests() {
    }

    private static void place(GameTestHelper helper) {
        helper.setBlock(LOWER.below(), Blocks.STONE);
        PlacementTests.click(helper, new ItemStack(ModItems.FLOOR_LAMP.get()), LOWER.below(), Direction.UP, 0, 0);
        assertHalves(helper);
    }

    private static void assertHalves(GameTestHelper helper) {
        helper.assertBlockPresent(ModBlocks.FLOOR_LAMP.get(), LOWER);
        helper.assertBlockPresent(ModBlocks.FLOOR_LAMP.get(), UPPER);
        helper.assertBlockProperty(LOWER, FloorLampBlock.HALF, DoubleBlockHalf.LOWER);
        helper.assertBlockProperty(UPPER, FloorLampBlock.HALF, DoubleBlockHalf.UPPER);
    }

    /** Both halves have the same power, but only the upper one shines. */
    private static void assertLight(GameTestHelper helper, int power, int light) {
        for (BlockPos pos : List.of(LOWER, UPPER)) {
            BlockState state = helper.getBlockState(pos);
            helper.assertBlockProperty(pos, FloorLampBlock.LIT, power > 0);
            helper.assertBlockProperty(pos, DimmableLight.POWER, power > 0 ? power : 10);
            helper.assertValueEqual(state.getLightEmission(helper.getLevel(), helper.absolutePos(pos)),
                    pos.equals(UPPER) ? light : 0, "light of " + state);
        }
    }

    /** An outlet with a source next to it, but neither in front of it nor behind it. */
    private static BlockPos outlet(GameTestHelper helper, BlockPos pos, Direction front) {
        helper.setBlock(pos, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, front));
        BlockPos source = pos.relative(front.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST);
        NetworkTests.source(helper, source);
        return source;
    }

    /** At each side of each half: only an outlet whose front faces the lower half turns the lamp on. */
    static void onlyTheLowerHalfPlugsIn(GameTestHelper helper) {
        place(helper);
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            for (BlockPos half : List.of(LOWER, UPPER)) {
                BlockPos outlet = half.relative(side);
                if (outlet.equals(LOWER) || outlet.equals(UPPER)) {
                    continue;
                }
                for (Direction front : List.of(side.getOpposite(), side)) {
                    boolean expected = half.equals(LOWER) && front != side;
                    BlockPos[] source = new BlockPos[1];
                    sequence.thenExecute(() -> source[0] = outlet(helper, outlet, front)).thenExecuteAfter(SETTLE, () -> {
                        assertHalves(helper);
                        helper.assertBlockProperty(outlet, OutletBlock.POWERED, true);
                        assertLight(helper, expected ? 10 : 0, expected ? 15 : 0);
                        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(outlet)).load(),
                                expected ? 10L : 0L, "load at " + side + " of " + half);
                        helper.setBlock(source[0], Blocks.AIR);
                        helper.setBlock(outlet, Blocks.AIR);
                    }).thenExecuteAfter(SETTLE, () -> assertLight(helper, 0, 0));
                }
            }
        }
        sequence.thenSucceed();
    }

    static void canBeDimmed(GameTestHelper helper) {
        place(helper);
        BlockPos outlet = LOWER.south();
        BlockPos dimmer = outlet.south();
        helper.setBlock(outlet, ModBlocks.OUTLET.get());
        helper.setBlock(dimmer, DimmerTests.state(Direction.UP, 10));
        NetworkTests.source(helper, dimmer.south());
        int[] light = {0, 2, 3, 5, 6, 8, 9, 11, 12, 14, 15};
        var sequence = helper.startSequence();
        for (int dial : new int[] {10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 1, 5, 10}) {
            sequence.thenExecute(() -> helper.setBlock(dimmer, DimmerTests.state(Direction.UP, dial)))
                    .thenExecuteAfter(SETTLE, () -> {
                        assertLight(helper, dial, light[dial]);
                        if (dial > 0) {
                            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(outlet)).load(),
                                    (long) dial, "load");
                        }
                    });
        }
        sequence.thenSucceed();
    }

    /** A lamp that is placed in front of an outlet that already has power shines at once. */
    static void newLampShines(GameTestHelper helper) {
        outlet(helper, LOWER.south(), Direction.NORTH);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> place(helper))
                .thenExecuteAfter(SETTLE, () -> assertLight(helper, 10, 15))
                .thenSucceed();
    }

    static void needsRoomForBothHalves(GameTestHelper helper) {
        ItemStack lamp = new ItemStack(ModItems.FLOOR_LAMP.get());
        helper.setBlock(LOWER.below(), Blocks.STONE);
        helper.setBlock(UPPER, Blocks.STONE);
        PlacementTests.click(helper, lamp, LOWER.below(), Direction.UP, 0, 0);
        helper.assertBlockPresent(Blocks.AIR, LOWER);
        helper.assertValueEqual(lamp.getCount(), 1, "lamps left");
        // Tall grass makes room.
        helper.setBlock(LOWER.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(LOWER, Blocks.SHORT_GRASS);
        helper.setBlock(UPPER, Blocks.AIR);
        PlacementTests.click(helper, lamp, LOWER.below(), Direction.UP, 0, 0);
        assertHalves(helper);
        helper.succeed();
    }

    /** No matter which half goes away, the other one follows. */
    private static void breakHalf(GameTestHelper helper, BlockPos half, GameType mode, int drops) {
        place(helper);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        player.gameMode.destroyBlock(helper.absolutePos(half));
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertBlockPresent(Blocks.AIR, LOWER);
        helper.assertBlockPresent(Blocks.AIR, UPPER);
        helper.assertItemEntityCountIs(ModItems.FLOOR_LAMP.get(), LOWER, 3, drops);
        helper.killAllEntities();
    }

    static void breaksAsOneBlock(GameTestHelper helper) {
        for (BlockPos half : List.of(LOWER, UPPER)) {
            breakHalf(helper, half, GameType.SURVIVAL, 1);
            breakHalf(helper, half, GameType.CREATIVE, 0);
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        assertRecipe(helper, CraftingInput.of(1, 3, List.of(new ItemStack(ModItems.LAMP.get()),
                new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.OAK_PLANKS))), ModBlocks.FLOOR_LAMP.get());
        helper.succeed();
    }

    static void assertRecipe(GameTestHelper helper, CraftingInput input, ItemLike expected) {
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(expected.asItem()), "The recipe makes " + result);
    }
}
