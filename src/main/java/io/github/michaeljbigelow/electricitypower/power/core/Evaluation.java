package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;

/** The result of {@link PowerEvaluator#evaluate}: which nodes have power. It does not change afterwards. */
public final class Evaluation {
    /** Returned by {@link #hops} for a node without power. */
    public static final int NOT_ENERGIZED = -1;
    /** The result for a network without any emitter. */
    public static final Evaluation EMPTY =
            new Evaluation(new Long2IntOpenHashMap(), new Long2IntOpenHashMap(), new LongOpenHashSet());

    private final Long2IntMap hops;
    private final Long2IntMap poweredInputs;
    private final LongSet unloadedFrontier;

    Evaluation(Long2IntOpenHashMap hops, Long2IntOpenHashMap poweredInputs, LongOpenHashSet unloadedFrontier) {
        hops.defaultReturnValue(NOT_ENERGIZED);
        this.hops = Long2IntMaps.unmodifiable(hops);
        this.poweredInputs = Long2IntMaps.unmodifiable(poweredInputs);
        this.unloadedFrontier = LongSets.unmodifiable(unloadedFrontier);
    }

    /** Whether the node emits power or passes it on. Always false for a pure receiver. */
    public boolean isEnergized(long pos) {
        return hops.containsKey(pos);
    }

    /** How many wires power has crossed since the last emitter or booster, or {@link #NOT_ENERGIZED}. */
    public int hops(long pos) {
        return hops.get(pos);
    }

    /** The input faces that power arrives at, as {@link Face#bit() bits}. */
    public int poweredInputs(long pos) {
        return poweredInputs.get(pos);
    }

    /** The positions of all energized nodes. */
    public LongSet energized() {
        return hops.keySet();
    }

    /** The positions of all nodes with at least one powered input, including receivers. */
    public LongSet withPoweredInputs() {
        return poweredInputs.keySet();
    }

    /** Positions that power would flow into if they were loaded. Evaluate again when one of them loads. */
    public LongSet unloadedFrontier() {
        return unloadedFrontier;
    }

    /** Two evaluations are equal if they say the same about every position. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Evaluation that && hops.equals(that.hops) && poweredInputs.equals(that.poweredInputs)
                && unloadedFrontier.equals(that.unloadedFrontier);
    }

    @Override
    public int hashCode() {
        return 31 * hops.hashCode() + poweredInputs.hashCode();
    }

    @Override
    public String toString() {
        return "Evaluation[hops=" + hops + ", poweredInputs=" + poweredInputs + ", unloaded=" + unloadedFrontier + "]";
    }
}
