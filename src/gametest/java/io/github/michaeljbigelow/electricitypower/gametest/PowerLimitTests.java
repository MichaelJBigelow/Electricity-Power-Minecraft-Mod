package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Circuits that need more power than they have. */
final class PowerLimitTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos CENTER = new BlockPos(8, 4, 6);
    /** The source has a wire and a row of outlets on each of these sides. */
    private static final List<Direction> ARMS = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH);

    private static final int OUTLETS_PER_ARM = 5;

    private PowerLimitTests() {
    }

    private static void burningGenerator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        helper.getBlockEntity(pos, CoalGeneratorBlockEntity.class)
                .addFuel(new ItemStack(Items.COAL), helper.makeMockPlayer(GameType.SURVIVAL));
    }

    /** The first outlet of a row. */
    private static BlockPos outlet(BlockPos center, Direction arm) {
        return center.relative(arm, 2);
    }

    /** Builds the three rows of outlets around a source and places lamps on top of them. Returns where the lamps are. */
    private static List<BlockPos> outletsWithLamps(GameTestHelper helper, BlockPos center, int lampCount) {
        List<BlockPos> lamps = new ArrayList<>();
        for (Direction arm : ARMS) {
            NetworkTests.wire(helper, center.relative(arm), arm);
            for (int i = 0; i < OUTLETS_PER_ARM; i++) {
                BlockPos outlet = outlet(center, arm).relative(arm, i);
                helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
                if (lamps.size() < lampCount) {
                    lamps.add(outlet.above());
                    helper.setBlock(outlet.above(), ModBlocks.LAMP.get());
                }
            }
        }
        return lamps;
    }

    private static void assertLamps(GameTestHelper helper, List<BlockPos> lamps, boolean lit) {
        lamps.forEach(lamp -> helper.assertBlockProperty(lamp, LampBlock.LIT, lit));
    }

    private static void assertOverloaded(GameTestHelper helper, BlockPos center, boolean overloaded) {
        for (Direction arm : ARMS) {
            helper.assertBlockProperty(outlet(center, arm), OutletBlock.OVERLOADED, overloaded);
            helper.assertBlockProperty(outlet(center, arm), OutletBlock.POWERED, !overloaded);
            NetworkTests.assertEnergized(helper, center.relative(arm), true);
        }
    }

    private static void assertCircuit(GameTestHelper helper, BlockPos pos, long supply, long load) {
        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(pos)), new Circuit(supply, load, true), "circuit");
    }

    static void eleventhLampIsTooMuch(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 10);
        BlockPos eleventh = outlet(CENTER, Direction.SOUTH).above();
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertLamps(helper, lamps, true);
                    assertOverloaded(helper, CENTER, false);
                    assertCircuit(helper, CENTER, 100, 100);
                    helper.setBlock(eleventh, ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertLamps(helper, lamps, false);
                    helper.assertBlockProperty(eleventh, LampBlock.LIT, false);
                    assertOverloaded(helper, CENTER, true);
                    assertCircuit(helper, CENTER, 100, 110);
                    helper.assertBlockProperty(CENTER, CoalGeneratorBlock.LIT, true);
                    helper.destroyBlock(eleventh);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertLamps(helper, lamps, true);
                    assertOverloaded(helper, CENTER, false);
                })
                .thenSucceed();
    }

    static void secondGeneratorHelps(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 11);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertOverloaded(helper, CENTER, true);
                    burningGenerator(helper, outlet(CENTER, Direction.SOUTH).west());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertOverloaded(helper, CENTER, false);
                    assertLamps(helper, lamps, true);
                    assertCircuit(helper, CENTER, 200, 110);
                })
                .thenSucceed();
    }

    static void circuitsAreIndependent(GameTestHelper helper) {
        BlockPos other = CENTER.above(6);
        burningGenerator(helper, CENTER);
        burningGenerator(helper, other);
        List<BlockPos> tooMany = outletsWithLamps(helper, CENTER, 11);
        List<BlockPos> few = outletsWithLamps(helper, other, 3);
        helper.runAfterDelay(SETTLE, () -> {
            assertOverloaded(helper, CENTER, true);
            assertLamps(helper, tooMany, false);
            assertOverloaded(helper, other, false);
            assertLamps(helper, few, true);
            helper.succeed();
        });
    }

    static void creativeSourceIsUnlimited(GameTestHelper helper) {
        NetworkTests.source(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 15);
        helper.runAfterDelay(SETTLE, () -> {
            assertLamps(helper, lamps, true);
            assertOverloaded(helper, CENTER, false);
            assertCircuit(helper, CENTER, Circuit.UNLIMITED, 150);
            helper.succeed();
        });
    }

    /** Has to run alone, because it changes the settings of the dimension. */
    static void limitsCanBeTurnedOff(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 11);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertOverloaded(helper, CENTER, true);
                    NetworkTests.network(helper).useSettings(PowerSettings.defaults().withoutLimits());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertLamps(helper, lamps, true);
                    assertOverloaded(helper, CENTER, false);
                })
                .thenSucceed();
    }

    static void overloadDoesNotFlicker(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 11);
        helper.startSequence()
                .thenIdle(SETTLE)
                .thenExecuteFor(100, () -> {
                    assertOverloaded(helper, CENTER, true);
                    assertLamps(helper, lamps, false);
                })
                .thenSucceed();
    }

    /** The lamps behind a gate use the power of the generator in front of it. */
    static void gateAddsNoSupply(GameTestHelper helper) {
        BlockPos gate = CENTER.north(1);
        BlockPos generator = CENTER.north(2);
        burningGenerator(helper, generator);
        helper.setBlock(gate, ModBlocks.NOT_GATE.get().defaultBlockState().setValue(LogicGateBlock.FACING, Direction.SOUTH));
        helper.setBlock(CENTER, ModBlocks.WIRE_JUNCTION.get().defaultBlockState()
                .setValue(JunctionWiringBlock.FACING, Direction.NORTH));
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 11);
        helper.startSequence()
                .thenExecuteAfter(3 * SETTLE, () -> {
                    assertCircuit(helper, generator, 100, 110);
                    assertCircuit(helper, outlet(CENTER, Direction.EAST), 100, 110);
                    assertLamps(helper, lamps, false);
                    helper.setBlock(lamps.getLast(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertLamps(helper, lamps.subList(0, 10), true))
                .thenSucceed();
    }

    /** The gate keeps its output for some ticks after its supply is gone. That is no overload. */
    static void gateWithoutSupplyIsNoOverload(GameTestHelper helper) {
        BlockPos gate = CENTER.north(1);
        BlockPos generator = CENTER.north(2);
        BlockPos outlet = outlet(CENTER, Direction.EAST);
        burningGenerator(helper, generator);
        helper.setBlock(gate, ModBlocks.NOT_GATE.get().defaultBlockState().setValue(LogicGateBlock.FACING, Direction.SOUTH));
        helper.setBlock(CENTER, ModBlocks.WIRE_JUNCTION.get().defaultBlockState()
                .setValue(JunctionWiringBlock.FACING, Direction.NORTH));
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 5);
        helper.startSequence()
                .thenExecuteAfter(3 * SETTLE, () -> {
                    assertLamps(helper, lamps, true);
                    helper.setBlock(generator, Blocks.AIR);
                })
                .thenExecuteFor(3 * SETTLE, () -> helper.assertBlockProperty(outlet, OutletBlock.OVERLOADED, false))
                .thenExecute(() -> {
                    helper.assertBlockProperty(outlet, OutletBlock.POWERED, false);
                    assertLamps(helper, lamps, false);
                })
                .thenSucceed();
    }

    static void outletTellsThePlayer(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        BlockPos outlet = outlet(CENTER, Direction.EAST);
        BlockPos absolute = helper.absolutePos(outlet);
        outletsWithLamps(helper, CENTER, 0);
        helper.assertValueEqual(OutletBlock.describeCircuit(NetworkTests.network(helper), absolute),
                (Component) Component.translatable(OutletBlock.NO_POWER_KEY), "message without power");
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    // A lamp in the hand is placed instead of showing the message.
                    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModBlocks.LAMP.get()));
                    helper.useBlock(outlet, player, new BlockHitResult(
                            Vec3.atCenterOf(absolute).relative(Direction.UP, 0.5), Direction.UP, absolute, false));
                    helper.assertTrue(player.getMainHandItem().isEmpty(), "the lamp should be placed");
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(OutletBlock.describeCircuit(NetworkTests.network(helper), absolute),
                            (Component) Component.translatable(OutletBlock.CIRCUIT_KEY, 100L, 10L), "message");
                    outletsWithLamps(helper, CENTER, 11);
                })
                .thenExecuteAfter(SETTLE, () -> helper.assertValueEqual(
                        OutletBlock.describeCircuit(NetworkTests.network(helper), absolute),
                        (Component) Component.translatable(OutletBlock.OVERLOADED_KEY, 100L, 110L), "message when overloaded"))
                .thenSucceed();
    }

    static void correctsAWrongState(GameTestHelper helper) {
        burningGenerator(helper, CENTER);
        List<BlockPos> lamps = outletsWithLamps(helper, CENTER, 11);
        BlockPos outlet = outlet(CENTER, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.setBlock(outlet, helper.getBlockState(outlet)
                        .setValue(OutletBlock.POWERED, true).setValue(OutletBlock.OVERLOADED, false)))
                .thenExecuteAfter(SETTLE, () -> {
                    assertOverloaded(helper, CENTER, true);
                    assertLamps(helper, lamps, false);
                })
                .thenSucceed();
    }
}
