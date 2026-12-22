package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** The logic gates. */
final class LogicGateTests {
    private static final BlockPos GATE = new BlockPos(7, 2, 7);
    /** Enough for the network, one gate and the network again to react to a change. */
    private static final int SETTLE = 2 * NetworkTests.SETTLE + LogicGateBlock.DELAY;

    private LogicGateTests() {
    }

    private static void gate(GameTestHelper helper, Block gate, BlockPos pos, Direction front) {
        helper.setBlock(pos, gate.defaultBlockState().setValue(LogicGateBlock.FACING, front));
    }

    private static void corner(GameTestHelper helper, BlockPos pos, Direction input, Direction output) {
        helper.setBlock(pos, ModBlocks.WIRE_CORNER.get().defaultBlockState()
                .setValue(CornerWiringBlock.BEND, WireBend.of(input, output)));
    }

    /** Feeds one side of a gate from above, so that nothing else next to it gets power. */
    private static void feed(GameTestHelper helper, BlockPos gate, Direction side) {
        corner(helper, gate.relative(side), Direction.UP, side.getOpposite());
        NetworkTests.source(helper, gate.relative(side).above());
    }

    private static void stopFeeding(GameTestHelper helper, BlockPos gate, Direction side) {
        helper.setBlock(gate.relative(side).above(), Blocks.AIR);
    }

    private static void assertOutput(GameTestHelper helper, BlockPos pos, boolean expected) {
        helper.assertBlockProperty(pos, LogicGateBlock.OUTPUT, expected);
        NetworkTests.assertEnergized(helper, pos, expected);
    }

    /** Tries all combinations of supply, left and right signal, with the front to each side in turn. */
    static void truthTable(GameTestHelper helper, Block gate, LogicGateBlock.Rule rule) {
        var sequence = helper.startSequence();
        for (int i = 0; i < 8; i++) {
            Direction front = Direction.from2DDataValue(i);
            boolean supply = (i & 4) != 0;
            boolean left = (i & 2) != 0;
            boolean right = (i & 1) != 0;
            boolean expected = supply && rule.output(left, right);
            sequence.thenExecute(() -> {
                gate(helper, gate, GATE, front);
                NetworkTests.wire(helper, GATE.relative(front), front);
                if (supply) {
                    feed(helper, GATE, front.getOpposite());
                }
                if (left) {
                    feed(helper, GATE, front.getCounterClockWise());
                }
                if (right) {
                    feed(helper, GATE, front.getClockWise());
                }
            }).thenExecuteAfter(SETTLE, () -> {
                assertOutput(helper, GATE, expected);
                NetworkTests.assertEnergized(helper, GATE.relative(front), expected);
                for (BlockPos pos : BlockPos.betweenClosed(GATE.offset(-1, 0, -1), GATE.offset(1, 1, 1))) {
                    helper.setBlock(pos.immutable(), Blocks.AIR);
                }
            }).thenIdle(1);
        }
        sequence.thenSucceed();
    }

    static void outputIsDelayed(GameTestHelper helper) {
        gate(helper, ModBlocks.OR_GATE.get(), GATE, Direction.NORTH);
        feed(helper, GATE, Direction.SOUTH);
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, GATE, false);
            feed(helper, GATE, Direction.WEST);
        });
        long[] inputSince = {-1};
        helper.onEachTick(() -> {
            boolean output = helper.getBlockState(GATE).getValue(LogicGateBlock.OUTPUT);
            if (inputSince[0] < 0) {
                helper.assertTrue(!output, "the output must not change before the input");
                if (NetworkTests.network(helper).isInputPowered(helper.absolutePos(GATE), Direction.WEST)) {
                    inputSince[0] = helper.getTick();
                }
            } else if (output) {
                helper.assertValueEqual(helper.getTick() - inputSince[0], (long) LogicGateBlock.DELAY, "delay");
                helper.succeed();
            }
        });
    }

    static void doesNotFlowBackwards(GameTestHelper helper) {
        // A gate with an output, and wires that lead away from its inputs and from the top and bottom.
        BlockPos on = GATE.west(4);
        gate(helper, ModBlocks.NOT_GATE.get(), on, Direction.NORTH);
        feed(helper, on, Direction.SOUTH);
        List<Direction> closed = List.of(Direction.WEST, Direction.EAST, Direction.UP, Direction.DOWN);
        closed.forEach(side -> NetworkTests.wire(helper, on.relative(side), side));
        // A gate that gets power into its front.
        BlockPos off = GATE.east(4);
        gate(helper, ModBlocks.OR_GATE.get(), off, Direction.NORTH);
        feed(helper, off, Direction.NORTH);
        List<Direction> others = List.of(Direction.WEST, Direction.EAST, Direction.SOUTH, Direction.UP, Direction.DOWN);
        others.forEach(side -> NetworkTests.wire(helper, off.relative(side), side));
        helper.runAfterDelay(SETTLE, () -> {
            assertOutput(helper, on, true);
            closed.forEach(side -> NetworkTests.assertEnergized(helper, on.relative(side), false));
            assertOutput(helper, off, false);
            others.forEach(side -> NetworkTests.assertEnergized(helper, off.relative(side), false));
            helper.succeed();
        });
    }

    /** A NOT gate that is connected to itself blinks. It runs alone because it counts evaluations. */
    static void loopBlinks(GameTestHelper helper) {
        gate(helper, ModBlocks.NOT_GATE.get(), GATE, Direction.NORTH);
        feed(helper, GATE, Direction.SOUTH);
        corner(helper, GATE.north(), Direction.SOUTH, Direction.EAST);
        corner(helper, GATE.north().east(), Direction.WEST, Direction.SOUTH);
        corner(helper, GATE.east(), Direction.NORTH, Direction.WEST);
        PowerNetwork network = NetworkTests.network(helper);
        int ticks = 200;
        int[] changes = {0};
        long[] evaluations = {0};
        boolean[] before = {false};
        helper.runAfterDelay(SETTLE, () -> {
            evaluations[0] = network.evaluationCount();
            before[0] = helper.getBlockState(GATE).getValue(LogicGateBlock.OUTPUT);
        });
        for (int i = 1; i <= ticks; i++) {
            helper.runAfterDelay(SETTLE + i, () -> {
                boolean now = helper.getBlockState(GATE).getValue(LogicGateBlock.OUTPUT);
                changes[0] += now == before[0] ? 0 : 1;
                before[0] = now;
            });
        }
        helper.runAfterDelay(SETTLE + ticks + 1, () -> {
            helper.assertValueEqual(changes[0], ticks / LogicGateBlock.DELAY, "changes of the output");
            long count = network.evaluationCount() - evaluations[0];
            helper.assertTrue(count <= ticks + 1, "evaluated " + count + " times in " + ticks + " ticks");
            // The blocks stay after the test, so stop the gate: other tests also count evaluations.
            stopFeeding(helper, GATE, Direction.SOUTH);
        });
        helper.runAfterDelay(2 * SETTLE + ticks + 1, () -> {
            assertOutput(helper, GATE, false);
            helper.succeed();
        });
    }

    /**
     * Two NOT gates that switch each other off, as in {@code docs/blocks.md}. A pulse at the free side of one of them
     * switches it off and the other one on, and that stays so when the pulse is over.
     */
    private static void latch(GameTestHelper helper, BlockPos first, BlockPos second) {
        gate(helper, ModBlocks.NOT_GATE.get(), first, Direction.NORTH);
        gate(helper, ModBlocks.NOT_GATE.get(), second, Direction.SOUTH);
        feed(helper, first, Direction.SOUTH);
        feed(helper, second, Direction.NORTH);
        NetworkTests.wire(helper, first.north(), Direction.NORTH);
        corner(helper, first.north(2), Direction.SOUTH, Direction.EAST);
        NetworkTests.row(helper, first.north(2), Direction.EAST, 2);
        NetworkTests.wire(helper, second.south(), Direction.SOUTH);
        corner(helper, second.south(2), Direction.NORTH, Direction.WEST);
        NetworkTests.row(helper, second.south(2), Direction.WEST, 2);
    }

    static void latchHoldsItsState(GameTestHelper helper) {
        BlockPos first = new BlockPos(4, 1, 8);
        BlockPos second = first.offset(3, 0, -2);
        latch(helper, first, second);
        feed(helper, second, Direction.EAST);
        int pause = 5 * SETTLE;
        helper.startSequence()
                .thenExecuteAfter(pause, () -> stopFeeding(helper, second, Direction.EAST))
                .thenExecuteAfter(pause, () -> {
                    assertOutput(helper, first, true);
                    assertOutput(helper, second, false);
                    feed(helper, first, Direction.WEST);
                })
                .thenExecuteAfter(pause, () -> stopFeeding(helper, first, Direction.WEST))
                .thenExecuteAfter(pause, () -> {
                    assertOutput(helper, first, false);
                    assertOutput(helper, second, true);
                })
                .thenSucceed();
    }

    /** Any shorter, and the first gate turns on again before the second one takes over. */
    static void latchNeedsAPulseOfThreeTicks(GameTestHelper helper) {
        BlockPos first = new BlockPos(4, 1, 8);
        BlockPos second = first.offset(3, 0, -2);
        latch(helper, first, second);
        feed(helper, second, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(5 * SETTLE, () -> stopFeeding(helper, second, Direction.EAST))
                .thenExecuteAfter(SETTLE, () -> {
                    assertOutput(helper, first, true);
                    feed(helper, first, Direction.WEST);
                })
                .thenExecuteAfter(3, () -> stopFeeding(helper, first, Direction.WEST))
                .thenIdle(SETTLE)
                .thenExecuteFor(5 * SETTLE, () -> {
                    helper.assertBlockProperty(first, LogicGateBlock.OUTPUT, false);
                    helper.assertBlockProperty(second, LogicGateBlock.OUTPUT, true);
                })
                .thenSucceed();
    }

    /** Saves a latch as a structure and places it again. The copy must hold the same state without a glitch. */
    static void keepsItsStateWhenSaved(GameTestHelper helper) {
        BlockPos first = new BlockPos(4, 1, 8);
        BlockPos second = first.offset(3, 0, -2);
        BlockPos corner = new BlockPos(1, 1, 3);
        Vec3i up = new Vec3i(0, 4, 0);
        latch(helper, first, second);
        feed(helper, second, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(5 * SETTLE, () -> stopFeeding(helper, second, Direction.EAST))
                .thenExecuteAfter(5 * SETTLE, () -> {
                    assertOutput(helper, first, true);
                    StructureTemplate saved = StructureTemplate.createFromWorld(
                            helper.getLevel(), helper.absolutePos(corner), new Vec3i(12, 3, 10), "", false, List.of());
                    BlockPos copy = helper.absolutePos(corner.offset(up));
                    saved.placeInWorld(helper.getLevel(), copy, copy, new StructurePlaceSettings(),
                            helper.getLevel().getRandom(), Block.UPDATE_CLIENTS);
                    helper.assertBlockProperty(first.offset(up), LogicGateBlock.OUTPUT, true);
                })
                .thenExecuteFor(5 * SETTLE, () -> {
                    helper.assertBlockProperty(first.offset(up), LogicGateBlock.OUTPUT, true);
                    helper.assertBlockProperty(second.offset(up), LogicGateBlock.OUTPUT, false);
                })
                .thenExecute(() -> assertOutput(helper, first.offset(up), true))
                .thenSucceed();
    }

    /** A gate that has an output although it has no supply, as after a command or if a neighbour is gone. */
    static void correctsAWrongState(GameTestHelper helper) {
        BlockState wrong = ModBlocks.AND_GATE.get().defaultBlockState().setValue(LogicGateBlock.OUTPUT, true);
        helper.setBlock(GATE, wrong);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertOutput(helper, GATE, false);
                    // The same again for a gate that is already known to the network.
                    helper.setBlock(GATE, wrong);
                })
                .thenExecuteAfter(SETTLE, () -> assertOutput(helper, GATE, false))
                .thenSucceed();
    }

    /** Ten NOT gates in a staircase, each of them feeding the side of the next one. */
    static void chainSettles(GameTestHelper helper) {
        BlockPos start = new BlockPos(3, 2, 10);
        BlockPos[] gates = new BlockPos[10];
        for (int i = 0; i < gates.length; i++) {
            Direction front = i % 2 == 0 ? Direction.EAST : Direction.NORTH;
            gates[i] = i == 0 ? start : gates[i - 1].relative(i % 2 == 0 ? Direction.NORTH : Direction.EAST);
            gate(helper, ModBlocks.NOT_GATE.get(), gates[i], front);
            feed(helper, gates[i], front.getOpposite());
        }
        int settle = SETTLE + gates.length * LogicGateBlock.DELAY;
        helper.startSequence()
                .thenExecuteAfter(settle, () -> {
                    for (int i = 0; i < gates.length; i++) {
                        assertOutput(helper, gates[i], i % 2 == 0);
                    }
                    feed(helper, start, Direction.SOUTH);
                })
                .thenExecuteAfter(settle, () -> {
                    for (int i = 0; i < gates.length; i++) {
                        assertOutput(helper, gates[i], i % 2 != 0);
                    }
                })
                .thenSucceed();
    }

    static void outputPointsWhereThePlayerLooks(GameTestHelper helper) {
        for (Direction look : Direction.Plane.HORIZONTAL) {
            BlockPos pos = new BlockPos(2 + 2 * look.get2DDataValue(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.AND_GATE.get()), pos, look);
            helper.assertBlockProperty(pos, LogicGateBlock.FACING, look);
        }
        helper.succeed();
    }
}
