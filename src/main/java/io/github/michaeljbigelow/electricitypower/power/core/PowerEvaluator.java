package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.ints.IntHeapPriorityQueue;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/** Works out which nodes have power by following the connections away from the emitters. */
public final class PowerEvaluator {
    /** Pass this as the maximum range to let power travel any distance. */
    public static final int UNLIMITED_RANGE = 0;

    private final NodeLookup lookup;
    private final int maxRange;
    /** Nodes seen so far, so that each position is looked up only once. */
    private final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
    /** Energized nodes and their hop counts. */
    private final Long2IntOpenHashMap hops = new Long2IntOpenHashMap();
    private final LongOpenHashSet unloadedFrontier = new LongOpenHashSet();
    private final @Nullable LoadLookup loads;
    /** Whether there is a node that lets only a part of the power through. */
    private boolean hasDimmers;
    /** Every storage that was seen, with or without power. */
    private final LongList storages = new LongArrayList();

    /** Either a node, or one of the two reasons why there is none. */
    private static final class Node {
        static final Node NONE = new Node(null);
        static final Node NOT_LOADED = new Node(null);
        static final int NO_NUMBER = -1;

        final @Nullable NodeDescriptor descriptor;
        /** The number of the node in the {@link CircuitBuilder}. */
        int number = NO_NUMBER;
        /** The {@link PowerLevel} of the power that arrives, or 0 if {@link #spreadLevels} has not found any so far. */
        int arrivingLevel;
        /** The level of the power that leaves. */
        int leavingLevel;

        Node(@Nullable NodeDescriptor descriptor) {
            this.descriptor = descriptor;
        }

        @Nullable
        NodeDescriptor descriptor() {
            return descriptor;
        }
    }

    private PowerEvaluator(NodeLookup lookup, int maxRange, @Nullable LoadLookup loads) {
        this.lookup = lookup;
        this.loads = loads;
        this.maxRange = maxRange;
        this.hops.defaultReturnValue(Evaluation.NOT_ENERGIZED);
    }

    /** The same as {@link #evaluate(NodeLookup, LongCollection, int, LoadLookup)} without any circuits. */
    public static Evaluation evaluate(NodeLookup lookup, LongCollection emitters, int maxRange) {
        return evaluate(lookup, emitters, maxRange, null);
    }

    /**
     * Computes the state of the whole network from scratch.
     *
     * @param lookup what is at each position; it must not change during the call
     * @param emitters where the emitting nodes are; positions without an emitting node are ignored
     * @param maxRange how many nodes power can cross before it needs a booster, or {@link #UNLIMITED_RANGE}
     * @param loads how much power the nodes supply and use, or null if that does not matter; it does not change which
     *     nodes have power
     */
    public static Evaluation evaluate(NodeLookup lookup, LongCollection emitters, int maxRange, @Nullable LoadLookup loads) {
        return evaluate(lookup, emitters, maxRange, loads, LongLists.emptyList());
    }

    /**
     * The same, and also works out how much power flows through some of the nodes.
     *
     * @param meters where to find out the {@linkplain Evaluation#flow flow}; positions without power are ignored. Such a
     *     node must not have more than two connections. Without {@code loads}, nothing flows.
     */
    public static Evaluation evaluate(NodeLookup lookup, LongCollection emitters, int maxRange, @Nullable LoadLookup loads,
            LongCollection meters) {
        if (maxRange < 0) {
            throw new IllegalArgumentException("Negative range: " + maxRange);
        }
        return new PowerEvaluator(lookup, maxRange, loads).run(emitters, meters);
    }

    private Evaluation run(LongCollection emitters, LongCollection meters) {
        LongList sources = new LongArrayList();
        for (LongIterator it = emitters.iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            NodeDescriptor node = nodeAt(pos).descriptor();
            if (node != null && node.emitting() && hops.put(pos, 0) == Evaluation.NOT_ENERGIZED) {
                sources.add(pos);
            }
        }

        LongList emitting = new LongArrayList(sources);
        if (maxRange == UNLIMITED_RANGE) {
            // The range does not decide what is energized, so find all boosters first and count hops only once.
            sources.addAll(findReachableBoosters(sources));
        }
        spread(sources);
        CircuitBuilder circuits = loads == null ? null : new CircuitBuilder();
        FlowTracer flows = circuits == null || meters.isEmpty() ? null : new FlowTracer();
        Long2IntOpenHashMap poweredInputs = findPoweredInputs(circuits, flows);
        Long2IntOpenHashMap dimmedLevels = findDimmedLevels(emitting, poweredInputs);
        if (circuits == null) {
            return new Evaluation(hops, poweredInputs, unloadedFrontier, dimmedLevels, new Long2ObjectOpenHashMap<>(), new Long2LongOpenHashMap(),
                    new Long2DoubleOpenHashMap());
        }
        emitting.forEach(pos -> {
            Node node = nodeAt(pos);
            long supply = loads.supply(pos);
            if (node.descriptor().isStorage()) {
                circuits.addSupplier(node.number, supply);
                return;
            }
            boolean isSource = node.descriptor().isSource();
            circuits.addSupply(node.number, supply, isSource);
            if (flows != null && isSource) {
                flows.addSource(circuits.circuitOf(node.number), node.number, supply);
            }
        });
        poweredInputs.keySet().forEach(pos -> {
            Node node = nodeAt(pos);
            if ((node.descriptor().outputs() == 0 || node.descriptor().isOutlet()) && node.number != Node.NO_NUMBER) {
                loads.findAppliances(pos, dimmedLevels.getOrDefault(pos, PowerLevel.FULL), (appliance, load) -> {
                    circuits.addLoad(node.number, appliance, load);
                    if (flows != null) {
                        flows.addLoad(circuits.circuitOf(node.number), node.number, appliance, load);
                    }
                });
            }
        });
        Long2DoubleOpenHashMap storedWatts = findStoredWatts(emitting, circuits, flows);
        return new Evaluation(hops, poweredInputs, unloadedFrontier, dimmedLevels, circuits.build(),
                flows == null ? new Long2LongOpenHashMap() : traceFlows(meters, circuits, flows), storedWatts);
    }

    /** What the storages take in or give. Storages without power are left out, and so are those where nothing changes. */
    private Long2DoubleOpenHashMap findStoredWatts(LongList emitting, CircuitBuilder circuits, @Nullable FlowTracer flows) {
        Long2DoubleOpenHashMap storedWatts = new Long2DoubleOpenHashMap();
        storages.removeIf(pos -> !hops.containsKey(pos));
        if (storages.isEmpty()) {
            return storedWatts;
        }
        LongList suppliers = new LongArrayList(storages);
        suppliers.removeIf(pos -> !nodeAt(pos).descriptor().emitting());
        LongOpenHashSet generated = findGeneratedPower(emitting);
        LongList takers = new LongArrayList(storages);
        takers.removeIf(pos -> !generated.contains(pos) || loads.intake(pos) == 0);
        takers.forEach(pos -> circuits.addTaker(nodeAt(pos).number));

        suppliers.forEach(pos -> {
            int number = nodeAt(pos).number;
            double watts = circuits.drawnFrom(number, loads.supply(pos));
            if (watts > 0) {
                storedWatts.put(pos, -watts);
            }
            if (flows != null) {
                flows.addSupplier(circuits.circuitOf(number), number, watts);
            }
        });
        takers.forEach(pos -> {
            int number = nodeAt(pos).number;
            double watts = circuits.leftOverFor(number, loads.intake(pos));
            if (watts > 0) {
                storedWatts.put(pos, watts);
                if (flows != null) {
                    flows.addLoad(circuits.circuitOf(number), number, pos, watts);
                }
            }
        });
        return storedWatts;
    }

    /**
     * The nodes that the power of a generator gets to. A storage at the input of a booster, for example, is in the same
     * circuit as a generator at its output, but gets nothing from it.
     */
    private LongOpenHashSet findGeneratedPower(LongList emitting) {
        LongOpenHashSet reached = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        emitting.forEach(pos -> {
            NodeDescriptor node = nodeAt(pos).descriptor();
            if (node.isSource() && !node.isStorage() && reached.add(pos)) {
                queue.enqueue(pos);
            }
        });
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int outputs = nodeAt(pos).descriptor().outputs();
            for (int i = 0; i < Face.COUNT; i++) {
                Face face = Face.byIndex(i);
                if ((outputs & face.bit()) == 0) {
                    continue;
                }
                long next = PackedPos.offset(pos, face);
                NodeDescriptor node = connectedNode(next, face);
                if (node != null && passesOn(next, node, face.opposite()) && reached.add(next)) {
                    queue.enqueue(next);
                }
            }
        }
        return reached;
    }

    /** Whether power that gets into a node through {@code input} also gets out of it. */
    private boolean passesOn(long pos, NodeDescriptor node, Face input) {
        boolean isRelay = node.emitting() && (node.circuitInputs() & input.bit()) != 0;
        return isRelay || node.conducting() && hops.containsKey(pos);
    }

    /** The levels that arrive at the nodes with powered inputs, but only those that are not {@link PowerLevel#FULL}. */
    private Long2IntOpenHashMap findDimmedLevels(LongList emitting, Long2IntOpenHashMap poweredInputs) {
        Long2IntOpenHashMap dimmedLevels = new Long2IntOpenHashMap();
        if (!hasDimmers) {
            return dimmedLevels;
        }
        LongList sources = new LongArrayList();
        LongList relays = new LongArrayList();
        emitting.forEach(pos -> (nodeAt(pos).descriptor().isSource() ? sources : relays).add(pos));
        spreadLevels(sources);
        // A relay passes on what arrives at its supply. If that is gone, it still emits power until it turns off.
        relays.removeIf(pos -> nodeAt(pos).leavingLevel != 0);
        spreadLevels(relays);
        poweredInputs.keySet().forEach(pos -> {
            int level = nodeAt(pos).arrivingLevel;
            if (level != PowerLevel.FULL) {
                dimmedLevels.put(pos, level);
            }
        });
        return dimmedLevels;
    }

    /**
     * Spreads the levels from emitters with full power through the energized nodes. A level never rises on the way, so when
     * the nodes with the highest one come first, each of them is reached with its final level right away.
     */
    private void spreadLevels(LongList emitters) {
        NavigableMap<Integer, LongList> waiting = new TreeMap<>(Comparator.reverseOrder());
        emitters.forEach(pos -> nodeAt(pos).leavingLevel = PowerLevel.FULL);
        waiting.put(PowerLevel.FULL, new LongArrayList(emitters));
        while (!waiting.isEmpty()) {
            int level = waiting.firstKey();
            LongList positions = waiting.get(level);
            // Nodes with the same level are added to the end while this runs.
            for (int next = 0; next < positions.size(); next++) {
                spreadLevel(positions.getLong(next), level, waiting);
            }
            waiting.remove(level);
        }
    }

    private void spreadLevel(long pos, int level, NavigableMap<Integer, LongList> waiting) {
        if (nodeAt(pos).leavingLevel != level) {
            return; // Reached again with a higher level since it was added.
        }
        int outputs = nodeAt(pos).descriptor().outputs();
        for (int i = 0; i < Face.COUNT; i++) {
            Face face = Face.byIndex(i);
            if ((outputs & face.bit()) == 0) {
                continue;
            }
            long next = PackedPos.offset(pos, face);
            Face input = face.opposite();
            NodeDescriptor descriptor = connectedNode(next, face);
            if (descriptor == null) {
                continue;
            }
            Node node = nodeAt(next);
            node.arrivingLevel = Math.max(node.arrivingLevel, level);
            if (!passesOn(next, descriptor, input)) {
                continue;
            }
            int leaving = PowerLevel.behind(level, descriptor.percent());
            if (leaving > node.leavingLevel) {
                node.leavingLevel = leaving;
                waiting.computeIfAbsent(leaving, key -> new LongArrayList()).add(next);
            }
        }
    }

    private Long2LongOpenHashMap traceFlows(LongCollection meters, CircuitBuilder circuits, FlowTracer flows) {
        meters.forEach(pos -> {
            if (hops.containsKey(pos)) {
                int number = nodeAt(pos).number;
                flows.addMeter(circuits.circuitOf(number), number);
            }
        });
        Long2LongOpenHashMap result = new Long2LongOpenHashMap();
        flows.trace(circuits.size(), circuits::circuitOf, (number, watts) -> result.put(circuits.position(number), watts));
        return result;
    }

    private LongList findReachableBoosters(LongList sources) {
        LongList boosters = new LongArrayList();
        LongOpenHashSet seen = new LongOpenHashSet(sources);
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        sources.forEach(queue::enqueue);
        while (!queue.isEmpty()) {
            Node from = nodeAt(queue.firstLong());
            long pos = queue.dequeueLong();
            int outputs = from.descriptor().outputs();
            for (int i = 0; i < Face.COUNT; i++) {
                Face face = Face.byIndex(i);
                if ((outputs & face.bit()) == 0) {
                    continue;
                }
                long next = PackedPos.offset(pos, face);
                NodeDescriptor node = connectedNode(next, face);
                if (node != null && node.conducting() && seen.add(next)) {
                    queue.enqueue(next);
                    if (node.boosting()) {
                        boosters.add(next);
                        hops.put(next, 0);
                    }
                }
            }
        }
        return boosters;
    }

    /**
     * Spreads power from sources that have hop count 0.
     *
     * <p>A booster restarts the count, so a node can be reached again with a smaller count, which may bring more nodes
     * into range. Always continuing at the node with the smallest count keeps that rare: a chain of boosters is followed
     * to its end before power spreads far from any of them.
     */
    private void spread(LongList sources) {
        HopQueue queue = new HopQueue();
        sources.forEach(pos -> queue.add(pos, 0));
        while (!queue.isEmpty()) {
            int count = queue.smallestHops();
            long pos = queue.removeFirst();
            if (hops.get(pos) != count) {
                continue; // Reached again with a smaller count since it was queued.
            }
            int outputs = nodeAt(pos).descriptor().outputs();
            for (int i = 0; i < Face.COUNT; i++) {
                Face face = Face.byIndex(i);
                if ((outputs & face.bit()) == 0) {
                    continue;
                }
                long next = PackedPos.offset(pos, face);
                NodeDescriptor node = connectedNode(next, face);
                if (node == null || !node.conducting()) {
                    continue;
                }
                int newHops = node.boosting() ? 0 : count + 1;
                if (maxRange != UNLIMITED_RANGE && newHops > maxRange) {
                    continue;
                }
                int oldHops = hops.get(next);
                if (oldHops == Evaluation.NOT_ENERGIZED || newHops < oldHops) {
                    hops.put(next, newHops);
                    queue.add(next, newHops);
                }
            }
        }
    }

    /** Positions waiting to be processed, those with the smallest hop count first. */
    private static final class HopQueue {
        /** The positions for each hop count. */
        private final List<LongArrayFIFOQueue> positions = new ArrayList<>();
        /** The hop counts that have positions waiting, each of them once. */
        private final IntHeapPriorityQueue waiting = new IntHeapPriorityQueue();

        void add(long pos, int hops) {
            while (positions.size() <= hops) {
                positions.add(new LongArrayFIFOQueue());
            }
            LongArrayFIFOQueue queue = positions.get(hops);
            if (queue.isEmpty()) {
                waiting.enqueue(hops);
            }
            queue.enqueue(pos);
        }

        boolean isEmpty() {
            return waiting.isEmpty();
        }

        int smallestHops() {
            return waiting.firstInt();
        }

        long removeFirst() {
            LongArrayFIFOQueue queue = positions.get(waiting.firstInt());
            long pos = queue.dequeueLong();
            if (queue.isEmpty()) {
                waiting.dequeueInt();
            }
            return pos;
        }
    }

    /** Also puts the nodes into circuits if {@code circuits} is not null, and notes the connections for {@code flows}. */
    private Long2IntOpenHashMap findPoweredInputs(@Nullable CircuitBuilder circuits, @Nullable FlowTracer flows) {
        Long2IntOpenHashMap poweredInputs = new Long2IntOpenHashMap();
        for (LongIterator it = hops.keySet().iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            Node node = nodeAt(pos);
            int outputs = node.descriptor().outputs();
            if (circuits != null) {
                numberOf(circuits, pos, node);
            }
            for (int i = 0; i < Face.COUNT; i++) {
                Face face = Face.byIndex(i);
                if ((outputs & face.bit()) == 0) {
                    continue;
                }
                long next = PackedPos.offset(pos, face);
                Node nextNode = nodeAt(next);
                NodeDescriptor descriptor = nextNode.descriptor();
                if (descriptor != null && descriptor.accepts(face.opposite())) {
                    int input = face.opposite().bit();
                    poweredInputs.mergeInt(next, input, (a, b) -> a | b);
                    // A conducting node without power is out of range, so the circuit ends in front of it. An outlet still
                    // supplies its appliances then.
                    if (circuits != null && (descriptor.circuitInputs() & input) != 0
                            && (!descriptor.conducting() || descriptor.isOutlet() || maxRange == UNLIMITED_RANGE || hops.containsKey(next))) {
                        int from = numberOf(circuits, pos, node);
                        int to = numberOf(circuits, next, nextNode);
                        circuits.connect(from, to);
                        if (flows != null) {
                            flows.connect(from, to);
                        }
                    }
                } else if (nextNode == Node.NOT_LOADED) {
                    unloadedFrontier.add(next);
                }
            }
        }
        return poweredInputs;
    }

    private static int numberOf(CircuitBuilder circuits, long pos, Node node) {
        if (node.number == Node.NO_NUMBER) {
            node.number = circuits.add(pos);
        }
        return node.number;
    }

    /** Returns the node at {@code pos} if power that leaves its neighbour through {@code face} can enter it. */
    @Nullable
    private NodeDescriptor connectedNode(long pos, Face face) {
        NodeDescriptor node = nodeAt(pos).descriptor();
        return node != null && node.accepts(face.opposite()) ? node : null;
    }

    private Node nodeAt(long pos) {
        Node node = nodes.get(pos);
        if (node == null) {
            if (!lookup.isLoaded(pos)) {
                node = Node.NOT_LOADED;
            } else {
                NodeDescriptor descriptor = lookup.node(pos);
                node = descriptor == null ? Node.NONE : new Node(descriptor);
                hasDimmers |= descriptor != null && descriptor.percent() < NodeDescriptor.ALL_POWER;
                if (descriptor != null && descriptor.isStorage()) {
                    storages.add(pos);
                }
            }
            nodes.put(pos, node);
        }
        return node;
    }
}
