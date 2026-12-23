package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PowerEvaluatorTest {
    private static final NodeDescriptor JUNCTION_FROM_WEST =
            NodeDescriptor.conductor(Face.WEST.bit(), Face.allExcept(Face.WEST));
    /** Like a closed switch: every face lets power in and out. */
    private static final NodeDescriptor OPEN_ON_ALL_SIDES = NodeDescriptor.conductor(Face.ALL, Face.ALL);

    private static void assertEnergized(Evaluation result, int from, int to) {
        for (int x = from; x <= to; x++) {
            assertTrue(result.isEnergized(at(x)), "x=" + x + " should be energized");
        }
    }

    private static void assertDead(Evaluation result, int from, int to) {
        for (int x = from; x <= to; x++) {
            assertFalse(result.isEnergized(at(x)), "x=" + x + " should be dead");
        }
    }

    @Test
    void straightLineIsEnergizedAndCountsHops() {
        Evaluation result = new TestNetwork().source(at(0)).wiresEast(1, 5).evaluate();
        for (int x = 0; x <= 5; x++) {
            assertEquals(x, result.hops(at(x)));
        }
        assertEquals(6, result.energized().size());
        assertFalse(result.isEnergized(at(6)));
        assertEquals(Evaluation.NOT_ENERGIZED, result.hops(at(6)));
    }

    @Test
    void reversedWireBlocksTheLine() {
        Evaluation result = new TestNetwork().source(at(0)).wiresEast(1, 5).wire(at(3), Face.WEST).evaluate();
        assertEnergized(result, 1, 2);
        assertDead(result, 3, 5);
    }

    @Test
    void outputsDoNotConnectToOutputsNorInputsToInputs() {
        // 1 points east, 2 points west: their outputs touch.
        Evaluation outputs = new TestNetwork().source(at(0)).wire(at(1), Face.EAST).wire(at(2), Face.WEST).evaluate();
        assertTrue(outputs.isEnergized(at(1)));
        assertFalse(outputs.isEnergized(at(2)));
        assertEquals(0, outputs.poweredInputs(at(2)));

        // Two wires side by side whose inputs touch, one of them powered from above through a second input.
        NodeDescriptor twoInputs = NodeDescriptor.conductor(Face.mask(Face.EAST, Face.UP), Face.WEST.bit());
        Evaluation inputs = new TestNetwork().source(at(0, 1, 0)).put(at(0), twoInputs).wire(at(1), Face.EAST).evaluate();
        assertTrue(inputs.isEnergized(at(0)));
        assertFalse(inputs.isEnergized(at(1)));
    }

    @Test
    void cornersRouteAroundABend() {
        TestNetwork network = new TestNetwork().source(at(0)).wire(at(1), Face.EAST)
                .put(at(2), NodeDescriptor.conductor(Face.WEST.bit(), Face.UP.bit()))
                .wire(at(2, 1, 0), Face.UP)
                .put(at(2, 2, 0), NodeDescriptor.conductor(Face.DOWN.bit(), Face.SOUTH.bit()))
                .wire(at(2, 2, 1), Face.SOUTH)
                // In front of the first corner, where a straight wire would have led.
                .wire(at(3), Face.EAST);
        Evaluation result = network.evaluate();
        assertEquals(5, result.hops(at(2, 2, 1)));
        assertFalse(result.isEnergized(at(3)));
    }

    @Test
    void junctionFansOutToFiveSides() {
        TestNetwork network = new TestNetwork().source(at(-1)).put(at(0), JUNCTION_FROM_WEST);
        for (Face face : Face.values()) {
            if (face != Face.WEST) {
                network.wire(PackedPos.offset(at(0), face), face);
            }
        }
        Evaluation result = network.evaluate();
        for (Face face : Face.values()) {
            assertTrue(result.isEnergized(PackedPos.offset(at(0), face)), face + " should be energized");
        }
    }

    @Test
    void junctionDoesNotAcceptPowerThroughItsOutputs() {
        for (Face face : Face.values()) {
            if (face == Face.WEST) {
                continue;
            }
            Evaluation result = new TestNetwork().source(PackedPos.offset(at(0), face)).put(at(0), JUNCTION_FROM_WEST).evaluate();
            assertFalse(result.isEnergized(at(0)), "fed from " + face);
        }
    }

    @Test
    void receiverReportsPoweredInputsButPassesNothingOn() {
        NodeDescriptor outlet = NodeDescriptor.receiver(Face.allExcept(Face.UP));
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), outlet).wire(at(2), Face.EAST);
        Evaluation oneSide = network.evaluate();
        assertEquals(Face.WEST.bit(), oneSide.poweredInputs(at(1)));
        assertFalse(oneSide.isEnergized(at(1)));
        assertFalse(oneSide.isEnergized(at(2)));

        network.source(at(1, 0, -1)).source(at(1, 1, 0));
        Evaluation twoSides = network.evaluate();
        assertEquals(Face.mask(Face.WEST, Face.NORTH), twoSides.poweredInputs(at(1)), "not from above, its closed side");
        assertEquals(LongSet.of(at(1)), twoSides.withPoweredInputs());
    }

    /** For each front and each side with power: which of the wires around the outlet get power. */
    @Test
    void outletPassesPowerToTheOppositeSide() {
        for (Face front : Face.values()) {
            for (Face side : Face.values()) {
                TestNetwork network = new TestNetwork().passingOutlet(at(0), front);
                for (Face face : Face.values()) {
                    network.wire(PackedPos.offset(at(0), face), face);
                }
                network.source(PackedPos.offset(at(0), side));
                int expected = side == front ? 0
                        : side == front.opposite() ? front.bit()
                        : Face.mask(front, front.opposite(), side.opposite());
                for (int range : new int[] {0, 8}) {
                    Evaluation result = network.evaluate(range);
                    int powered = 0;
                    for (Face face : Face.values()) {
                        if (face != side && result.isEnergized(PackedPos.offset(at(0), face))) {
                            powered |= face.bit();
                        }
                    }
                    assertEquals(expected, powered, "front " + front + ", power from " + side);
                    assertEquals(side == front ? 0 : side.bit(), result.poweredInputs(at(0)));
                }
            }
        }
    }

    @Test
    void outletsInARowPassPowerOn() {
        TestNetwork network = new TestNetwork();
        for (int x = 1; x <= 5; x++) {
            network.passingOutlet(at(x), Face.NORTH);
        }
        assertEquals(Evaluation.EMPTY, network.evaluate(), "outlets do not feed each other");
        network.source(at(0));
        assertEquals(5, network.evaluate().hops(at(5)));
        // The first one out of range has power, but passes nothing on.
        Evaluation limited = network.evaluate(3);
        assertEnergized(limited, 1, 3);
        assertDead(limited, 4, 5);
        assertEquals(Face.WEST.bit(), limited.poweredInputs(at(4)));
        assertEquals(0, limited.poweredInputs(at(5)));
    }

    @Test
    void outletCountsHopsForEachOutput() {
        // Far away from the source in the west, but close to the one above.
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 4).passingOutlet(at(5), Face.NORTH)
                .wiresEast(6, 12).source(at(5, 1, 0)).wire(at(5, -1, 0), Face.DOWN);
        for (int range : new int[] {0, 8}) {
            Evaluation result = network.evaluate(range);
            assertEquals(1, result.hops(at(5)));
            assertEquals(2, result.hops(at(5, -1, 0)));
            assertEquals(6, result.hops(at(6)));
        }
        assertDead(network.evaluate(8), 9, 12);
    }

    @Test
    void outletLeadsToABooster() {
        TestNetwork network = new TestNetwork().source(at(0)).passingOutlet(at(1), Face.NORTH).wire(at(2), Face.EAST)
                .booster(at(3), Face.EAST).wire(at(4), Face.EAST).source(at(1, 1, 0));
        for (int range : new int[] {0, 8}) {
            assertEquals(1, network.evaluate(range).hops(at(4)));
        }
    }

    @Test
    void nodesThatFeedEachOtherStillNeedASource() {
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), OPEN_ON_ALL_SIDES).put(at(2), OPEN_ON_ALL_SIDES);
        assertEnergized(network.evaluate(), 1, 2);
        assertDead(network.remove(at(0)).evaluate(), 1, 2);
    }

    @Test
    void loopIsDeadWithoutAnEmitter() {
        // A square of corners, fed from outside through a node with two inputs.
        TestNetwork network = new TestNetwork().source(at(-1))
                .put(at(0), NodeDescriptor.conductor(Face.mask(Face.WEST, Face.SOUTH), Face.EAST.bit()))
                .put(at(1), NodeDescriptor.conductor(Face.WEST.bit(), Face.SOUTH.bit()))
                .put(at(1, 0, 1), NodeDescriptor.conductor(Face.NORTH.bit(), Face.WEST.bit()))
                .put(at(0, 0, 1), NodeDescriptor.conductor(Face.EAST.bit(), Face.NORTH.bit()));
        Evaluation powered = network.evaluate();
        assertEquals(4, powered.hops(at(0, 0, 1)));
        assertEquals(1, powered.hops(at(0)), "the way around the loop is longer");
        assertEquals(Evaluation.EMPTY, network.remove(at(-1)).evaluate());
    }

    @Test
    void emitterInsideALoopIsNotChangedByThePowerItReceives() {
        // The loop starts and ends at 0, which emits power to the east and has an input to the south.
        TestNetwork network = new TestNetwork()
                .put(at(0), new NodeDescriptor(Face.SOUTH.bit(), Face.EAST.bit(), true, false, false))
                .put(at(1), NodeDescriptor.conductor(Face.WEST.bit(), Face.SOUTH.bit()))
                .put(at(1, 0, 1), NodeDescriptor.conductor(Face.NORTH.bit(), Face.WEST.bit()))
                .put(at(0, 0, 1), NodeDescriptor.conductor(Face.EAST.bit(), Face.NORTH.bit()));
        Evaluation powered = network.evaluate();
        assertEquals(0, powered.hops(at(0)));
        assertEquals(3, powered.hops(at(0, 0, 1)));
        assertEquals(Face.SOUTH.bit(), powered.poweredInputs(at(0)));

        network.put(at(0), new NodeDescriptor(Face.SOUTH.bit(), Face.EAST.bit(), false, true, false));
        assertEquals(Evaluation.EMPTY, network.evaluate());
    }

    @Test
    void severalEmittersAddUp() {
        NodeDescriptor merge = NodeDescriptor.conductor(Face.mask(Face.WEST, Face.NORTH), Face.EAST.bit());
        TestNetwork network = new TestNetwork().source(at(0)).source(at(1, 0, -1)).put(at(1), merge).wiresEast(2, 4);
        assertEnergized(network.evaluate(), 1, 4);
        assertEnergized(network.remove(at(0)).evaluate(), 1, 4);
        assertDead(network.remove(at(1, 0, -1)).evaluate(), 1, 4);

        network.source(at(0));
        assertEnergized(network.evaluate(), 1, 4);
    }

    @Test
    void emittersThatCannotEmitHaveNoEffect() {
        Evaluation noOutputs = new TestNetwork().put(at(0), NodeDescriptor.emitter(0)).wiresEast(1, 2).evaluate();
        assertDead(noOutputs, 1, 2);

        TestNetwork network = new TestNetwork().wiresEast(1, 2);
        LongList wrongPositions = LongList.of(at(0), at(1), at(9));
        assertEquals(Evaluation.EMPTY, PowerEvaluator.evaluate(network, wrongPositions, 0));
    }

    @Test
    void notLoadedGapCutsTheLineAndIsReported() {
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 5).unload(at(3));
        Evaluation result = network.evaluate();
        assertEnergized(result, 1, 2);
        assertDead(result, 3, 5);
        assertTrue(result.unloadedFrontier().contains(at(3)));
        assertEquals(1, result.unloadedFrontier().size());
    }

    @Test
    void emitterInAnUnloadedPositionIsIgnored() {
        assertEquals(Evaluation.EMPTY, new TestNetwork().source(at(0)).wiresEast(1, 5).unload(at(0)).evaluate());
    }

    @Test
    void unlimitedRangeReachesAnyDistance() {
        Evaluation result = new TestNetwork().source(at(0)).wiresEast(1, 1000).evaluate();
        assertEnergized(result, 1, 1000);
        assertEquals(1000, result.hops(at(1000)));
    }

    @Test
    void rangeLimitsTheLine() {
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 20);
        Evaluation result = network.evaluate(8);
        assertEnergized(result, 1, 8);
        assertDead(result, 9, 20);
        assertEquals(Face.WEST.bit(), result.poweredInputs(at(9)), "power still arrives at the first wire out of range");
        assertThrows(IllegalArgumentException.class, () -> network.evaluate(-1));
    }

    @Test
    void receiverAtTheEndOfTheRangeIsPowered() {
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 8).put(at(9), NodeDescriptor.receiver(Face.ALL));
        assertEquals(Face.WEST.bit(), network.evaluate(8).poweredInputs(at(9)));
        assertEquals(0, network.evaluate(7).poweredInputs(at(9)));
    }

    @Test
    void boosterRestartsTheCount() {
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 30).booster(at(9), Face.EAST);
        for (int range : new int[] {8, 0}) {
            Evaluation result = network.evaluate(range);
            assertEquals(8, result.hops(at(8)));
            assertEquals(0, result.hops(at(9)));
            assertEquals(8, result.hops(at(17)));
            assertEquals(range == 0, result.isEnergized(at(18)));
        }
        assertDead(network.booster(at(10), Face.EAST).wire(at(9), Face.EAST).evaluate(8), 9, 30);
    }

    @Test
    void longerPathThroughABoosterBeatsAShortPathThatIsOutOfRange() {
        // Two ways to x=6: straight along the axis (6 hops), or one row to the south through a booster.
        NodeDescriptor merge = NodeDescriptor.conductor(Face.mask(Face.WEST, Face.SOUTH), Face.EAST.bit());
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 9).put(at(6), merge)
                .put(at(0, 0, 1), NodeDescriptor.conductor(Face.NORTH.bit(), Face.EAST.bit()))
                .put(at(6, 0, 1), NodeDescriptor.conductor(Face.WEST.bit(), Face.NORTH.bit()));
        for (int x = 1; x <= 5; x++) {
            network.wire(at(x, 0, 1), Face.EAST);
        }
        assertDead(network.evaluate(5), 6, 9);

        network.booster(at(4, 0, 1), Face.EAST);
        Evaluation limited = network.evaluate(5);
        assertEquals(3, limited.hops(at(6)));
        assertEnergized(limited, 6, 8);
        assertDead(limited, 9, 9);
        // With enough range for the short path, the count still comes from the booster.
        assertEquals(3, network.evaluate(20).hops(at(6)));
        assertEquals(3, network.evaluate(0).hops(at(6)));
    }

    @Test
    void loopWithABoosterIsDeadWithoutAnEmitter() {
        TestNetwork network = new TestNetwork()
                .put(at(0), NodeDescriptor.booster(Face.SOUTH.bit(), Face.EAST.bit()))
                .put(at(1), NodeDescriptor.conductor(Face.WEST.bit(), Face.SOUTH.bit()))
                .put(at(1, 0, 1), NodeDescriptor.conductor(Face.NORTH.bit(), Face.WEST.bit()))
                .put(at(0, 0, 1), NodeDescriptor.conductor(Face.EAST.bit(), Face.NORTH.bit()));
        assertEquals(Evaluation.EMPTY, network.evaluate());
        assertEquals(Evaluation.EMPTY, network.evaluate(8));
    }

    @Test
    void boosterCannotRescueItsOwnSupply() {
        // Node 4 is one hop out of range. It feeds the booster at 5, whose output leads back into node 4.
        NodeDescriptor twoInputs = NodeDescriptor.conductor(Face.mask(Face.WEST, Face.SOUTH), Face.EAST.bit());
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 3).put(at(4), twoInputs)
                .put(at(5), NodeDescriptor.booster(Face.WEST.bit(), Face.SOUTH.bit()))
                .put(at(5, 0, 1), NodeDescriptor.conductor(Face.NORTH.bit(), Face.WEST.bit()))
                .put(at(4, 0, 1), NodeDescriptor.conductor(Face.EAST.bit(), Face.NORTH.bit()));
        assertDead(network.evaluate(3), 4, 5);
        assertEnergized(network.evaluate(4), 4, 5);
    }

    @Test
    void resultDoesNotDependOnTheOrderOfPlacement() {
        Random random = new Random(42);
        TestNetwork network = new TestNetwork();
        List<Long> emitters = new ArrayList<>();
        List<Long> positions = new ArrayList<>();
        for (int x = 0; x < 12; x++) {
            for (int y = 0; y < 12; y++) {
                for (int z = 0; z < 12; z++) {
                    int kind = random.nextInt(20);
                    long pos = at(x, y, z);
                    positions.add(pos);
                    if (kind == 0) {
                        network.source(pos);
                        emitters.add(pos);
                    } else if (kind < 8) {
                        network.passingOutlet(pos, Face.byIndex(random.nextInt(Face.COUNT)));
                    } else {
                        int inputs = random.nextInt(Face.ALL + 1);
                        int outputs = random.nextInt(Face.ALL + 1);
                        network.put(pos, new NodeDescriptor(inputs, outputs, false, true, kind == 8));
                    }
                }
            }
        }
        for (int range : new int[] {0, 1, 4}) {
            Evaluation expected = network.evaluate(range);
            assertEquals(ReferenceEvaluator.hops(network, emitters, range), new HashMap<>(hopsOf(expected)));
            for (int i = 0; i < 5; i++) {
                Collections.shuffle(positions, random);
                TestNetwork rebuilt = new TestNetwork();
                positions.forEach(pos -> rebuilt.put(pos, network.node(pos)));
                Collections.shuffle(emitters, random);
                long[] shuffled = emitters.stream().mapToLong(Long::longValue).toArray();
                assertEquals(expected, PowerEvaluator.evaluate(rebuilt, LongList.of(shuffled), range));

                // Circuits do not change what has power.
                Evaluation withLoads = PowerEvaluator.evaluate(rebuilt, LongList.of(shuffled), range, rebuilt);
                assertEquals(hopsOf(expected), hopsOf(withLoads));
                assertEquals(expected.withPoweredInputs(), withLoads.withPoweredInputs());
                expected.withPoweredInputs().forEach(pos -> assertEquals(expected.poweredInputs(pos), withLoads.poweredInputs(pos)));
            }
        }
    }

    private static Map<Long, Integer> hopsOf(Evaluation result) {
        Map<Long, Integer> hops = new HashMap<>();
        result.energized().forEach(pos -> hops.put(pos, result.hops(pos)));
        return hops;
    }

    @Test
    void longLineIsFast() {
        TestNetwork network = new TestNetwork().source(at(0)).wiresEast(1, 50_000);
        assertFast("line of 50,000 wires", network, 50_001);
    }

    @Test
    void denseGridIsFast() {
        TestNetwork network = new TestNetwork();
        for (int x = 0; x < 37; x++) {
            for (int y = 0; y < 37; y++) {
                for (int z = 0; z < 37; z++) {
                    network.put(at(x, y, z), OPEN_ON_ALL_SIDES);
                }
            }
        }
        network.source(at(18, 18, 18));
        assertFast("grid of 37 x 37 x 37 nodes", network, 37 * 37 * 37);
    }

    @Test
    void gridFedByAChainOfBoostersIsFast() {
        TestNetwork network = new TestNetwork();
        for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    network.put(at(x, y, z), OPEN_ON_ALL_SIDES);
                }
            }
            // Next to the grid: boosters and junctions in turns, all the way along.
            if (x % 2 == 0) {
                network.booster(at(x, 0, -1), Face.EAST);
            } else {
                network.put(at(x, 0, -1), JUNCTION_FROM_WEST);
            }
        }
        network.source(at(-1, 0, -1));
        assertFast("grid beside a chain of boosters", network, 200 * 16 * 16 + 200 + 1);

        // The same grid with the boosters inside it, each of them feeding five sides.
        for (int x = 0; x < 200; x++) {
            network.remove(at(x, 0, -1)).put(at(x, 8, 8), NodeDescriptor.booster(Face.WEST.bit(), Face.allExcept(Face.WEST)));
        }
        network.remove(at(-1, 0, -1)).source(at(-1, 8, 8));
        assertFast("grid with a chain of boosters inside", network, 200 * 16 * 16 + 1);
    }

    private static void assertFast(String name, TestNetwork network, int expectedNodes) {
        assertFast(name, network, expectedNodes, null);
        assertFast(name + " with circuits", network, expectedNodes, network);
    }

    private static void assertFast(String name, TestNetwork network, int expectedNodes, LoadLookup loads) {
        for (int range : new int[] {0, 64}) {
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 10; i++) {
                long start = System.nanoTime();
                Evaluation result = network.evaluate(range, loads);
                best = Math.min(best, System.nanoTime() - start);
                if (range == 0) {
                    assertEquals(expectedNodes, result.energized().size());
                }
            }
            System.out.printf("%s, range %d: %.1f ms%n", name, range, best / 1e6);
            assertTrue(best < 2_000_000_000L, name + " took " + best / 1_000_000 + " ms");
        }
    }
}
