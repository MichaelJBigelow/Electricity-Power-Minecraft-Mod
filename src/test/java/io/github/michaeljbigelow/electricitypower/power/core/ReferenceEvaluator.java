package io.github.michaeljbigelow.electricitypower.power.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Applies the rules of the contract literally, over and over, until nothing changes. Slow, but easy to trust. */
final class ReferenceEvaluator {
    private ReferenceEvaluator() {
    }

    static Map<Long, Integer> hops(TestNetwork network, List<Long> emitters, int maxRange) {
        Map<Long, Integer> hops = new HashMap<>();
        emitters.forEach(pos -> hops.put(pos, 0));
        boolean changed = true;
        while (changed) {
            changed = false;
            for (long pos : List.copyOf(hops.keySet())) {
                for (Face face : Face.values()) {
                    long next = PackedPos.offset(pos, face);
                    NodeDescriptor from = network.node(pos);
                    NodeDescriptor to = network.node(next);
                    if ((from.outputs() & face.bit()) == 0 || to == null || !to.conducting() || !to.accepts(face.opposite())) {
                        continue;
                    }
                    int count = to.boosting() ? 0 : hops.get(pos) + 1;
                    if (maxRange > 0 && count > maxRange) {
                        continue;
                    }
                    Integer old = hops.get(next);
                    if (old == null || count < old) {
                        hops.put(next, count);
                        changed = true;
                    }
                }
            }
        }
        return hops;
    }

    /**
     * The watts that flow through a meter (rule 10), one source after the other. This works for networks of generators, wires,
     * meters, boosters and outlets.
     */
    static long flow(TestNetwork network, List<Long> sources, long meter) {
        Map<Long, Map<Long, Integer>> distances = new HashMap<>();
        sources.forEach(source -> distances.put(source, distances(network, source)));
        Map<Long, Double> loads = new HashMap<>();
        distances.values().stream().flatMap(reached -> reached.keySet().stream()).distinct().forEach(pos ->
                network.findAppliances(pos, PowerLevel.FULL, (appliance, load) -> loads.put(pos, (double) load)));

        Map<Long, Double> flowByNeighbor = new HashMap<>();
        for (long source : sources) {
            Map<Long, Integer> reached = distances.get(source);
            loads.forEach((pos, load) -> {
                if (reached.containsKey(pos)) {
                    long supply = sources.stream().filter(other -> distances.get(other).containsKey(pos)).mapToLong(network::supply).sum();
                    followBack(network, reached, pos, load * network.supply(source) / supply, meter, flowByNeighbor);
                }
            });
        }
        // What leaves through one side minus what leaves through the other one.
        List<Double> flows = List.copyOf(flowByNeighbor.values());
        return Math.round(Math.abs(flows.isEmpty() ? 0 : flows.size() == 1 ? flows.getFirst() : flows.get(0) - flows.get(1)) + 1e-6);
    }

    /** Follows some watts from {@code pos} back to the source, and notes what goes from the meter to each node next to it. */
    private static void followBack(TestNetwork network, Map<Long, Integer> distances, long pos, double watts, long meter,
            Map<Long, Double> flowByNeighbor) {
        List<Long> origins = distances.keySet().stream()
                .filter(origin -> distances.get(origin) == distances.get(pos) - 1 && targets(network, origin).contains(pos)).toList();
        for (long origin : origins) {
            double part = watts / origins.size();
            if (origin == meter) {
                flowByNeighbor.merge(pos, part, Double::sum);
            }
            followBack(network, distances, origin, part, meter, flowByNeighbor);
        }
    }

    private static Map<Long, Integer> distances(TestNetwork network, long source) {
        Map<Long, Integer> distances = new HashMap<>(Map.of(source, 0));
        List<Long> reached = new ArrayList<>(List.of(source));
        for (int i = 0; i < reached.size(); i++) {
            long pos = reached.get(i);
            for (long next : targets(network, pos)) {
                if (distances.putIfAbsent(next, distances.get(pos) + 1) == null) {
                    reached.add(next);
                }
            }
        }
        return distances;
    }

    /** The nodes that a node passes power to. */
    private static List<Long> targets(TestNetwork network, long pos) {
        List<Long> targets = new ArrayList<>();
        for (Face face : Face.values()) {
            long next = PackedPos.offset(pos, face);
            NodeDescriptor node = network.node(next);
            if ((network.node(pos).outputs() & face.bit()) != 0 && node != null && node.accepts(face.opposite())) {
                targets.add(next);
            }
        }
        return targets;
    }
}
