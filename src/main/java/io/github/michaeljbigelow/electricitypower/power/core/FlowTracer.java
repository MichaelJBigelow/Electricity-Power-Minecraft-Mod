package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Works out how many watts flow through single nodes, for the Power Meter.
 *
 * <p>Every source of a circuit covers the same part of its supply, and its power takes the shortest way to each appliance.
 * Equally short ways share it. See the rule about the power flow in {@code docs/power-network.md}.
 *
 * <p>A {@link FlowGraph} makes the circuit smaller first, because this looks for the ways of one source after the other.
 *
 * <p>The nodes have the same numbers as in the {@link CircuitBuilder}.
 */
final class FlowTracer {
    private static final int NOT_REACHED = -1;
    /** Makes sure that the order of the additions does not decide how half a watt is rounded. */
    private static final double ROUNDING_ERROR = 1e-6;

    /** For each node, the nodes that it passes power to. */
    private final List<IntArrayList> targets = new ArrayList<>();
    private final Int2ObjectMap<CircuitParts> circuits = new Int2ObjectOpenHashMap<>();

    /** What is known about one circuit. */
    private static final class CircuitParts {
        final IntList meters = new IntArrayList();
        final IntList sources = new IntArrayList();
        final List<Double> supplies = new ArrayList<>();
        /** The receivers of each appliance, by its position. */
        final Long2ObjectMap<Appliance> appliances = new Long2ObjectOpenHashMap<>();
        boolean isUnlimited;

        void addTo(FlowGraph graph) {
            meters.forEach(graph::addMeter);
            // One at several receivers takes the same from each of them.
            appliances.values().forEach(appliance ->
                    appliance.receivers.forEach(number -> graph.addLoad(number, appliance.load / appliance.receivers.size())));
            for (int i = 0; i < sources.size(); i++) {
                graph.addSource(sources.getInt(i), weight(supplies.get(i)));
            }
        }

        /** The share of a source compared to the others. Next to an unlimited one, all others do not matter. */
        private double weight(double supply) {
            return !isUnlimited ? supply : Double.isInfinite(supply) ? 1 : 0;
        }
    }

    private static final class Appliance {
        /** The biggest one, if it is dimmed differently at its receivers. */
        double load;
        final IntList receivers = new IntArrayList(1);
    }

    /** Notes that power leaves the first node into the second one. */
    void connect(int from, int to) {
        makeRoomFor(Math.max(from, to) + 1);
        targets.get(from).add(to);
    }

    private void makeRoomFor(int nodeCount) {
        while (targets.size() < nodeCount) {
            targets.add(new IntArrayList(2));
        }
    }

    // The number of the circuit is the same for all of its nodes. It is only known after everything is connected.

    void addMeter(int circuit, int number) {
        partsOf(circuit).meters.add(number);
    }

    void addSource(int circuit, int number, long supply) {
        CircuitParts parts = partsOf(circuit);
        parts.sources.add(number);
        parts.supplies.add(supply == Circuit.UNLIMITED ? Double.POSITIVE_INFINITY : (double) supply);
        parts.isUnlimited |= supply == Circuit.UNLIMITED;
    }

    /** Adds a storage that supplies some of the power. Unlike a generator, it only gives what the others are short of. */
    void addSupplier(int circuit, int number, double watts) {
        CircuitParts parts = partsOf(circuit);
        parts.sources.add(number);
        parts.supplies.add(watts);
    }

    void addLoad(int circuit, int receiver, long appliance, double load) {
        if (load != 0) {
            Appliance known = partsOf(circuit).appliances.computeIfAbsent(appliance, key -> new Appliance());
            known.load = Math.max(known.load, load);
            known.receivers.add(receiver);
        }
    }

    private CircuitParts partsOf(int circuit) {
        return circuits.computeIfAbsent(circuit, key -> new CircuitParts());
    }

    /**
     * Passes the number of every meter and the watts that flow through it to {@code result}. Can only be called once.
     *
     * @param circuitOf returns the number of the circuit of a node
     */
    void trace(int nodeCount, IntUnaryOperator circuitOf, FlowConsumer result) {
        makeRoomFor(nodeCount);
        circuits.values().removeIf(circuit -> circuit.meters.isEmpty());
        FlowGraph graph = new FlowGraph(targets);
        for (int node = 0; node < nodeCount; node++) {
            if (circuits.containsKey(circuitOf.applyAsInt(node))) {
                graph.add(node);
            }
        }
        circuits.values().forEach(circuit -> circuit.addTo(graph));
        graph.simplify();
        Calculation calculation = new Calculation(graph, targets.size());
        calculation.run();
        for (CircuitParts circuit : circuits.values()) {
            for (int meter : circuit.meters) {
                result.accept(meter, calculation.flow(meter));
            }
        }
    }

    @FunctionalInterface
    interface FlowConsumer {
        void accept(int number, long watts);
    }

    /** Everything that is worked out about the nodes. No node is in two circuits, so all circuits are worked out together. */
    private static final class Calculation {
        private final FlowGraph graph;
        /** For each node, the weights of all sources that reach it, and how many these are. */
        private final double[] reachingWeights;
        private final int[] reachingSources;

        /** How far each node is from the current source. */
        private final int[] distances;
        /** Through how many connections the shortest ways from the current source lead into each node. */
        private final int[] waysIn;
        /** The nodes that the current source reaches, the closest ones first. */
        private final IntArrayList reached = new IntArrayList();
        /** The nodes to go on from that were found through a connection of length 1. The closest ones come first on their own. */
        private final IntArrayFIFOQueue waiting = new IntArrayFIFOQueue();
        /** The same for longer connections, with the distance in the upper half. */
        private final LongHeapPriorityQueue waitingFar = new LongHeapPriorityQueue();

        private final double[] throughput;
        /** What leaves each node through its first connection, minus what leaves through the others. */
        private final double[] netFlow;

        Calculation(FlowGraph graph, int nodeCount) {
            this.graph = graph;
            reachingWeights = new double[nodeCount];
            reachingSources = new int[nodeCount];
            distances = new int[nodeCount];
            Arrays.fill(distances, NOT_REACHED);
            waysIn = new int[nodeCount];
            throughput = new double[nodeCount];
            netFlow = new double[nodeCount];
        }

        void run() {
            IntList sources = graph.sources();
            for (int source : sources) {
                findWays(source);
                for (int i = 0; i < reached.size(); i++) {
                    int node = reached.getInt(i);
                    reachingWeights[node] += graph.weight(source);
                    reachingSources[node] += graph.sourceCount(source);
                }
            }
            for (int source : sources) {
                findWays(source);
                followBack(source);
            }
        }

        long flow(int meter) {
            return Math.round(Math.abs(netFlow[meter]) + ROUNDING_ERROR);
        }

        /** Finds the shortest ways from a node with sources to all nodes. */
        private void findWays(int source) {
            for (int i = 0; i < reached.size(); i++) {
                int node = reached.getInt(i);
                distances[node] = NOT_REACHED;
                waysIn[node] = 0;
                throughput[node] = 0;
            }
            reached.clear();
            distances[source] = 0;
            waiting.enqueue(source);
            for (int node = nextWaiting(); node != FlowGraph.NONE; node = nextWaiting()) {
                reached.add(node);
                IntArrayList nodeTargets = graph.targets(node);
                IntArrayList nodeLengths = graph.lengths(node);
                for (int i = 0; i < nodeTargets.size(); i++) {
                    int next = nodeTargets.getInt(i);
                    int length = nodeLengths.getInt(i);
                    int distance = distances[node] + length;
                    if (distances[next] == NOT_REACHED || distance < distances[next]) {
                        distances[next] = distance;
                        waysIn[next] = 1;
                        if (length == 1) {
                            waiting.enqueue(next);
                        } else {
                            waitingFar.enqueue((long) distance << Integer.SIZE | next);
                        }
                    } else if (distance == distances[next]) {
                        waysIn[next]++;
                    }
                }
            }
        }

        /** Takes out the closest node to go on from, or returns {@link FlowGraph#NONE}. */
        private int nextWaiting() {
            while (!waitingFar.isEmpty()) {
                long far = waitingFar.firstLong();
                int distance = (int) (far >> Integer.SIZE);
                if (!waiting.isEmpty() && distances[waiting.firstInt()] <= distance) {
                    break;
                }
                waitingFar.dequeueLong();
                // Otherwise, there was a shorter way.
                if (distances[(int) far] == distance) {
                    return (int) far;
                }
            }
            return waiting.isEmpty() ? FlowGraph.NONE : waiting.dequeueInt();
        }

        /** Adds up what the source delivers, from the most distant nodes back to the source. */
        private void followBack(int source) {
            for (int i = reached.size() - 1; i >= 0; i--) {
                int node = reached.getInt(i);
                // Sources without any supply share the load if there are no others.
                double share = reachingWeights[node] > 0
                        ? graph.weight(source) / reachingWeights[node] : (double) graph.sourceCount(source) / reachingSources[node];
                double passedOn = 0;
                IntArrayList nodeTargets = graph.targets(node);
                IntArrayList nodeLengths = graph.lengths(node);
                for (int j = 0; j < nodeTargets.size(); j++) {
                    int next = nodeTargets.getInt(j);
                    if (distances[next] == distances[node] + nodeLengths.getInt(j)) {
                        double flow = throughput[next] / waysIn[next];
                        passedOn += flow;
                        netFlow[node] += j == 0 ? flow : -flow;
                    }
                }
                throughput[node] = passedOn + graph.load(node) * share;
            }
        }
    }
}
