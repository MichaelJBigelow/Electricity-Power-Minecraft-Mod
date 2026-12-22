package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A small in-memory world of network nodes. */
final class TestNetwork implements NodeLookup {
    private final Map<Long, NodeDescriptor> nodes = new HashMap<>();
    private final Set<Long> unloaded = new HashSet<>();
    /** Every position is looked up at most once per evaluation; this counts them. */
    int lookups;

    TestNetwork put(long pos, NodeDescriptor node) {
        nodes.put(pos, node);
        return this;
    }

    TestNetwork remove(long pos) {
        nodes.remove(pos);
        return this;
    }

    TestNetwork unload(long pos) {
        unloaded.add(pos);
        return this;
    }

    /** An emitter with outputs on all sides. */
    TestNetwork source(long pos) {
        return put(pos, NodeDescriptor.emitter(Face.ALL));
    }

    /** A straight wire: power leaves through {@code output} and enters on the opposite side. */
    TestNetwork wire(long pos, Face output) {
        return put(pos, NodeDescriptor.conductor(output.opposite().bit(), output.bit()));
    }

    TestNetwork booster(long pos, Face output) {
        return put(pos, NodeDescriptor.booster(output.opposite().bit(), output.bit()));
    }

    /** Straight wires from {@code from} to {@code to} along the x axis, carrying power towards positive x. */
    TestNetwork wiresEast(int from, int to) {
        for (int x = from; x <= to; x++) {
            wire(at(x), Face.EAST);
        }
        return this;
    }

    Evaluation evaluate() {
        return evaluate(PowerEvaluator.UNLIMITED_RANGE);
    }

    Evaluation evaluate(int maxRange) {
        LongList emitters = new LongArrayList();
        nodes.forEach((pos, node) -> {
            if (node.emitting()) {
                emitters.add(pos.longValue());
            }
        });
        lookups = 0;
        return PowerEvaluator.evaluate(this, emitters, maxRange);
    }

    @Override
    public boolean isLoaded(long pos) {
        return !unloaded.contains(pos);
    }

    @Override
    public NodeDescriptor node(long pos) {
        lookups++;
        return nodes.get(pos);
    }

    /** The position {@code x} blocks along the x axis. */
    static long at(int x) {
        return PackedPos.pack(x, 0, 0);
    }

    static long at(int x, int y, int z) {
        return PackedPos.pack(x, y, z);
    }
}
