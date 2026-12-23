package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.SmallWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** The small wind turbine. */
final class WindTurbineTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos TURBINE = new BlockPos(8, 5, 8);
    private static final BlockPos OUTLET = TURBINE.below(2);

    private WindTurbineTests() {
    }

    /** A turbine, a wire that leads down, and three outlets below each other. Lamps in front of them need 10 W each. */
    private static void turbineWithLamps(GameTestHelper helper, int lamps) {
        NetworkTests.wire(helper, TURBINE.below(), Direction.DOWN);
        for (int i = 0; i < 3; i++) {
            helper.setBlock(OUTLET.below(i),
                    ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
            if (i < lamps) {
                helper.setBlock(OUTLET.below(i).south(), ModBlocks.LAMP.get());
            }
        }
        helper.setBlock(TURBINE, ModBlocks.SMALL_WIND_TURBINE.get());
    }

    private static void assertCircuit(GameTestHelper helper, long supply, long load) {
        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)),
                new Circuit(supply, load, true), "circuit");
    }

    static void powersTwoLamps(GameTestHelper helper) {
        turbineWithLamps(helper, 2);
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

    static void powerComesOutAtTheBottom(GameTestHelper helper) {
        helper.setBlock(TURBINE, ModBlocks.SMALL_WIND_TURBINE.get());
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, TURBINE.relative(side), side);
        }
        helper.runAfterDelay(SETTLE, () -> {
            for (Direction side : Direction.values()) {
                NetworkTests.assertEnergized(helper, TURBINE.relative(side), side == Direction.DOWN);
            }
            helper.succeed();
        });
    }

    /** The blades turn while the block below takes the power. */
    static void turnsOnlyWhileConnected(GameTestHelper helper) {
        BlockPos below = TURBINE.below();
        helper.setBlock(TURBINE, ModBlocks.SMALL_WIND_TURBINE.get());
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, false);
        helper.setBlock(below, Blocks.STONE);
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, false);
        NetworkTests.wire(helper, below, Direction.EAST);
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, false);
        NetworkTests.wire(helper, below, Direction.DOWN);
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, true);
        helper.setBlock(below, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, true);
        helper.setBlock(below, Blocks.AIR);
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, false);

        // A player places it on a wire that is already there.
        helper.setBlock(TURBINE, Blocks.AIR);
        NetworkTests.wire(helper, below, Direction.DOWN);
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.SMALL_WIND_TURBINE.get()), TURBINE, Direction.NORTH);
        helper.assertBlockProperty(TURBINE, SmallWindTurbineBlock.CONNECTED, true);
        helper.succeed();
    }

    /** Has to run alone, because it changes the weather. */
    static void suppliesTwiceAsMuchInAThunderstorm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        turbineWithLamps(helper, 3);
        helper.startSequence()
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, 20, 30);
                    level.setRainLevel(1);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, 20, 30);
                    level.setRainLevel(1);
                    level.setThunderLevel(1);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, 40, 30);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, true);
                    level.setRainLevel(0);
                    level.setThunderLevel(0);
                })
                .thenExecuteAfter(SETTLE + 1, () -> {
                    assertCircuit(helper, 20, 30);
                    helper.assertBlockProperty(OUTLET.south(), LampBlock.LIT, false);
                })
                .thenSucceed();
    }
}
