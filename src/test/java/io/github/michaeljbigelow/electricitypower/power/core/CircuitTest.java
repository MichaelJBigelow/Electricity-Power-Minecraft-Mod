package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Supply and load. */
class CircuitTest {
    private static void assertCircuit(Evaluation result, long pos, long supply, long load) {
        assertEquals(new Circuit(supply, load, true), result.circuit(pos));
    }

    /** A source at {@code x}, three wires and an outlet, along the x axis. */
    private static TestNetwork line(TestNetwork network, int x, long supply, long load) {
        return network.source(at(x), supply).wiresEast(x + 1, x + 3).outlet(at(x + 4), load);
    }

    @Test
    void overloadedOnlyIfTheLoadIsBiggerThanTheSupply() {
        Evaluation full = line(new TestNetwork(), 0, 100, 100).evaluateWithLoads();
        for (int x = 0; x <= 4; x++) {
            assertCircuit(full, at(x), 100, 100);
        }
        assertFalse(full.circuit(at(4)).isOverloaded());

        Evaluation tooMuch = line(new TestNetwork(), 0, 100, 110).evaluateWithLoads();
        assertCircuit(tooMuch, at(4), 100, 110);
        assertTrue(tooMuch.circuit(at(4)).isOverloaded());
        assertTrue(tooMuch.isEnergized(at(3)), "wires keep their power");
        assertEquals(Face.WEST.bit(), tooMuch.poweredInputs(at(4)));
    }

    @Test
    void emittersInTheSameCircuitAddUp() {
        // The second source feeds the outlet from the other side.
        Evaluation result = line(new TestNetwork(), 0, 100, 150).source(at(5), 100).evaluateWithLoads();
        assertCircuit(result, at(4), 200, 150);
        assertCircuit(result, at(1), 200, 150);
        assertCircuit(result, at(5), 200, 150);
    }

    @Test
    void outletJoinsWhatIsBehindItToItsCircuit() {
        TestNetwork network = new TestNetwork().source(at(0), 100).passingOutlet(at(1), Face.NORTH).appliance(at(1), at(1), 60)
                .wire(at(2), Face.EAST).passingOutlet(at(3), Face.NORTH).appliance(at(3), at(3), 60);
        Evaluation result = network.evaluateWithLoads();
        for (int x = 0; x <= 3; x++) {
            assertCircuit(result, at(x), 100, 120);
        }
        assertTrue(result.isEnergized(at(2)), "an overloaded outlet still passes power on");
        // The second outlet is out of range, but still supplies its appliance.
        assertCircuit(network.evaluate(2, network), at(3), 100, 120);
    }

    @Test
    void separateCircuitsDoNotAffectEachOther() {
        TestNetwork network = line(new TestNetwork(), 0, 100, 110);
        line(network, 10, 100, 20);
        Evaluation result = network.evaluateWithLoads();
        assertCircuit(result, at(4), 100, 110);
        assertCircuit(result, at(14), 100, 20);
    }

    @Test
    void unlimitedEmitterIsNeverOverloaded() {
        TestNetwork network = line(new TestNetwork(), 0, Circuit.UNLIMITED, 1_000_000_000_000L).source(at(5), 100);
        Circuit circuit = network.evaluateWithLoads().circuit(at(4));
        assertTrue(circuit.isUnlimited());
        assertFalse(circuit.isOverloaded());
    }

    @Test
    void openSwitchSplitsACircuit() {
        TestNetwork network = line(new TestNetwork(), 0, 100, 30);
        network.source(at(8), 50).wire(at(7), Face.WEST).wire(at(6), Face.WEST);
        network.put(at(5), NodeDescriptor.conductor(Face.ALL, Face.ALL));
        assertCircuit(network.evaluateWithLoads(), at(4), 150, 30);

        network.put(at(5), new NodeDescriptor(Face.ALL, Face.ALL, false, false, false));
        Evaluation open = network.evaluateWithLoads();
        assertCircuit(open, at(4), 100, 30);
        assertCircuit(open, at(6), 50, 0);
        assertNull(open.circuit(at(5)));
    }

    @Test
    void openSwitchBetweenTwoLinesDoesNotJoinThem() {
        TestNetwork network = new TestNetwork().source(at(0), 100).wire(at(1), Face.EAST)
                .put(at(2), new NodeDescriptor(Face.ALL, Face.ALL, false, false, false))
                .wire(at(3), Face.WEST).source(at(4), 50);
        Evaluation result = network.evaluateWithLoads();
        assertEquals(Face.mask(Face.WEST, Face.EAST), result.poweredInputs(at(2)));
        assertCircuit(result, at(1), 100, 0);
        assertCircuit(result, at(3), 50, 0);
    }

    @Test
    void applianceAtTwoOutletsOfACircuitCountsOnce() {
        long lamp = at(2, 1, 0);
        TestNetwork network = new TestNetwork().source(at(0), 100)
                .outlet(at(1)).outlet(at(-1)).appliance(at(1), lamp, 10).appliance(at(-1), lamp, 10);
        assertCircuit(network.evaluateWithLoads(), at(0), 100, 10);
    }

    @Test
    void applianceAtOutletsOfTwoCircuitsCountsInBoth() {
        long lamp = at(2);
        TestNetwork network = new TestNetwork().source(at(0), 100).outlet(at(1)).appliance(at(1), lamp, 10)
                .source(at(4), 50).outlet(at(3)).appliance(at(3), lamp, 10);
        Evaluation result = network.evaluateWithLoads();
        assertCircuit(result, at(1), 100, 10);
        assertCircuit(result, at(3), 50, 10);
    }

    @Test
    void outletWithoutPowerBelongsToNoCircuit() {
        Evaluation result = new TestNetwork().wire(at(1), Face.EAST).outlet(at(2), 10).evaluateWithLoads();
        assertNull(result.circuit(at(2)));
    }

    @Test
    void circuitEndsAtTheRange() {
        TestNetwork network = line(new TestNetwork(), 0, 100, 10);
        Evaluation result = network.evaluate(2, network);
        assertCircuit(result, at(2), 100, 0);
        assertNull(result.circuit(at(3)));
        assertNull(result.circuit(at(4)));
    }

    /** A gate with an output: its supply comes from the west, a signal from the south, and the output is in the east. */
    @Test
    void relayJoinsItsSupplyWithItsOutputButNotItsSignals() {
        TestNetwork network = new TestNetwork().source(at(0), 100).wire(at(1), Face.EAST)
                .put(at(2), NodeDescriptor.relay(Face.mask(Face.WEST, Face.SOUTH), Face.WEST.bit(), Face.EAST.bit())).supply(at(2), 0)
                .wire(at(3), Face.EAST).outlet(at(4), 110)
                .source(at(2, 0, 1), 70);
        Evaluation result = network.evaluateWithLoads();
        assertCircuit(result, at(0), 100, 110);
        assertCircuit(result, at(2), 100, 110);
        assertCircuit(result, at(4), 100, 110);
        assertCircuit(result, at(2, 0, 1), 70, 0);
    }

    /** Relays react late, so one can still have an output after its supply is gone. */
    @Test
    void relayWithoutSupplyIsNotAnOverload() {
        TestNetwork network = new TestNetwork()
                .put(at(2), NodeDescriptor.relay(Face.WEST.bit(), Face.WEST.bit(), Face.EAST.bit())).supply(at(2), 0)
                .wire(at(3), Face.EAST).outlet(at(4), 10);
        Circuit circuit = network.evaluateWithLoads().circuit(at(4));
        assertEquals(new Circuit(0, 10, false), circuit);
        assertFalse(circuit.isOverloaded());
        assertFalse(circuit.isSufficient());
    }

    @Test
    void withoutLoadsThereAreNoCircuits() {
        Evaluation result = line(new TestNetwork(), 0, 100, 110).evaluate();
        assertNull(result.circuit(at(4)));
        assertEquals(Face.WEST.bit(), result.poweredInputs(at(4)));
    }

    @Test
    void circuitsDoNotDependOnTheOrderOfPlacement() {
        Random random = new Random(7);
        List<Long> emitters = new ArrayList<>();
        List<Consumer<TestNetwork>> steps = new ArrayList<>();
        for (int x = 0; x < 14; x++) {
            for (int y = 0; y < 14; y++) {
                for (int z = 0; z < 14; z++) {
                    long pos = at(x, y, z);
                    int kind = random.nextInt(12);
                    Face output = Face.byIndex(random.nextInt(Face.COUNT));
                    int watts = 1 + random.nextInt(1000);
                    if (kind == 0) {
                        emitters.add(pos);
                        steps.add(network -> network.source(pos, watts));
                    } else if (kind < 3) {
                        steps.add(network -> network.outlet(pos, watts));
                    } else {
                        steps.add(network -> network.wire(pos, output));
                    }
                }
            }
        }
        TestNetwork first = new TestNetwork();
        steps.forEach(step -> step.accept(first));
        Evaluation expected = first.evaluateWithLoads();
        assertTrue(expected.energized().longStream().mapToObj(expected::circuit).distinct().count() > 20, "too few circuits");
        for (int i = 0; i < 5; i++) {
            Collections.shuffle(steps, random);
            Collections.shuffle(emitters, random);
            TestNetwork rebuilt = new TestNetwork();
            steps.forEach(step -> step.accept(rebuilt));
            long[] shuffled = emitters.stream().mapToLong(Long::longValue).toArray();
            assertEquals(expected, PowerEvaluator.evaluate(rebuilt, LongList.of(shuffled), 0, rebuilt));
        }
    }
}
