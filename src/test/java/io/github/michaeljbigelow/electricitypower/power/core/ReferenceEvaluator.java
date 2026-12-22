package io.github.michaeljbigelow.electricitypower.power.core;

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
}
