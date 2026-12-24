package io.github.michaeljbigelow.electricitypower.power.core;

import static io.github.michaeljbigelow.electricitypower.power.core.TestNetwork.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** What players change with the Config Tool. */
class FaceWiringTest {
    private static final NodeDescriptor JUNCTION = NodeDescriptor.conductor(Face.ALL, Face.ALL);

    @Test
    void remembersEveryFaceOnItsOwn() {
        for (Face face : Face.values()) {
            for (FaceSetting setting : FaceSetting.values()) {
                FaceWiring wiring = FaceWiring.DEFAULT.with(face, setting);
                for (Face other : Face.values()) {
                    assertEquals(other == face ? setting : null, wiring.get(other));
                }
                assertFalse(wiring.isDefault());
                assertTrue(wiring.with(face, null).isDefault());
            }
        }
        assertThrows(IllegalArgumentException.class, () -> new FaceWiring(-1));
        assertThrows(IllegalArgumentException.class, () -> new FaceWiring(1 << 18));
    }

    @Test
    void settingsAreWhatTheNodeDoesAfterwards() {
        for (NodeDescriptor base : new NodeDescriptor[] {JUNCTION, NodeDescriptor.receiver(Face.ALL)}) {
            for (Face face : Face.values()) {
                for (FaceSetting setting : FaceSetting.values()) {
                    NodeDescriptor node = FaceWiring.DEFAULT.with(face, setting).applyTo(base);
                    assertEquals(setting, FaceSetting.of(node, face));
                    assertEquals(FaceSetting.of(base, face.opposite()), FaceSetting.of(node, face.opposite()));
                }
            }
        }
        assertSame(JUNCTION, FaceWiring.DEFAULT.applyTo(JUNCTION));
    }

    @Test
    void settingsTurnTogetherWithTheBlock() {
        FaceWiring wiring = FaceWiring.DEFAULT.with(Face.EAST, FaceSetting.DISABLED).with(Face.UP, FaceSetting.INPUT);
        FaceWiring moved = wiring.moved(Face::opposite);
        assertEquals(FaceSetting.DISABLED, moved.get(Face.WEST));
        assertEquals(FaceSetting.INPUT, moved.get(Face.DOWN));
        assertNull(moved.get(Face.EAST));
        assertEquals(wiring, moved.moved(Face::opposite));
    }

    @Test
    void leavesOutWhatIsNotAllowed() {
        FaceWiring wiring = FaceWiring.DEFAULT.with(Face.EAST, FaceSetting.OUTPUT).with(Face.UP, FaceSetting.INPUT);
        assertEquals(FaceWiring.DEFAULT.with(Face.UP, FaceSetting.INPUT), wiring.onlyWhere(face -> FaceSetting.INPUT_ONLY));
        assertTrue(wiring.onlyWhere(face -> FaceSetting.LOCKED).isDefault());
    }

    @Test
    void clicksGoThroughTheAllowedSettings() {
        assertEquals(FaceSetting.INPUT, FaceSetting.DISABLED.next(FaceSetting.ANY, 1));
        assertEquals(FaceSetting.DISABLED, FaceSetting.BOTH.next(FaceSetting.ANY, 1));
        assertEquals(FaceSetting.BOTH, FaceSetting.DISABLED.next(FaceSetting.ANY, -1));
        assertEquals(FaceSetting.OUTPUT, FaceSetting.DISABLED.next(FaceSetting.OUTPUT_ONLY, 1));
        assertEquals(FaceSetting.DISABLED, FaceSetting.OUTPUT.next(FaceSetting.OUTPUT_ONLY, 1));
        // For example the output of a logic gate, which can stay what it is or be disabled.
        assertEquals(FaceSetting.INPUT, FaceSetting.INPUT.next(Set.of(FaceSetting.INPUT), 1));
    }

    /** A light that only takes power at the top gets an output at the side. */
    @Test
    void receiverWithAnOutputPassesPowerOn() {
        NodeDescriptor light = FaceWiring.DEFAULT.with(Face.EAST, FaceSetting.OUTPUT).with(Face.WEST, FaceSetting.INPUT)
                .applyTo(NodeDescriptor.receiver(Face.UP.bit()));
        TestNetwork network = new TestNetwork().source(at(0), 100);
        for (int x = 1; x <= 3; x++) {
            network.put(at(x), light).appliance(at(x), at(x), 10);
        }
        Evaluation result = network.evaluateWithLoads();
        assertEquals(new Circuit(100, 30, true), result.circuit(at(3)));
        // Each light counts like a wire.
        Evaluation shortRange = network.evaluate(2);
        assertTrue(shortRange.isEnergized(at(2)));
        assertFalse(shortRange.isEnergized(at(3)));
    }

    @Test
    void disabledFacesOfAnEmitterGiveNothing() {
        NodeDescriptor source = FaceWiring.DEFAULT.with(Face.EAST, FaceSetting.DISABLED).applyTo(NodeDescriptor.emitter(Face.ALL));
        Evaluation result = new TestNetwork().put(at(0), source).wire(at(1), Face.EAST).wire(at(-1), Face.WEST).evaluate();
        assertFalse(result.isEnergized(at(1)));
        assertTrue(result.isEnergized(at(-1)));
    }
}
