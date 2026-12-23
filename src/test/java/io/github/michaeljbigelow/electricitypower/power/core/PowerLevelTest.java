package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Dimmed power. */
class PowerLevelTest {
    private static final int HALF = PowerLevel.FULL / 2;

    private static NodeDescriptor dimmer(int percent) {
        return NodeDescriptor.dimmer(Face.ALL, percent);
    }

    private static NodeDescriptor junction() {
        return NodeDescriptor.conductor(Face.ALL, Face.ALL);
    }

    @Test
    void dimmerLowersThePowerBehindIt() {
        Evaluation result = new TestNetwork().source(at(0), 100).wire(at(1), Face.EAST).put(at(2), dimmer(50))
                .wire(at(3), Face.EAST).outlet(at(4), 10).evaluateWithLoads();
        assertEquals(PowerLevel.FULL, result.level(at(1)));
        assertEquals(PowerLevel.FULL, result.level(at(2)));
        assertEquals(HALF, result.level(at(3)));
        assertEquals(HALF, result.level(at(4)));
        assertEquals(new Circuit(100, 5, true), result.circuit(at(4)));
        assertEquals(result.circuit(at(1)), result.circuit(at(4)), "both sides are one circuit");
        assertEquals(0, result.level(at(9)), "nothing arrives here");
    }

    @Test
    void dimmersInARowMultiply() {
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), dimmer(50)).put(at(2), dimmer(50)).outlet(at(3));
        assertEquals(PowerLevel.FULL / 4, network.evaluate().level(at(3)));
        network.put(at(3), dimmer(10)).put(at(4), dimmer(10)).put(at(5), dimmer(10)).put(at(6), dimmer(10)).outlet(at(7));
        Evaluation weak = network.evaluate();
        assertEquals(1, weak.level(at(7)), "power that arrives is never 0");
        assertEquals(1, PowerLevel.steps(weak.level(at(7))));
    }

    @Test
    void strongestWayCounts() {
        // One way leads through the dimmer, and a longer one around it.
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), junction()).put(at(2), dimmer(20)).put(at(3), junction())
                .put(at(1, 1, 0), junction()).put(at(3, 1, 0), junction()).outlet(at(4));
        assertEquals(PowerLevel.FULL / 5, network.evaluate().level(at(4)));
        network.put(at(2, 1, 0), junction());
        assertEquals(PowerLevel.FULL, network.evaluate().level(at(4)));
    }

    @Test
    void dimmerDoesNotDimItsOwnSupply() {
        Evaluation result = new TestNetwork().source(at(0)).put(at(1), junction()).put(at(2), dimmer(30))
                .outlet(at(1, 1, 0)).outlet(at(2, 1, 0)).evaluate();
        assertEquals(PowerLevel.FULL, result.level(at(1, 1, 0)));
        assertEquals(PowerLevel.FULL * 3 / 10, result.level(at(2, 1, 0)));
    }

    @Test
    void sourcesOnBothSides() {
        Evaluation result = new TestNetwork().source(at(0)).put(at(1), junction()).put(at(2), dimmer(30)).put(at(3), junction())
                .source(at(4)).outlet(at(1, 1, 0)).outlet(at(3, 1, 0)).evaluate();
        assertEquals(PowerLevel.FULL, result.level(at(1, 1, 0)));
        assertEquals(PowerLevel.FULL, result.level(at(3, 1, 0)));
    }

    @Test
    void outletPassesTheLevelOnSeparatelyForEachOutput() {
        // Half of the power arrives in the west, and all of it at the back in the south.
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), dimmer(50)).passingOutlet(at(2), Face.NORTH)
                .outlet(at(3)).outlet(at(2, 0, -1));
        assertEquals(HALF, network.evaluate().level(at(3)));
        assertEquals(HALF, network.evaluate().level(at(2, 0, -1)));
        network.source(at(2, 0, 1));
        Evaluation both = network.evaluate();
        assertEquals(PowerLevel.FULL, both.level(at(2)));
        assertEquals(HALF, both.level(at(3)), "power from the back only goes to the front");
        assertEquals(PowerLevel.FULL, both.level(at(2, 0, -1)));
    }

    @Test
    void relayPassesOnTheLevelOfItsSupply() {
        // The supply is in the west. A signal with full power comes from above.
        TestNetwork network = new TestNetwork().source(at(0)).put(at(1), dimmer(50))
                .put(at(2), NodeDescriptor.relay(Face.mask(Face.WEST, Face.UP), Face.WEST.bit(), Face.EAST.bit()))
                .source(at(2, 1, 0)).outlet(at(3), 10);
        assertEquals(HALF, network.evaluate().level(at(3)));
        network.remove(at(0));
        assertEquals(PowerLevel.FULL, network.evaluate().level(at(3)), "without a supply, it is about to turn off");
    }

    @Test
    void applianceAtTwoOutletsUsesTheBiggerPart() {
        long lamp = at(2, 5, 0);
        TestNetwork network = new TestNetwork().source(at(0), 100).put(at(1), dimmer(50)).outlet(at(2)).outlet(at(-1))
                .appliance(at(2), lamp, 10).appliance(at(-1), lamp, 10);
        assertEquals(new Circuit(100, 10, true), network.evaluateWithLoads().circuit(at(0)));
    }

    @Test
    void meterShowsTheDimmedLoad() {
        TestNetwork network = new TestNetwork().source(at(0), 100).wire(at(1), Face.EAST).put(at(2), dimmer(30))
                .outlet(at(3), 10);
        assertEquals(3, network.evaluateFlows(at(1)).flow(at(1)));
    }

    @Test
    void stepsAndWattsAreRoundedUp() {
        assertEquals(10, PowerLevel.steps(PowerLevel.FULL));
        assertEquals(5, PowerLevel.steps(HALF));
        assertEquals(3, PowerLevel.steps(HALF / 2));
        assertEquals(1, PowerLevel.steps(1));
        assertEquals(0, PowerLevel.steps(0));
        assertEquals(3, PowerLevel.scale(10, HALF / 2));
        assertEquals(0, PowerLevel.scale(0, HALF));
    }

    @Test
    void onlyConductingNodesCanDim() {
        assertThrows(IllegalArgumentException.class, () -> dimmer(0));
        assertThrows(IllegalArgumentException.class, () -> dimmer(101));
        assertThrows(IllegalArgumentException.class, () -> new NodeDescriptor(0, Face.ALL, true, false, false, 0, null, 50));
    }

    /** Compares with a simple version that applies the rules over and over until nothing changes. */
    @Test
    void agreesWithTheReference() {
        Random random = new Random(7);
        for (int round = 0; round < 40; round++) {
            TestNetwork network = new TestNetwork();
            List<Long> positions = new ArrayList<>();
            List<Long> emitters = new ArrayList<>();
            for (int i = 0; i < 6 * 6 * 6; i++) {
                long pos = at(i % 6, i / 6 % 6, i / 36);
                positions.add(pos);
                int kind = random.nextInt(24);
                if (kind == 0) {
                    network.source(pos);
                    emitters.add(pos);
                } else if (kind < 6) {
                    network.passingOutlet(pos, Face.byIndex(random.nextInt(Face.COUNT)));
                } else if (kind < 12) {
                    network.put(pos, NodeDescriptor.dimmer(random.nextInt(Face.ALL + 1), 10 * (1 + random.nextInt(10))));
                } else {
                    network.put(pos, new NodeDescriptor(random.nextInt(Face.ALL + 1), random.nextInt(Face.ALL + 1), false,
                            kind != 12, kind == 13));
                }
            }
            for (int range : new int[] {0, 2, 5}) {
                Evaluation result = PowerEvaluator.evaluate(network, LongList.of(
                        emitters.stream().mapToLong(Long::longValue).toArray()), range);
                Map<Long, Integer> expected = referenceLevels(network, emitters, result, range);
                positions.forEach(pos -> assertEquals(expected.getOrDefault(pos, 0), result.level(pos), "at " + pos));
            }
        }
    }

    private static Map<Long, Integer> referenceLevels(TestNetwork network, List<Long> emitters, Evaluation result, int range) {
        Map<Long, Integer> arriving = new HashMap<>();
        // The level at each output, by position and face.
        Map<Long, int[]> leaving = new HashMap<>();
        emitters.forEach(pos -> leaving.put(pos, levels(Face.ALL, PowerLevel.FULL)));
        Map<Long, Integer> inRange = ReferenceEvaluator.poweredOutputs(network, emitters, range);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (long pos : List.copyOf(leaving.keySet())) {
                for (Face face : Face.values()) {
                    int level = leaving.get(pos)[face.ordinal()];
                    long next = PackedPos.offset(pos, face);
                    NodeDescriptor node = network.node(next);
                    if (level == 0 || node == null || !node.accepts(face.opposite())) {
                        continue;
                    }
                    arriving.merge(next, level, Math::max);
                    if (!node.conducting() || !result.isEnergized(next)) {
                        continue;
                    }
                    int outputs = node.outputsFor(face.opposite()) & inRange.getOrDefault(next, 0);
                    int[] behind = levels(outputs, PowerLevel.behind(level, node.percent()));
                    int[] known = leaving.computeIfAbsent(next, key -> new int[Face.COUNT]);
                    for (int i = 0; i < Face.COUNT; i++) {
                        if (behind[i] > known[i]) {
                            known[i] = behind[i];
                            changed = true;
                        }
                    }
                }
            }
        }
        return arriving;
    }

    private static int[] levels(int faces, int level) {
        int[] levels = new int[Face.COUNT];
        for (Face face : Face.values()) {
            levels[face.ordinal()] = (faces & face.bit()) != 0 ? level : 0;
        }
        return levels;
    }
}
