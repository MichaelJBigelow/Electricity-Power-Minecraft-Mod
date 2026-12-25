package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** The watts that flow through a meter. */
class FlowTest {
    private static final Face[] SIDES = {Face.NORTH, Face.SOUTH, Face.WEST, Face.EAST};

    /** A wire or a meter: power flows between all of the given sides. */
    private static TestNetwork cable(TestNetwork network, long pos, Face... ends) {
        return network.put(pos, NodeDescriptor.conductor(Face.mask(ends), Face.mask(ends)));
    }

    private static TestNetwork cablesEast(TestNetwork network, int from, int to) {
        for (int x = from; x <= to; x++) {
            cable(network, at(x), Face.WEST, Face.EAST);
        }
        return network;
    }

    /** An outlet that passes power on along the x axis. */
    private static TestNetwork outlet(TestNetwork network, long pos, long load) {
        return network.passingOutlet(pos, Face.UP).appliance(pos, pos, load);
    }

    private static void assertFlow(long expected, TestNetwork network, long meter) {
        assertEquals(expected, network.evaluateFlows(meter).flow(meter));
    }

    @Test
    void countsOnlyWhatIsBehindTheMeter() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 9);
        outlet(network, at(3), 20);
        outlet(network, at(6), 30);
        outlet(network, at(10), 5);
        assertFlow(55, network, at(1));
        assertFlow(35, network, at(4));
        assertFlow(35, network, at(5));
        assertFlow(5, network, at(7));
    }

    @Test
    void severalMetersAtOnce() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 5);
        outlet(network, at(3), 20);
        outlet(network, at(6), 30);
        Evaluation result = network.evaluateFlows(at(1), at(4), at(3, 5, 0));
        assertEquals(50, result.flow(at(1)));
        assertEquals(30, result.flow(at(4)));
        assertEquals(0, result.flow(at(2)), "not a meter");
        assertEquals(0, result.flow(at(3, 5, 0)), "nothing there");
    }

    @Test
    void nothingFlowsIntoADeadEnd() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 2);
        outlet(network, at(-1), 50);
        assertFlow(0, network, at(1));
        assertFlow(0, network, at(2));
        // All alone, and without power.
        assertFlow(0, cablesEast(new TestNetwork(), 1, 1), at(1));
        assertFlow(0, cablesEast(new TestNetwork().source(at(0), 100), 1, 1), at(1));
    }

    /** Both sources give half of the 80 W, so 40 - 20 = 20 W flow from the left to the right. */
    @Test
    void sourcesOnBothSidesShareTheLoad() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 5).source(at(6), 100);
        outlet(network, at(2), 20);
        outlet(network, at(4), 60);
        assertFlow(20, network, at(3));
        assertFlow(40, network, at(1));
        assertFlow(40, network, at(5));

        // The one on the right gives a quarter, which is 20 W.
        network.supply(at(0), 300);
        assertFlow(40, network, at(3));
        assertFlow(20, network, at(5));

        network.supply(at(0), Circuit.UNLIMITED);
        assertFlow(60, network, at(3));
        assertFlow(0, network, at(5));
    }

    @Test
    void sourcesWithoutSupplyOnlyCountIfThereAreNoOthers() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 0), 1, 3).source(at(4), 100);
        outlet(network, at(2), 60);
        assertFlow(0, network, at(1));
        assertFlow(60, network, at(3));
        network.supply(at(4), 0);
        assertFlow(30, network, at(1));
        assertFlow(30, network, at(3));
    }

    /** The source on the right cannot help the outlet on the left, because the booster only works towards the right. */
    @Test
    void powerDoesNotFlowBackThroughABooster() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 6).source(at(7), 100);
        outlet(network, at(2), 60);
        network.booster(at(3), Face.EAST);
        outlet(network, at(5), 20);
        assertFlow(70, network, at(1));
        assertFlow(10, network, at(4));
        assertFlow(10, network, at(6));
    }

    /** Two ways lead around a hole, from the source in the west to the outlet in the east. */
    private static TestNetwork ring() {
        TestNetwork network = new TestNetwork().source(at(0), 100);
        cable(network, at(1), Face.WEST, Face.NORTH, Face.SOUTH);
        for (int z : new int[] {-1, 1}) {
            Face back = z < 0 ? Face.SOUTH : Face.NORTH;
            cable(network, at(1, 0, z), back, Face.EAST);
            cable(network, at(2, 0, z), Face.WEST, Face.EAST);
            cable(network, at(3, 0, z), Face.WEST, back);
        }
        cable(network, at(3), Face.NORTH, Face.SOUTH, Face.EAST);
        return network.outlet(at(4), 50);
    }

    @Test
    void equallyLongWaysShareThePower() {
        assertFlow(25, ring(), at(2, 0, -1));
        assertFlow(25, ring(), at(2, 0, 1));
        assertFlow(13, ring().outlet(at(4), 25), at(2, 0, 1));
    }

    @Test
    void powerTakesTheShortestWay() {
        TestNetwork network = ring();
        cable(network, at(1), Face.WEST, Face.NORTH, Face.SOUTH, Face.EAST);
        cable(network, at(2), Face.WEST, Face.EAST);
        cable(network, at(3), Face.NORTH, Face.SOUTH, Face.EAST, Face.WEST);
        assertFlow(50, network, at(2));
        assertFlow(0, network, at(2, 0, 1));
    }

    /** One lamp between two outlets, with the meter between these. */
    @Test
    void applianceTakesTheSameFromEveryOutlet() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 3);
        long lamp = at(2, 1, 0);
        network.passingOutlet(at(1), Face.UP).appliance(at(1), lamp, 10);
        network.passingOutlet(at(3), Face.UP).appliance(at(3), lamp, 10);
        assertFlow(5, network, at(2));
    }

    @Test
    void flowsThroughAGate() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 3)
                .put(at(2), NodeDescriptor.relay(Face.mask(Face.WEST, Face.SOUTH), Face.WEST.bit(), Face.EAST.bit())).supply(at(2), 0)
                .outlet(at(4), 40);
        cable(network, at(2, 0, 1), Face.NORTH, Face.SOUTH).source(at(2, 0, 2), 100);
        assertFlow(40, network, at(1));
        assertFlow(40, network, at(3));
        assertFlow(0, network, at(2, 0, 1));
    }

    @Test
    void circuitsStaySeparate() {
        TestNetwork network = cablesEast(new TestNetwork().source(at(0), 100), 1, 1).outlet(at(2), 40);
        cablesEast(network.source(at(10), 100), 11, 11).outlet(at(12), 70);
        Evaluation result = network.evaluateFlows(at(1), at(11));
        assertEquals(40, result.flow(at(1)));
        assertEquals(70, result.flow(at(11)));
    }

    /** Power gets out at the front of an outlet, but not in. So one way of this loop has a direction, and the other has none. */
    @Test
    void outletWithoutApplianceInALoop() {
        // The order in which the nodes are looked at depends on where they are.
        for (int x = 0; x < 50; x++) {
            TestNetwork network = cablesEast(new TestNetwork().source(at(x), 100), x + 1, x + 1).booster(at(x + 2), Face.EAST)
                    .passingOutlet(at(x + 3), Face.EAST);
            cable(network, at(x + 3, 0, -1), Face.SOUTH, Face.EAST);
            cable(network, at(x + 4, 0, -1), Face.WEST, Face.SOUTH);
            cable(network, at(x + 4), Face.WEST, Face.NORTH, Face.EAST);
            cablesEast(network, x + 5, x + 5).outlet(at(x + 6), 50);
            Evaluation result = network.evaluateFlows(at(x + 1), at(x + 5));
            assertEquals(50, result.flow(at(x + 1)));
            assertEquals(50, result.flow(at(x + 5)));
        }
    }

    /** Small networks with loops, branches, dead ends and boosters. */
    @Test
    void followsTheRuleInRandomNetworks() {
        Random random = new Random(7);
        int flowing = 0;
        for (int i = 0; i < 4000; i++) {
            // Some are full of loops, others mostly have single lines.
            int lines = random.nextInt(8);
            TestNetwork network = new TestNetwork();
            List<Long> sources = new ArrayList<>();
            LongList meters = new LongArrayList();
            for (int x = 0; x < 6; x++) {
                for (int z = 0; z < 6; z++) {
                    long pos = at(x, 0, z);
                    Face face = SIDES[random.nextInt(SIDES.length)];
                    Face other = SIDES[random.nextInt(SIDES.length)];
                    switch (random.nextInt(20)) {
                        case 0 -> {
                            sources.add(pos);
                            network.source(pos, 1 + random.nextInt(200));
                        }
                        case 1, 2 -> network.passingOutlet(pos, face).appliance(pos, pos, 1 + random.nextInt(100));
                        // Nothing is plugged in. Power gets out at the front of an outlet, but not in.
                        case 6, 7 -> network.passingOutlet(pos, face);
                        case 3 -> network.booster(pos, face);
                        case 4, 5 -> {
                            meters.add(pos);
                            cable(network, pos, face, other);
                        }
                        default -> cable(network, pos, random.nextInt(8) < lines ? new Face[] {face, other} : SIDES);
                    }
                }
            }
            Evaluation result = network.evaluateFlows(meters.toLongArray());
            for (long meter : meters) {
                long expected = ReferenceEvaluator.flow(network, sources, meter);
                assertEquals(expected, result.flow(meter), "network " + i + ", meter at " + meter);
                flowing += expected > 0 ? 1 : 0;
            }
        }
        assertTrue(flowing > 500, "only " + flowing + " meters show anything");
    }

    @Test
    void doesNotDependOnTheOrderOfPlacement() {
        Random random = new Random(11);
        List<Long> emitters = new ArrayList<>();
        LongList meters = new LongArrayList();
        List<Consumer<TestNetwork>> steps = new ArrayList<>();
        for (int x = 0; x < 14; x++) {
            for (int y = 0; y < 14; y++) {
                for (int z = 0; z < 14; z++) {
                    long pos = at(x, y, z);
                    int kind = random.nextInt(12);
                    Face first = Face.byIndex(random.nextInt(Face.COUNT));
                    Face second = Face.byIndex(random.nextInt(Face.COUNT));
                    int watts = 1 + random.nextInt(1000);
                    if (kind == 0) {
                        emitters.add(pos);
                        steps.add(network -> network.source(pos, watts));
                    } else if (kind < 3) {
                        steps.add(network -> outlet(network, pos, watts));
                    } else if (kind < 6) {
                        steps.add(network -> cable(network, pos, Face.values()));
                    } else {
                        meters.add(pos);
                        steps.add(network -> cable(network, pos, first, second));
                    }
                }
            }
        }
        TestNetwork network = new TestNetwork();
        steps.forEach(step -> step.accept(network));
        Evaluation expected = PowerEvaluator.evaluate(network, new LongArrayList(emitters), 0, network, meters);
        assertTrue(meters.longStream().filter(pos -> expected.flow(pos) > 0).count() > 100, "too little flow");
        for (int i = 0; i < 5; i++) {
            Collections.shuffle(steps, random);
            Collections.shuffle(emitters, random);
            TestNetwork rebuilt = new TestNetwork();
            steps.forEach(step -> step.accept(rebuilt));
            assertEquals(expected, PowerEvaluator.evaluate(rebuilt, new LongArrayList(emitters), 0, rebuilt, meters));
        }
    }

    /** 200 generators and 5,000 wires in one circuit. The game has 50 milliseconds for everything in a tick. */
    @Test
    void isFastEnough() {
        TestNetwork network = new TestNetwork();
        int length = 5000;
        for (int x = 0; x < length; x++) {
            cable(network, at(x), x % 25 == 0 ? new Face[] {Face.WEST, Face.EAST, Face.DOWN} : new Face[] {Face.WEST, Face.EAST});
            if (x % 25 == 0) {
                network.source(at(x, -1, 0), 100);
            }
        }
        network.outlet(at(length), 1000);
        long start = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            network.evaluateFlows(at(2501));
        }
        long millis = (System.nanoTime() - start) / 10_000_000;
        System.out.println("200 generators, 5,000 wires and a meter: " + millis + " ms");
        assertEquals(505, network.evaluateFlows(at(2501)).flow(at(2501)));
        assertTrue(millis < 500, "took " + millis + " ms");
    }
}
