package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The nodes of the circuits that the {@link FlowTracer} looks at, and the connections between them.
 *
 * <p>To look for the ways of every source takes long in a big circuit. {@link #simplify()} makes it smaller, but never changes
 * what flows through the meters:
 *
 * <ul>
 *   <li>A loop without meters, such as a field of generators, becomes a single node, if only single lines lead away from it.
 *   <li>Everything that hangs on a single node, such as a branch with lamps, becomes a part of that node.
 *   <li>A line of wires between two nodes becomes one long connection.
 * </ul>
 */
final class FlowGraph {
    static final int NONE = -1;

    private final IntArrayList nodes = new IntArrayList();
    /** For each node, the nodes that it passes power to, and how long the connection to each of them is. */
    private final List<IntArrayList> targets;
    private final IntArrayList[] lengths;
    /** For each node, the nodes that it gets power from. */
    private final IntArrayList[] origins;

    private final boolean[] isMeter;
    /** What the appliances at each node use. */
    private final double[] loads;
    /** For each node, the weights of all sources that are a part of it, and how many these are. */
    private final double[] weights;
    private final int[] sourceCounts;

    /** @param targets for each node, the nodes that it passes power to; the graph changes these lists */
    FlowGraph(List<IntArrayList> targets) {
        this.targets = targets;
        lengths = new IntArrayList[targets.size()];
        origins = new IntArrayList[targets.size()];
        isMeter = new boolean[targets.size()];
        loads = new double[targets.size()];
        weights = new double[targets.size()];
        sourceCounts = new int[targets.size()];
    }

    /** Adds a node. All nodes that are connected to it have to be added too. */
    void add(int node) {
        nodes.add(node);
        IntArrayList nodeTargets = targets.get(node);
        lengths[node] = new IntArrayList(nodeTargets.size());
        for (int i = 0; i < nodeTargets.size(); i++) {
            lengths[node].add(1);
            originsOf(nodeTargets.getInt(i)).add(node);
        }
        originsOf(node);
    }

    private IntArrayList originsOf(int node) {
        if (origins[node] == null) {
            origins[node] = new IntArrayList(2);
        }
        return origins[node];
    }

    void addMeter(int node) {
        isMeter[node] = true;
    }

    void addLoad(int node, double load) {
        loads[node] += load;
    }

    void addSource(int node, double weight) {
        weights[node] += weight;
        sourceCounts[node]++;
    }

    IntArrayList targets(int node) {
        return targets.get(node);
    }

    IntArrayList lengths(int node) {
        return lengths[node];
    }

    double load(int node) {
        return loads[node];
    }

    double weight(int node) {
        return weights[node];
    }

    int sourceCount(int node) {
        return sourceCounts[node];
    }

    /** All nodes with sources. */
    IntArrayList sources() {
        IntArrayList sources = new IntArrayList();
        for (int i = 0; i < nodes.size(); i++) {
            if (sourceCounts[nodes.getInt(i)] > 0) {
                sources.add(nodes.getInt(i));
            }
        }
        return sources;
    }

    /** Call this once, after everything is added. */
    void simplify() {
        joinLoops();
        for (int i = 0; i < nodes.size(); i++) {
            // Without this node, there may be something to simplify at the next one.
            for (int node = nodes.getInt(i); node != NONE; ) {
                node = simplify(node);
            }
        }
    }

    /** Removes a node if the meters do not need it. Returns a node that has fewer connections now, or {@link #NONE}. */
    private int simplify(int node) {
        if (isMeter[node]) {
            return NONE;
        }
        int neighbor = onlyNeighbor(node);
        if (neighbor == NONE) {
            if (loads[node] == 0 && sourceCounts[node] == 0) {
                joinNeighbors(node);
            }
            return NONE;
        }
        // What flows between a meter and the node next to it is just what the meter shows.
        if (isMeter[neighbor]) {
            return NONE;
        }
        // Next to a booster, for example, a source may not get its power out, or an appliance gets none from the others.
        if (targets.get(node).isEmpty() && sourceCounts[node] > 0 || origins[node].isEmpty() && loads[node] != 0) {
            return NONE;
        }
        moveTo(neighbor, node);
        return neighbor;
    }

    /** The node that all connections of a node lead to, or {@link #NONE} if there are several or none. */
    private int onlyNeighbor(int node) {
        IntArrayList to = targets.get(node);
        IntArrayList from = origins[node];
        int neighbor = !to.isEmpty() ? to.getInt(0) : !from.isEmpty() ? from.getInt(0) : NONE;
        for (int i = 0; i < to.size(); i++) {
            if (to.getInt(i) != neighbor) {
                return NONE;
            }
        }
        for (int i = 0; i < from.size(); i++) {
            if (from.getInt(i) != neighbor) {
                return NONE;
            }
        }
        return neighbor;
    }

    /** Makes a node a part of another one, with its sources, its loads and its connections to all others. */
    private void moveTo(int other, int node) {
        IntArrayList to = targets.get(node);
        for (int i = 0; i < to.size(); i++) {
            int target = to.getInt(i);
            if (target != other) {
                targets.get(other).add(target);
                lengths[other].add(lengths[node].getInt(i));
                replace(origins[target], node, other);
            }
        }
        IntArrayList from = origins[node];
        for (int i = 0; i < from.size(); i++) {
            int origin = from.getInt(i);
            if (origin != other) {
                origins[other].add(origin);
                replace(targets.get(origin), node, other);
            }
        }
        for (int i = targets.get(other).size() - 1; i >= 0; i--) {
            if (targets.get(other).getInt(i) == node) {
                removeTarget(other, i);
            }
        }
        origins[other].removeIf(origin -> origin == node);
        loads[other] += loads[node];
        weights[other] += weights[node];
        sourceCounts[other] += sourceCounts[node];
        loads[node] = 0;
        weights[node] = 0;
        sourceCounts[node] = 0;
        disconnect(node);
    }

    private static void replace(IntArrayList connections, int node, int other) {
        connections.set(connections.indexOf(node), other);
    }

    private void removeTarget(int node, int index) {
        targets.get(node).removeInt(index);
        lengths[node].removeInt(index);
    }

    private void disconnect(int node) {
        targets.get(node).clear();
        lengths[node].clear();
        origins[node].clear();
    }

    /** Connects the two nodes next to a node with each other instead, if power flows both ways between all three. */
    private void joinNeighbors(int node) {
        IntArrayList to = targets.get(node);
        IntArrayList from = origins[node];
        if (to.size() != 2 || from.size() != 2 || to.getInt(0) == to.getInt(1)
                || !from.contains(to.getInt(0)) || !from.contains(to.getInt(1))) {
            return;
        }
        int length = lengths[node].getInt(0) + lengths[node].getInt(1);
        for (int i = 0; i < 2; i++) {
            int neighbor = to.getInt(i);
            int other = to.getInt(1 - i);
            lengths[neighbor].set(targets.get(neighbor).indexOf(node), length);
            replace(targets.get(neighbor), node, other);
            replace(origins[neighbor], node, other);
        }
        disconnect(node);
    }

    /**
     * Turns loops without meters into single nodes. Loops that share a connection count as one.
     *
     * <p>All other connections are the only way between their two sides. So the shape of the loop does not matter to the rest of
     * the circuit, as long as power gets from everywhere in the loop to everywhere else in it.
     */
    private void joinLoops() {
        // Follow the connections as far as possible before going back. All others then lead back to a node on the way there.
        IntArrayList order = new IntArrayList(nodes.size());
        int[] places = new int[targets.size()];
        int[] previous = new int[targets.size()];
        Arrays.fill(places, NONE);
        LongArrayList waiting = new LongArrayList();
        for (int i = 0; i < nodes.size(); i++) {
            waiting.push(step(NONE, nodes.getInt(i)));
            while (!waiting.isEmpty()) {
                long step = waiting.popLong();
                int node = (int) step;
                if (places[node] == NONE) {
                    places[node] = order.size();
                    previous[node] = (int) (step >> Integer.SIZE);
                    order.add(node);
                    addSteps(waiting, node, targets.get(node), places);
                    addSteps(waiting, node, origins[node], places);
                }
            }
        }

        // For each node, the first place that it and everything after it is connected to, other than by the way it was found.
        int[] firstPlaces = places.clone();
        for (int i = order.size() - 1; i >= 0; i--) {
            int node = order.getInt(i);
            firstPlaces[node] = Math.min(firstPlaces[node], firstPlace(targets.get(node), places, previous[node]));
            firstPlaces[node] = Math.min(firstPlaces[node], firstPlace(origins[node], places, previous[node]));
            if (previous[node] != NONE) {
                firstPlaces[previous[node]] = Math.min(firstPlaces[previous[node]], firstPlaces[node]);
            }
        }

        // The first node of the loop that each node is in, or the node itself.
        int[] loops = new int[targets.size()];
        boolean[] hasToStay = new boolean[targets.size()];
        for (int i = 0; i < order.size(); i++) {
            int node = order.getInt(i);
            loops[node] = firstPlaces[node] == places[node] ? node : loops[previous[node]];
            hasToStay[loops[node]] |= isMeter[node];
        }
        for (int i = 0; i < order.size(); i++) {
            int node = order.getInt(i);
            IntArrayList to = targets.get(node);
            for (int j = 0; j < to.size(); j++) {
                int target = to.getInt(j);
                hasToStay[loops[node]] |= loops[target] == loops[node] && !origins[node].contains(target);
            }
        }
        for (int i = 0; i < order.size(); i++) {
            int node = order.getInt(i);
            int loop = loops[node];
            if (!hasToStay[loop]) {
                for (int j = targets.get(node).size() - 1; j >= 0; j--) {
                    if (loops[targets.get(node).getInt(j)] == loop) {
                        removeTarget(node, j);
                    }
                }
                origins[node].removeIf(origin -> loops[origin] == loop);
                if (node != loop) {
                    moveTo(loop, node);
                }
            }
        }
    }

    private static long step(int from, int to) {
        return (long) from << Integer.SIZE | to;
    }

    private static void addSteps(LongArrayList steps, int node, IntArrayList neighbors, int[] places) {
        for (int i = 0; i < neighbors.size(); i++) {
            if (places[neighbors.getInt(i)] == NONE) {
                steps.push(step(node, neighbors.getInt(i)));
            }
        }
    }

    private static int firstPlace(IntArrayList neighbors, int[] places, int except) {
        int first = Integer.MAX_VALUE;
        for (int i = 0; i < neighbors.size(); i++) {
            if (neighbors.getInt(i) != except) {
                first = Math.min(first, places[neighbors.getInt(i)]);
            }
        }
        return first;
    }
}
