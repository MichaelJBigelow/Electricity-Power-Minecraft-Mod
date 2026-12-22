package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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

    /** Either a node, or one of the two reasons why there is none. */
    private record Node(@Nullable NodeDescriptor descriptor) {
        static final Node NONE = new Node(null);
        static final Node NOT_LOADED = new Node(null);
    }

    private PowerEvaluator(NodeLookup lookup, int maxRange) {
        this.lookup = lookup;
        this.maxRange = maxRange;
        this.hops.defaultReturnValue(Evaluation.NOT_ENERGIZED);
    }

    /**
     * Computes the state of the whole network from scratch.
     *
     * @param lookup what is at each position; it must not change during the call
     * @param emitters where the emitting nodes are; positions without an emitting node are ignored
     * @param maxRange how many nodes power can cross before it needs a booster, or {@link #UNLIMITED_RANGE}
     */
    public static Evaluation evaluate(NodeLookup lookup, LongCollection emitters, int maxRange) {
        if (maxRange < 0) {
            throw new IllegalArgumentException("Negative range: " + maxRange);
        }
        return new PowerEvaluator(lookup, maxRange).run(emitters);
    }

    private Evaluation run(LongCollection emitters) {
        LongList sources = new LongArrayList();
        for (LongIterator it = emitters.iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            NodeDescriptor node = nodeAt(pos).descriptor();
            if (node != null && node.emitting() && hops.put(pos, 0) == Evaluation.NOT_ENERGIZED) {
                sources.add(pos);
            }
        }

        // Spread power from the emitters. Boosters found on the way are energized too, and count as new sources because
        // they restart the hop count. A node can be reached again from a booster with a smaller count, which may bring
        // more nodes into range, so repeat until no new boosters turn up.
        if (maxRange == UNLIMITED_RANGE) {
            // The range does not decide what is energized, so find all boosters first and count hops only once.
            sources.addAll(findReachableBoosters(sources));
        }
        while (!sources.isEmpty()) {
            sources = spread(sources);
        }
        return new Evaluation(hops, findPoweredInputs(), unloadedFrontier);
    }

    private LongList findReachableBoosters(LongList sources) {
        LongList boosters = new LongArrayList();
        LongOpenHashSet seen = new LongOpenHashSet(sources);
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        sources.forEach(queue::enqueue);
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

    /** Spreads power from sources that have hop count 0 and returns the boosters that were energized by it. */
    private LongList spread(LongList sources) {
        LongList boosters = new LongArrayList();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        sources.forEach(queue::enqueue);
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int nextHops = hops.get(pos) + 1;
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
                int oldHops = hops.get(next);
                if (node.boosting()) {
                    if (oldHops == Evaluation.NOT_ENERGIZED) {
                        hops.put(next, 0);
                        boosters.add(next);
                    }
                } else if ((maxRange == UNLIMITED_RANGE || nextHops <= maxRange)
                        && (oldHops == Evaluation.NOT_ENERGIZED || nextHops < oldHops)) {
                    hops.put(next, nextHops);
                    queue.enqueue(next);
                }
            }
        }
        return boosters;
    }

    private Long2IntOpenHashMap findPoweredInputs() {
        Long2IntOpenHashMap poweredInputs = new Long2IntOpenHashMap();
        for (LongIterator it = hops.keySet().iterator(); it.hasNext(); ) {
            long pos = it.nextLong();
            int outputs = nodeAt(pos).descriptor().outputs();
            for (int i = 0; i < Face.COUNT; i++) {
                Face face = Face.byIndex(i);
                if ((outputs & face.bit()) == 0) {
                    continue;
                }
                long next = PackedPos.offset(pos, face);
                if (connectedNode(next, face) != null) {
                    int input = face.opposite().bit();
                    poweredInputs.mergeInt(next, input, (a, b) -> a | b);
                } else if (nodeAt(next) == Node.NOT_LOADED) {
                    unloadedFrontier.add(next);
                }
            }
        }
        return poweredInputs;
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
            }
            nodes.put(pos, node);
        }
        return node;
    }
}
