package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Blocks that store the power that is left over, and give it back. */
class StorageTest {
    private static final double EXACT = 1e-9;

    /** A source, a wire, a storage, a wire and an outlet, along the x axis. */
    private static TestNetwork line(long supply, long stored, long intake, long load) {
        return new TestNetwork().source(at(0), supply).put(at(1), bothWays()).storage(at(2), stored, intake)
                .put(at(3), bothWays()).outlet(at(4), load);
    }

    private static NodeDescriptor bothWays() {
        int ends = Face.mask(Face.WEST, Face.EAST);
        return NodeDescriptor.conductor(ends, ends);
    }

    private static void assertStored(double watts, TestNetwork network, long pos) {
        assertEquals(watts, network.evaluateWithLoads().storedWatts(pos), EXACT);
    }

    @Test
    void storesWhatIsLeftOver() {
        assertStored(70, line(100, 100, 100, 30), at(2));
        assertStored(70, line(100, 0, 100, 30), at(2));
        assertStored(50, line(100, 100, 50, 30), at(2));
        assertStored(0, line(100, 100, 100, 100), at(2));
        assertStored(100, line(Circuit.UNLIMITED, 100, 100, 5000), at(2));
    }

    @Test
    void fullStorageTakesNothing() {
        assertStored(0, line(100, 100, 0, 30), at(2));
    }

    @Test
    void suppliesOnlyWhatIsMissing() {
        TestNetwork network = line(100, 100, 100, 130);
        assertStored(-30, network, at(2));
        assertEquals(new Circuit(200, 130, true), network.evaluateWithLoads().circuit(at(4)));

        network.remove(at(0));
        Evaluation alone = network.evaluateWithLoads();
        assertEquals(new Circuit(100, 130, true), alone.circuit(at(4)));
        assertTrue(alone.circuit(at(4)).isOverloaded());
        network.appliance(at(4), at(4), 60);
        assertStored(-60, network, at(2));
        assertTrue(network.evaluateWithLoads().isEnergized(at(1)), "power gets out on both sides");
    }

    @Test
    void emptyStorageOnlyPassesPowerOn() {
        Evaluation result = line(100, 0, 100, 130).evaluateWithLoads();
        assertTrue(result.isEnergized(at(3)));
        assertEquals(new Circuit(100, 130, true), result.circuit(at(4)));
        assertEquals(0, result.storedWatts(at(2)));
        assertTrue(line(100, 0, 100, 130).remove(at(0)).evaluateWithLoads().energized().isEmpty());
    }

    @Test
    void severalStoragesShareEqually() {
        TestNetwork network = line(100, 100, 100, 40).storage(at(2, 1, 0), 100, 100).storage(at(2, 2, 0), 100, 0);
        assertStored(30, network, at(2));
        assertStored(30, network, at(2, 1, 0));
        assertStored(0, network, at(2, 2, 0));

        network.remove(at(0)).storage(at(2, 1, 0), 0, 100);
        assertStored(-20, network, at(2));
        assertStored(0, network, at(2, 1, 0));
        assertStored(-20, network, at(2, 2, 0));
    }

    /** Otherwise two of them would pass the same power back and forth. */
    @Test
    void storagesDoNotChargeEachOther() {
        TestNetwork network = new TestNetwork().storage(at(0), 100, 100).storage(at(1), 0, 100);
        assertStored(0, network, at(0));
        assertStored(0, network, at(1));
    }

    /** The range behind a storage is the same whether it is empty or not. */
    @Test
    void rangeStartsAgain() {
        for (long stored : new long[] {0, 100}) {
            TestNetwork network = new TestNetwork().source(at(0), 100).put(at(1), bothWays()).put(at(2), bothWays())
                    .storage(at(3), stored, 100);
            for (int x = 4; x <= 7; x++) {
                network.put(at(x), bothWays());
            }
            Evaluation result = network.evaluate(2, network);
            assertEquals(0, result.hops(at(3)));
            assertTrue(result.isEnergized(at(5)));
            assertFalse(result.isEnergized(at(6)));
        }
    }

    /** The booster leads away from the storage, so nothing from the generator behind it gets there. */
    @Test
    void needsAWayFromTheGenerator() {
        TestNetwork network = new TestNetwork().storage(at(0), 100, 100).booster(at(1), Face.EAST).put(at(2), bothWays()).source(at(3), 100);
        assertEquals(200, network.evaluateWithLoads().circuit(at(0)).supply());
        assertStored(0, network, at(0));
        network.booster(at(1), Face.WEST);
        assertStored(100, network, at(0));
    }

    /** What passes a dimmer is less, but a storage gives full power. */
    @Test
    void levelIsFullBehindAStorageWithPower() {
        TestNetwork network = line(100, 0, 100, 0).put(at(1), NodeDescriptor.dimmer(Face.mask(Face.WEST, Face.EAST), 50));
        assertEquals(PowerLevel.FULL / 2, network.evaluateWithLoads().level(at(4)));
        network.storage(at(2), 100, 100);
        assertEquals(PowerLevel.FULL, network.evaluateWithLoads().level(at(4)));
    }

    @Test
    void relayPassesPowerIntoAStorage() {
        TestNetwork network = new TestNetwork().source(at(0), 100)
                .put(at(1), NodeDescriptor.relay(Face.WEST.bit(), Face.WEST.bit(), Face.EAST.bit())).supply(at(1), 0)
                .storage(at(2), 0, 80);
        assertStored(80, network, at(2));
        assertStored(0, network.remove(at(0)), at(2));
    }

    @Test
    void metersShowWhatIsStoredAndSupplied() {
        TestNetwork network = line(100, 100, 100, 30);
        Evaluation charging = network.evaluateFlows(at(1), at(3));
        assertEquals(100, charging.flow(at(1)));
        assertEquals(30, charging.flow(at(3)));

        network.appliance(at(4), at(4), 130);
        Evaluation helping = network.evaluateFlows(at(1), at(3));
        assertEquals(100, helping.flow(at(1)));
        assertEquals(130, helping.flow(at(3)));

        // The generator gives all it has, and the storage only the rest.
        network.storage(at(2), 0, 0).storage(at(5), 100, 100);
        assertEquals(100, network.evaluateFlows(at(3)).flow(at(3)));
    }
}
