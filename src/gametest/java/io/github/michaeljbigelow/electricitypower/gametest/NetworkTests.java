package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;

/** The power network in a real world. The rules themselves are covered by the unit tests of the network model. */
final class NetworkTests {
    /** A change is worked out at the end of the next tick after the test made it. */
    static final int SETTLE = 2;
    private static final BlockPos START = new BlockPos(1, 2, 8);

    private NetworkTests() {
    }

    static PowerNetwork network(GameTestHelper helper) {
        return PowerNetwork.get(helper.getLevel());
    }

    static void wire(GameTestHelper helper, BlockPos pos, Direction output) {
        helper.setBlock(pos, ModBlocks.WIRE.get().defaultBlockState().setValue(StraightWiringBlock.FACING, output));
    }

    /** Places {@code count} wires behind {@code start} that carry power away from it. */
    static void row(GameTestHelper helper, BlockPos start, Direction direction, int count) {
        for (int i = 1; i <= count; i++) {
            wire(helper, start.relative(direction, i), direction);
        }
    }

    static void source(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.CREATIVE_POWER_SOURCE.get());
    }

    static void assertEnergized(GameTestHelper helper, BlockPos pos, boolean expected) {
        helper.assertTrue(network(helper).isEnergized(helper.absolutePos(pos)) == expected,
                pos.toShortString() + " should " + (expected ? "" : "not ") + "be energized");
    }

    /** Checks the wires number {@code from} to {@code to} of a row. */
    static void assertRow(GameTestHelper helper, BlockPos start, Direction direction, int from, int to, boolean expected) {
        for (int i = from; i <= to; i++) {
            assertEnergized(helper, start.relative(direction, i), expected);
        }
    }

    private static void assertCalls(GameTestHelper helper, BlockPos pos, List<Set<Direction>> expected) {
        helper.assertValueEqual(TestListenerBlock.calls(helper.absolutePos(pos)), expected, "calls to the listener");
    }

    static void rowIsEnergized(GameTestHelper helper) {
        source(helper, START);
        row(helper, START, Direction.EAST, 5);
        helper.runAfterDelay(SETTLE, () -> {
            assertRow(helper, START, Direction.EAST, 1, 5, true);
            helper.assertValueEqual(network(helper).hops(helper.absolutePos(START.east(5))), 5, "hops");
            helper.succeed();
        });
    }

    /** The way a wire was placed makes no difference, but it has to lie in the direction of the row. */
    static void wiresWorkBothWays(GameTestHelper helper) {
        source(helper, START);
        row(helper, START, Direction.EAST, 5);
        wire(helper, START.east(3), Direction.WEST);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 5, true);
                    wire(helper, START.east(3), Direction.NORTH);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 2, true);
                    assertRow(helper, START, Direction.EAST, 3, 5, false);
                })
                .thenSucceed();
    }

    static void brokenWire(GameTestHelper helper) {
        source(helper, START);
        row(helper, START, Direction.EAST, 5);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> assertRow(helper, START, Direction.EAST, 1, 5, true))
                .thenExecute(() -> helper.destroyBlock(START.east(3)))
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 2, true);
                    assertRow(helper, START, Direction.EAST, 3, 5, false);
                    wire(helper, START.east(3), Direction.EAST);
                })
                .thenExecuteAfter(SETTLE, () -> assertRow(helper, START, Direction.EAST, 1, 5, true))
                .thenSucceed();
    }

    static void removedSource(GameTestHelper helper) {
        source(helper, START);
        row(helper, START, Direction.EAST, 5);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> assertRow(helper, START, Direction.EAST, 0, 5, true))
                .thenExecute(() -> helper.destroyBlock(START))
                .thenExecuteAfter(SETTLE, () -> assertRow(helper, START, Direction.EAST, 0, 5, false))
                .thenSucceed();
    }

    /** One source at each end. All wires point east, so only the western source can feed them. */
    static void twoSources(GameTestHelper helper) {
        BlockPos east = START.east(6);
        // A second row that both sources can reach: it starts at each of them and carries on after the eastern one.
        source(helper, START);
        source(helper, east);
        row(helper, START, Direction.EAST, 5);
        row(helper, east, Direction.EAST, 3);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 5, true);
                    assertRow(helper, east, Direction.EAST, 1, 3, true);
                    // Now only a wire is between the two halves, and the western source feeds both.
                    wire(helper, east, Direction.EAST);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 9, true);
                    source(helper, east);
                    helper.setBlock(START, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    // Only the eastern source is left, and it feeds both rows.
                    assertRow(helper, START, Direction.EAST, 1, 5, true);
                    assertRow(helper, east, Direction.EAST, 0, 3, true);
                    helper.setBlock(east, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertRow(helper, START, Direction.EAST, 0, 9, false))
                .thenSucceed();
    }

    static void verticalWires(GameTestHelper helper) {
        BlockPos middle = new BlockPos(8, 4, 8);
        source(helper, middle);
        row(helper, middle, Direction.UP, 3);
        row(helper, middle, Direction.DOWN, 3);
        helper.runAfterDelay(SETTLE, () -> {
            assertRow(helper, middle, Direction.UP, 1, 3, true);
            assertRow(helper, middle, Direction.DOWN, 1, 3, true);
            helper.succeed();
        });
    }

    /** The other ways a wire can disappear: a command, a piston and an explosion. */
    static void commandsAndExplosions(GameTestHelper helper) {
        BlockPos middle = new BlockPos(8, 3, 8);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            row(helper, middle, direction, 5);
        }
        source(helper, middle);
        BlockPos cut = middle.north(3);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (Direction direction : Direction.Plane.HORIZONTAL) {
                        assertRow(helper, middle, direction, 1, 5, true);
                    }
                    BlockPos pos = helper.absolutePos(cut);
                    helper.getLevel().getServer().getCommands().performPrefixedCommand(
                            helper.getLevel().getServer().createCommandSourceStack(),
                            "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " minecraft:stone");
                    helper.assertBlockPresent(Blocks.STONE, cut);

                    helper.setBlock(middle.east(4).north(), Blocks.PISTON.defaultBlockState()
                            .setValue(DirectionalBlock.FACING, Direction.SOUTH));
                    helper.setBlock(middle.east(4).north().above(), Blocks.REDSTONE_BLOCK);

                    BlockPos target = helper.absolutePos(middle.west(4));
                    helper.getLevel().explode(null, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, 1.0F,
                            Level.ExplosionInteraction.TNT);
                    helper.assertBlockPresent(Blocks.AIR, middle.west(4));
                })
                .thenExecuteAfter(10, () -> {
                    assertRow(helper, middle, Direction.NORTH, 1, 2, true);
                    assertRow(helper, middle, Direction.NORTH, 3, 5, false);
                    helper.assertBlockPresent(ModBlocks.WIRE.get(), middle.east(4).south());
                    assertRow(helper, middle, Direction.EAST, 1, 3, true);
                    assertRow(helper, middle, Direction.EAST, 4, 5, false);
                    assertEnergized(helper, middle.west(), true);
                    assertRow(helper, middle, Direction.WEST, 4, 5, false);
                    assertRow(helper, middle, Direction.SOUTH, 1, 5, true);
                })
                .thenSucceed();
    }

    /** Structure blocks replace blocks without the usual notifications. */
    static void quietRemoval(GameTestHelper helper) {
        BlockPos listener = START.east(5);
        BlockPos replaced = START.east(3);
        source(helper, START);
        row(helper, START, Direction.EAST, 4);
        helper.setBlock(listener, TestListenerBlock.get());
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(listener, TestListenerBlock.POWERED, true);
                    helper.getLevel().setBlock(helper.absolutePos(replaced), Blocks.STONE.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                })
                .thenExecuteAfter(5, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 2, true);
                    assertRow(helper, START, Direction.EAST, 3, 4, false);
                    helper.assertBlockProperty(listener, TestListenerBlock.POWERED, false);
                    wire(helper, replaced, Direction.EAST);
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockProperty(listener, TestListenerBlock.POWERED, true);
                    // The last wire, which only the listener is behind.
                    helper.getLevel().setBlock(helper.absolutePos(listener.west()), Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                })
                .thenExecuteAfter(5, () -> helper.assertBlockProperty(listener, TestListenerBlock.POWERED, false))
                .thenSucceed();
    }

    static void listenerIsToldOncePerChange(GameTestHelper helper) {
        BlockPos listener = START.east(3);
        BlockPos secondSource = listener.north();
        Set<Direction> none = EnumSet.noneOf(Direction.class);
        Set<Direction> west = EnumSet.of(Direction.WEST);
        Set<Direction> both = EnumSet.of(Direction.WEST, Direction.NORTH);
        helper.setBlock(listener, TestListenerBlock.get());
        helper.startSequence()
                .thenExecuteAfter(10, () -> {
                    assertCalls(helper, listener, List.of(none));
                    row(helper, START, Direction.EAST, 2);
                })
                .thenExecuteAfter(10, () -> {
                    assertCalls(helper, listener, List.of(none));
                    source(helper, START);
                })
                .thenExecuteAfter(10, () -> {
                    assertCalls(helper, listener, List.of(none, west));
                    source(helper, secondSource);
                })
                .thenExecuteAfter(10, () -> {
                    assertCalls(helper, listener, List.of(none, west, both));
                    helper.setBlock(START, Blocks.AIR);
                    helper.setBlock(secondSource, Blocks.AIR);
                })
                .thenExecuteAfter(10, () -> assertCalls(helper, listener, List.of(none, west, both, none)))
                .thenSucceed();
    }

    /** A listener turns itself on in reaction to power. What follows from that is worked out one tick later. */
    static void listenerChangesItsBlock(GameTestHelper helper) {
        BlockPos listener = START.east();
        helper.setBlock(listener, TestListenerBlock.get());
        row(helper, listener, Direction.EAST, 2);
        helper.startSequence()
                .thenExecuteAfter(10, () -> source(helper, START))
                .thenExecuteAfter(1, () -> {
                    helper.assertBlockProperty(listener, TestListenerBlock.POWERED, true);
                    assertRow(helper, listener, Direction.EAST, 0, 2, false);
                })
                .thenExecuteAfter(1, () -> assertRow(helper, listener, Direction.EAST, 0, 2, true))
                .thenExecute(() -> helper.setBlock(START, Blocks.AIR))
                .thenExecuteAfter(1, () -> {
                    helper.assertBlockProperty(listener, TestListenerBlock.POWERED, false);
                    assertRow(helper, listener, Direction.EAST, 0, 2, true);
                })
                .thenExecuteAfter(1, () -> assertRow(helper, listener, Direction.EAST, 0, 2, false))
                .thenSucceed();
    }

    static void idleTicksCostNothing(GameTestHelper helper) {
        long[] count = new long[1];
        long[] quietSince = new long[1];
        helper.startSequence()
                // The chunks of tests that ran before are still being unloaded, which may change the network.
                .thenWaitUntil(() -> {
                    if (network(helper).evaluationCount() != count[0]) {
                        count[0] = network(helper).evaluationCount();
                        quietSince[0] = helper.getTick();
                    }
                    helper.assertTrue(helper.getTick() - quietSince[0] >= 40, "the network is still changing");
                })
                .thenExecute(() -> {
                    source(helper, START);
                    row(helper, START, Direction.EAST, 5);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRow(helper, START, Direction.EAST, 1, 5, true);
                    helper.assertValueEqual(network(helper).evaluationCount(), count[0] + 1, "evaluations for six blocks");
                })
                .thenExecuteAfter(40, () ->
                        helper.assertValueEqual(network(helper).evaluationCount(), count[0] + 1, "evaluations when idle"))
                .thenSucceed();
    }

    /**
     * A row across several chunks far away from the tests, which only {@code /forceload} keeps loaded. The chunks with
     * the source are given up, and used again as soon as the other end is dead, or {@code pause} ticks after that.
     */
    static void sourceChunkUnloads(GameTestHelper helper, int pause) {
        RangeTests.setRange(helper, 0);
        ServerLevel level = helper.getLevel();
        int distance = 8;
        ChunkPos first = ChunkPos.containing(helper.absolutePos(BlockPos.ZERO).offset(3000 + 2 * pause, 0, 3000));
        BlockPos source = first.getMiddleBlockPosition(100);
        BlockPos end = source.east(16 * distance);
        BooleanConsumer forceSourceEnd = forced -> {
            // A forced chunk keeps the chunks next to it loaded too, so give up some more than the one with the source.
            for (int i = 0; i < 5; i++) {
                level.setChunkForced(first.x() + i, first.z(), forced);
            }
        };
        forceSourceEnd.accept(true);
        for (int i = 5; i <= distance; i++) {
            level.setChunkForced(first.x() + i, first.z(), true);
        }
        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (int i = 0; i <= distance; i++) {
                        helper.assertTrue(level.getChunkSource().getChunkNow(first.x() + i, first.z()) != null, "still loading");
                    }
                })
                .thenExecute(() -> {
                    level.setBlockAndUpdate(source, ModBlocks.CREATIVE_POWER_SOURCE.get().defaultBlockState());
                    for (BlockPos pos : BlockPos.betweenClosed(source.east(), end)) {
                        level.setBlockAndUpdate(pos, ModBlocks.WIRE.get().defaultBlockState()
                                .setValue(StraightWiringBlock.FACING, Direction.EAST));
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(network(helper).isEnergized(end), "far end should have power"))
                .thenExecute(() -> forceSourceEnd.accept(false))
                .thenWaitUntil(() -> helper.assertTrue(!network(helper).isEnergized(end), "far end should be dead"))
                // The chunks do not all go in the same tick.
                .thenWaitUntil(() -> helper.assertTrue(
                        level.getChunkSource().getChunkNow(first.x(), first.z()) == null, "source should be unloaded"))
                .thenExecuteAfter(pause, () -> {
                    helper.assertTrue(level.getChunkSource().getChunkNow(first.x(), first.z()) == null,
                            "the network must not load chunks");
                    forceSourceEnd.accept(true);
                })
                .thenWaitUntil(() -> helper.assertTrue(network(helper).isEnergized(end), "far end should have power again"))
                .thenExecute(() -> {
                    for (int i = 0; i <= distance; i++) {
                        level.setChunkForced(first.x() + i, first.z(), false);
                    }
                })
                .thenSucceed();
    }
}
