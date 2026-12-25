package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LargeWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The two wind turbines. */
final class WindTurbineTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos TURBINE = new BlockPos(8, 6, 8);
    private static final BlockPos OUTLET = TURBINE.below(2);

    private WindTurbineTests() {
    }

    /** A turbine, a wire that leads down, and five outlets below each other. Lamps in front of them need 10 W each. */
    private static void turbineWithLamps(GameTestHelper helper, WindTurbineBlock turbine, int lamps) {
        NetworkTests.wire(helper, TURBINE.below(), Direction.DOWN);
        for (int i = 0; i < 5; i++) {
            helper.setBlock(OUTLET.below(i),
                    ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
            if (i < lamps) {
                helper.setBlock(OUTLET.below(i).south(), ModBlocks.LAMP.get());
            }
        }
        place(helper, turbine);
    }

    /** Without looking at what is around it, like a command does. */
    private static void place(GameTestHelper helper, WindTurbineBlock turbine) {
        helper.setBlock(TURBINE, turbine);
        if (isLarge(turbine)) {
            helper.setBlock(TURBINE.above(), turbine.defaultBlockState().setValue(LargeWindTurbineBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    private static boolean isLarge(WindTurbineBlock turbine) {
        return turbine instanceof LargeWindTurbineBlock;
    }

    private static void assertCircuit(GameTestHelper helper, long supply, long load) {
        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)),
                new Circuit(supply, load, true), "circuit");
    }

    static void powersTwoLamps(GameTestHelper helper) {
        turbineWithLamps(helper, ModBlocks.SMALL_WIND_TURBINE.get(), 2);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertCircuit(helper, 20, 20);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, true);
                    helper.setBlock(OUTLET.below(2).south(), ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(OUTLET, OutletBlock.OVERLOADED, true);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, false);
                })
                .thenSucceed();
    }

    static void powerComesOutAtTheBottom(GameTestHelper helper, WindTurbineBlock turbine) {
        place(helper, turbine);
        Map<BlockPos, Direction> wires = new HashMap<>();
        for (BlockPos half : isLarge(turbine) ? List.of(TURBINE, TURBINE.above()) : List.of(TURBINE)) {
            for (Direction side : Direction.values()) {
                if (!helper.getBlockState(half.relative(side)).is(turbine)) {
                    wires.put(half.relative(side), side);
                }
            }
        }
        wires.forEach((pos, side) -> NetworkTests.wire(helper, pos, side));
        helper.runAfterDelay(SETTLE, () -> {
            wires.keySet().forEach(pos -> NetworkTests.assertEnergized(helper, pos, pos.equals(TURBINE.below())));
            helper.succeed();
        });
    }

    /** The blades turn while the block below takes the power. */
    static void turnsOnlyWhileConnected(GameTestHelper helper, WindTurbineBlock turbine) {
        BlockPos below = TURBINE.below();
        place(helper, turbine);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, false);
        helper.setBlock(below, Blocks.STONE);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, false);
        NetworkTests.wire(helper, below, Direction.EAST);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, false);
        NetworkTests.wire(helper, below, Direction.DOWN);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, true);
        helper.setBlock(below, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, true);
        helper.setBlock(below, Blocks.AIR);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, false);

        // A player places it on a wire that is already there.
        helper.setBlock(TURBINE, Blocks.AIR);
        NetworkTests.wire(helper, below, Direction.DOWN);
        WireTests.placeLooking(helper, new ItemStack(turbine), TURBINE, Direction.NORTH);
        helper.assertBlockProperty(TURBINE, WindTurbineBlock.CONNECTED, true);
        helper.succeed();
    }

    /** Has to run alone, because it changes the weather. */
    static void suppliesTwiceAsMuchInAThunderstorm(GameTestHelper helper, WindTurbineBlock turbine, int watts, int lamps) {
        ServerLevel level = helper.getLevel();
        turbineWithLamps(helper, turbine, lamps);
        helper.startSequence()
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, watts, 10 * lamps);
                    level.setRainLevel(1);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, watts, 10 * lamps);
                    level.setRainLevel(1);
                    level.setThunderLevel(1);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, 2 * watts, 10 * lamps);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, true);
                    level.setRainLevel(0);
                    level.setThunderLevel(0);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, watts, 10 * lamps);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, false);
                })
                .thenSucceed();
    }

    private static void clickBelow(GameTestHelper helper, ItemStack stack) {
        PlacementTests.click(helper, stack, TURBINE.below(), Direction.UP, 0, 0);
    }

    /** The blades face the player, and there is one block entity for both halves. */
    static void largeOneHasTwoHalves(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ModItems.LARGE_WIND_TURBINE.get());
        helper.setBlock(TURBINE.below(), Blocks.STONE);
        helper.setBlock(TURBINE.above(), Blocks.STONE);
        clickBelow(helper, stack);
        helper.assertBlockPresent(Blocks.AIR, TURBINE);

        helper.setBlock(TURBINE.above(), Blocks.AIR);
        clickBelow(helper, stack);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            BlockPos pos = half == DoubleBlockHalf.LOWER ? TURBINE : TURBINE.above();
            helper.assertBlockPresent(ModBlocks.LARGE_WIND_TURBINE.get(), pos);
            helper.assertBlockProperty(pos, LargeWindTurbineBlock.HALF, half);
            helper.assertBlockProperty(pos, WindTurbineBlock.FACING, Direction.NORTH);
            helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null == (half == DoubleBlockHalf.LOWER),
                    "wrong block entity in the " + half + " half");
        }
        helper.succeed();
    }

    /** No matter which half goes away, the other one follows, and only one item drops. */
    static void largeOneBreaksAsOneBlock(GameTestHelper helper) {
        for (BlockPos half : List.of(TURBINE, TURBINE.above())) {
            for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
                place(helper, ModBlocks.LARGE_WIND_TURBINE.get());
                var player = helper.makeMockServerPlayerInLevel();
                player.setGameMode(mode);
                player.gameMode.destroyBlock(helper.absolutePos(half));
                helper.getLevel().getServer().getPlayerList().remove(player);
                helper.assertBlockPresent(Blocks.AIR, TURBINE);
                helper.assertBlockPresent(Blocks.AIR, TURBINE.above());
                helper.assertItemEntityCountIs(ModItems.LARGE_WIND_TURBINE.get(), TURBINE, 3, mode == GameType.SURVIVAL ? 1 : 0);
                helper.killAllEntities();
            }
        }
        helper.succeed();
    }

    static void smallOneHasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack none = ItemStack.EMPTY;
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, none, iron, none,
                new ItemStack(Items.COPPER_INGOT), none, iron, new ItemStack(ModItems.WIRE.get()), iron)),
                ModBlocks.SMALL_WIND_TURBINE.get());
        helper.succeed();
    }

    static void largeOneHasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack copper = new ItemStack(Items.COPPER_BLOCK.weathering().unaffected());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron, ItemStack.EMPTY, copper,
                ItemStack.EMPTY, iron, new ItemStack(ModItems.WIRE.get()), iron)), ModBlocks.LARGE_WIND_TURBINE.get());
        helper.succeed();
    }
}
