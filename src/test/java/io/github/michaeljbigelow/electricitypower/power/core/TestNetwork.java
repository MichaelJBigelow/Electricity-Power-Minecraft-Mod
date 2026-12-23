package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** A small in-memory world of network nodes. */
final class TestNetwork implements NodeLookup, LoadLookup {
    private final Map<Long, NodeDescriptor> nodes = new HashMap<>();
    private final Set<Long> unloaded = new HashSet<>();
    private final Map<Long, Long> supplies = new HashMap<>();
    private final Map<Long, Long> intakes = new HashMap<>();
    /** For each receiver, the appliances next to it and what they use. */
    private final Map<Long, Map<Long, Long>> appliances = new HashMap<>();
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

    /** The same, with a limited supply. */
    TestNetwork source(long pos, long supply) {
        supplies.put(pos, supply);
        return source(pos);
    }

    TestNetwork supply(long pos, long supply) {
        supplies.put(pos, supply);
        return this;
    }

    /** A storage that is open on all sides. It supplies up to {@code supply} watts, and is empty if that is 0. */
    TestNetwork storage(long pos, long supply, long intake) {
        supplies.put(pos, supply);
        intakes.put(pos, intake);
        return put(pos, NodeDescriptor.storage(Face.ALL, supply > 0));
    }

    /** A receiver that is open on all sides. */
    TestNetwork outlet(long pos) {
        return put(pos, NodeDescriptor.receiver(Face.ALL));
    }

    /** An outlet as in the game, which passes power on. */
    TestNetwork passingOutlet(long pos, Face front) {
        return put(pos, NodeDescriptor.outlet(front));
    }

    /** An outlet with an appliance of its own. */
    TestNetwork outlet(long pos, long load) {
        return outlet(pos).appliance(pos, pos, load);
    }

    TestNetwork appliance(long outlet, long appliance, long load) {
        appliances.computeIfAbsent(outlet, key -> new HashMap<>()).put(appliance, load);
        return this;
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
        return evaluate(maxRange, null);
    }

    Evaluation evaluateWithLoads() {
        return evaluate(PowerEvaluator.UNLIMITED_RANGE, this);
    }

    Evaluation evaluate(int maxRange, LoadLookup loads) {
        return evaluate(maxRange, loads, LongList.of());
    }

    /** Also works out what flows through the nodes at the given positions. */
    Evaluation evaluateFlows(long... meters) {
        return evaluate(PowerEvaluator.UNLIMITED_RANGE, this, LongList.of(meters));
    }

    private Evaluation evaluate(int maxRange, LoadLookup loads, LongList meters) {
        LongList emitters = new LongArrayList();
        nodes.forEach((pos, node) -> {
            if (node.emitting()) {
                emitters.add(pos.longValue());
            }
        });
        lookups = 0;
        return PowerEvaluator.evaluate(this, emitters, maxRange, loads, meters);
    }

    @Override
    public long supply(long emitter) {
        return supplies.getOrDefault(emitter, Circuit.UNLIMITED);
    }

    @Override
    public long intake(long storage) {
        return intakes.getOrDefault(storage, 0L);
    }

    @Override
    public void findAppliances(long receiver, int level, ApplianceConsumer consumer) {
        // Every appliance is a lamp here, so all of them can be dimmed.
        appliances.getOrDefault(receiver, Map.of()).forEach((pos, load) -> consumer.accept(pos, PowerLevel.scale(load, level)));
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
