package io.github.michaeljbigelow.electricitypower.power.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Applies the rules of the contract literally, over and over, until nothing changes. Slow, but easy to trust. */
final class ReferenceEvaluator {
    private ReferenceEvaluator() {
    }

    private record Output(long pos, Face face) {
    }

    static Map<Long, Integer> hops(TestNetwork network, List<Long> emitters, int maxRange) {
        Map<Long, Integer> hops = new HashMap<>();
        run(network, emitters, maxRange, hops, new HashMap<>());
        return hops;
    }

    /** The outputs with power, by position, as {@link Face#bit() bits}. */
    static Map<Long, Integer> poweredOutputs(TestNetwork network, List<Long> emitters, int maxRange) {
        Map<Output, Integer> outputs = new HashMap<>();
        run(network, emitters, maxRange, new HashMap<>(), outputs);
        Map<Long, Integer> result = new HashMap<>();
        outputs.keySet().forEach(output -> result.merge(output.pos(), output.face().bit(), (a, b) -> a | b));
        return result;
    }

    /** @param outputs counted for each output, because power does not leave an outlet on all sides */
    private static void run(TestNetwork network, List<Long> emitters, int maxRange, Map<Long, Integer> hops,
            Map<Output, Integer> outputs) {
        for (long pos : emitters) {
            hops.put(pos, 0);
            addOutputs(outputs, pos, network.node(pos).outputs(), 0);
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Output output : List.copyOf(outputs.keySet())) {
                long next = PackedPos.offset(output.pos(), output.face());
                Face input = output.face().opposite();
                NodeDescriptor to = network.node(next);
                if (to == null || !to.conducting() || !to.accepts(input)) {
                    continue;
                }
                int count = to.boosting() ? 0 : outputs.get(output) + 1;
                if (maxRange > 0 && count > maxRange) {
                    continue;
                }
                hops.merge(next, count, Math::min);
                changed |= addOutputs(outputs, next, to.outputsFor(input), count);
            }
        }
    }

    private static boolean addOutputs(Map<Output, Integer> outputs, long pos, int faces, int count) {
        boolean changed = false;
        for (Face face : Face.values()) {
            Output output = new Output(pos, face);
            if ((faces & face.bit()) != 0 && count < outputs.getOrDefault(output, Integer.MAX_VALUE)) {
                outputs.put(output, count);
                changed = true;
            }
        }
        return changed;
    }
}
