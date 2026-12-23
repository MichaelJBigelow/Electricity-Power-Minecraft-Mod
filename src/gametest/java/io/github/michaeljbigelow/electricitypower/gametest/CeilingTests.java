package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CeilingBlock;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlock;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Ceiling Fan and the Chandelier: where they take power from, and what they do with more or less of it. */
final class CeilingTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos POS = new BlockPos(7, 4, 7);
    private static final BlockPos DIMMER = POS.above(2);

    private CeilingTests() {
    }

    private static List<Block> blocks() {
        return List.of(ModBlocks.CEILING_FAN.get(), ModBlocks.CHANDELIER.get());
    }

    /** Puts a source next to the neighbor at a side, so that it has power if it can take any. */
    private static void assertPowers(GameTestHelper helper, GameTestSequence sequence, Block block, Direction side,
            BlockState neighbor, boolean expected) {
        BlockPos pos = POS.relative(side);
        sequence.thenExecute(() -> {
            helper.setBlock(POS, block);
            helper.setBlock(pos, neighbor);
            NetworkTests.source(helper, pos.relative(side));
        }).thenExecuteAfter(SETTLE, () -> {
            helper.assertTrue(helper.getBlockState(POS).getValue(CeilingBlock.LIT) == expected,
                    neighbor + " at " + side + " should " + (expected ? "" : "not ") + "power " + block);
            helper.setBlock(pos.relative(side), Blocks.AIR);
            helper.setBlock(pos, Blocks.AIR);
        }).thenExecuteAfter(SETTLE, () -> helper.assertBlockProperty(POS, CeilingBlock.LIT, false));
    }

    static void takePowerOnlyAtTheTop(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Block block : blocks()) {
            for (Direction side : Direction.values()) {
                assertPowers(helper, sequence, block, side, ModBlocks.WIRE_JUNCTION.get().defaultBlockState(), side == Direction.UP);
            }
        }
        sequence.thenSucceed();
    }

    static void takePowerOnlyFromWires(GameTestHelper helper) {
        WiredBlocks.Copies copies = WiredBlocks.ALL.getFirst();
        BlockState junction = ModBlocks.WIRE_JUNCTION.get().defaultBlockState();
        var sequence = helper.startSequence();
        for (Block block : blocks()) {
            assertPowers(helper, sequence, block, Direction.UP, copies.junction().block().get().defaultBlockState(), true);
            assertPowers(helper, sequence, block, Direction.UP, ModBlocks.CREATIVE_POWER_SOURCE.get().defaultBlockState(), false);
            assertPowers(helper, sequence, block, Direction.UP,
                    ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.ON, true), false);
            // It works again with a wire at the same place.
            assertPowers(helper, sequence, block, Direction.UP, junction, true);
        }
        sequence.thenSucceed();
    }

    /** A new one that is placed below a wire or a source by hand. */
    static void canBePlacedByHand(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Block block : blocks()) {
            for (boolean wire : new boolean[] {true, false}) {
                sequence.thenExecute(() -> {
                    helper.setBlock(POS.above(), wire ? ModBlocks.WIRE_JUNCTION.get() : ModBlocks.CREATIVE_POWER_SOURCE.get());
                    NetworkTests.source(helper, POS.above(2));
                }).thenExecuteAfter(SETTLE, () -> {
                    PlacementTests.click(helper, new ItemStack(block), POS.above(), Direction.DOWN, 0, 0);
                    helper.assertBlockPresent(block, POS);
                }).thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(POS, CeilingBlock.LIT, wire);
                    helper.setBlock(POS, Blocks.AIR);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** Turns the knob of a dimmer above the block. */
    private static void followThePower(GameTestHelper helper, Block block, int fullLoad, int[] light) {
        NetworkTests.source(helper, DIMMER.above());
        NetworkTests.wire(helper, POS.above(), Direction.DOWN);
        helper.setBlock(POS, block);
        var sequence = helper.startSequence();
        for (int dial : new int[] {10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 1, 5, 10}) {
            sequence.thenExecute(() -> helper.setBlock(DIMMER, DimmerTests.state(Direction.NORTH, dial)))
                    .thenExecuteAfter(SETTLE, () -> {
                        BlockState state = helper.getBlockState(POS);
                        helper.assertBlockProperty(POS, CeilingBlock.LIT, dial > 0);
                        helper.assertBlockProperty(POS, DimmableLight.POWER, dial > 0 ? dial : 10);
                        helper.assertValueEqual(state.getLightEmission(helper.getLevel(), helper.absolutePos(POS)), light[dial],
                                "light at " + dial);
                        if (dial > 0) {
                            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(POS)).load(),
                                    fullLoad * dial / 10L, "load at " + dial);
                        }
                    });
        }
        sequence.thenSucceed();
    }

    static void chandelierFollowsThePower(GameTestHelper helper) {
        followThePower(helper, ModBlocks.CHANDELIER.get(), 10, new int[] {0, 2, 3, 5, 6, 8, 9, 11, 12, 14, 15});
    }

    static void fanFollowsThePower(GameTestHelper helper) {
        followThePower(helper, ModBlocks.CEILING_FAN.get(), 20, new int[11]);
    }

    /** The blades only turn on the client, so this calls what happens there. */
    static void fanSpeedsUpAndSlowsDown(GameTestHelper helper) {
        BlockState off = ModBlocks.CEILING_FAN.get().defaultBlockState();
        helper.setBlock(POS, off);
        CeilingFanBlockEntity fan = helper.getBlockEntity(POS, CeilingFanBlockEntity.class);
        fan.turn();
        helper.assertTrue(fan.speed() == 0 && fan.angle(1) == 0, "a fan without power turns");
        float slower = 0;
        for (int power = 1; power <= 10; power++) {
            fan.setBlockState(off.setValue(CeilingFanBlock.LIT, true).setValue(CeilingFanBlock.POWER, power));
            for (int tick = 0; tick < 200; tick++) {
                float before = fan.speed();
                float end = fan.angle(1);
                fan.turn();
                helper.assertTrue(fan.speed() >= before, "it gets slower with more power");
                helper.assertTrue(Math.abs(fan.angle(0) - end % 360) < 0.01F, "the blades jump");
            }
            helper.assertTrue(Math.abs(fan.speed() - CeilingFanBlockEntity.fullSpeed(fan.getBlockState())) < 0.1F, "too slow");
            helper.assertTrue(fan.speed() > slower + 3, "not faster with power " + power);
            slower = fan.speed();
        }
        fan.setBlockState(off);
        fan.turn();
        helper.assertTrue(fan.speed() > 0, "it stops at once");
        for (int tick = 0; tick < 200; tick++) {
            fan.turn();
        }
        helper.assertTrue(fan.speed() == 0, "it does not stop");
        helper.succeed();
    }

    static void stopInAnOverload(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 5, 7);
        PowerLimitTests.burningGenerator(helper, generator);
        for (int i = 1; i <= 6; i++) {
            helper.setBlock(generator.east(i), ModBlocks.WIRE_JUNCTION.get());
            // 5 x 20 W and 10 W are too much for 100 W.
            helper.setBlock(generator.east(i).below(), i == 6 ? ModBlocks.CHANDELIER.get() : ModBlocks.CEILING_FAN.get());
        }
        BlockPos fan = generator.east().below();
        BlockPos chandelier = generator.east(6).below();
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(fan, CeilingBlock.LIT, false);
                    helper.assertBlockProperty(chandelier, CeilingBlock.LIT, false);
                    helper.setBlock(generator.east(2).below(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(fan, CeilingBlock.LIT, true);
                    helper.assertBlockProperty(chandelier, CeilingBlock.LIT, true);
                })
                .thenSucceed();
    }

    static void haveRecipes(GameTestHelper helper) {
        ItemStack none = ItemStack.EMPTY;
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack planks = new ItemStack(Items.BIRCH_PLANKS);
        ItemStack glass = new ItemStack(Items.GLASS);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, wire, iron, none, copper, none,
                planks, planks, planks)), ModBlocks.CEILING_FAN.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(none, wire, none, copper, copper, copper,
                glass, new ItemStack(Items.GLOWSTONE_DUST), glass)), ModBlocks.CHANDELIER.get());
        helper.succeed();
    }
}
