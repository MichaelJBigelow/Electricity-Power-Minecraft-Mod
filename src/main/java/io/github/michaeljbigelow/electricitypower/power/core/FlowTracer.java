package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Works out how many watts flow through single nodes, for the Power Meter.
 *
 * <p>Every source of a circuit covers the same part of its supply, and its power takes the shortest way to each appliance.
 * Equally short ways share it. See the rule about the power flow in {@code docs/power-network.md}.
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

    /** Passes the number of every meter and the watts that flow through it to {@code result}. */
    void trace(int nodeCount, FlowConsumer result) {
        makeRoomFor(nodeCount);
        Calculation calculation = new Calculation();
        for (CircuitParts circuit : circuits.values()) {
            if (!circuit.meters.isEmpty()) {
                calculation.run(circuit, result);
            }
        }
    }

    @FunctionalInterface
    interface FlowConsumer {
        void accept(int number, long watts);
    }

    /** Everything that is worked out about the nodes. No node is in two circuits, so all circuits share the arrays. */
    private final class Calculation {
        /** What the appliances at each receiver use. One at several receivers takes the same from each of them. */
        private final double[] loads = new double[targets.size()];
        /** For each node, the weights of all sources that reach it, and how many these are. */
        private final double[] reachingWeights = new double[targets.size()];
        private final int[] reachingSources = new int[targets.size()];

        /** How far each node is from the current source. */
        private final int[] distances = new int[targets.size()];
        /** From how many nodes the shortest ways from the current source lead into each node. */
        private final int[] waysIn = new int[targets.size()];
        /** The nodes that the current source reaches, the closest ones first. */
        private final IntArrayList reached = new IntArrayList();

        /** What flows through each node, and through a meter towards {@link #forward}. */
        private final double[] throughput = new double[targets.size()];
        private final double[] netFlow = new double[targets.size()];
        /** For each meter, one of the two nodes next to it, so that power in opposite directions cancels out. */
        private final int[] forward = new int[targets.size()];

        Calculation() {
            Arrays.fill(distances, NOT_REACHED);
            Arrays.fill(forward, NOT_REACHED);
        }

        void run(CircuitParts circuit, FlowConsumer result) {
            for (Appliance appliance : circuit.appliances.values()) {
                for (int receiver : appliance.receivers) {
                    loads[receiver] += appliance.load / appliance.receivers.size();
                }
            }
            if (!circuit.appliances.isEmpty()) {
                for (int i = 0; i < circuit.sources.size(); i++) {
                    findWays(circuit.sources.getInt(i));
                    for (int j = 0; j < reached.size(); j++) {
                        int node = reached.getInt(j);
                        reachingWeights[node] += weight(circuit, i);
                        reachingSources[node]++;
                    }
                }
                for (int i = 0; i < circuit.sources.size(); i++) {
                    findWays(circuit.sources.getInt(i));
                    followBack(weight(circuit, i));
                }
            }
            for (int meter : circuit.meters) {
                result.accept(meter, Math.round(Math.abs(netFlow[meter]) + ROUNDING_ERROR));
            }
        }

        /** The share of a source compared to the others. Next to an unlimited one, all others do not matter. */
        private static double weight(CircuitParts circuit, int source) {
            double supply = circuit.supplies.get(source);
            return !circuit.isUnlimited ? supply : Double.isInfinite(supply) ? 1 : 0;
        }

        /** Finds the shortest ways from a source to all nodes. */
        private void findWays(int source) {
            for (int i = 0; i < reached.size(); i++) {
                int node = reached.getInt(i);
                distances[node] = NOT_REACHED;
                waysIn[node] = 0;
                throughput[node] = 0;
            }
            reached.clear();
            reached.add(source);
            distances[source] = 0;
            for (int i = 0; i < reached.size(); i++) {
                int node = reached.getInt(i);
                IntArrayList nodeTargets = targets.get(node);
                for (int j = 0; j < nodeTargets.size(); j++) {
                    int next = nodeTargets.getInt(j);
                    if (distances[next] == NOT_REACHED) {
                        distances[next] = distances[node] + 1;
                        reached.add(next);
                    }
                    if (distances[next] == distances[node] + 1) {
                        waysIn[next]++;
                    }
                }
            }
        }

        /** Adds up what the source delivers, from the most distant nodes back to the source. */
        private void followBack(double weight) {
            for (int i = reached.size() - 1; i >= 0; i--) {
                int node = reached.getInt(i);
                // Sources without any supply share the load if there are no others.
                double share = reachingWeights[node] > 0 ? weight / reachingWeights[node] : 1.0 / reachingSources[node];
                double passedOn = 0;
                IntArrayList nodeTargets = targets.get(node);
                for (int j = 0; j < nodeTargets.size(); j++) {
                    int next = nodeTargets.getInt(j);
                    if (distances[next] == distances[node] + 1) {
                        double flow = throughput[next] / waysIn[next];
                        passedOn += flow;
                        if (forward[node] == NOT_REACHED) {
                            forward[node] = next;
                        }
                        netFlow[node] += forward[node] == next ? flow : -flow;
                    }
                }
                throughput[node] = passedOn + loads[node] * share;
            }
        }
    }
}
