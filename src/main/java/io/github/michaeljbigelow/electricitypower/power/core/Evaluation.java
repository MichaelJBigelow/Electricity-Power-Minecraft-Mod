package io.github.michaeljbigelow.electricitypower.power.core;

import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMaps;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongMaps;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import org.jspecify.annotations.Nullable;

/** The result of {@link PowerEvaluator#evaluate}: which nodes have power. It does not change afterwards. */
public final class Evaluation {
    /** Returned by {@link #hops} for a node without power. */
    public static final int NOT_ENERGIZED = -1;
    /** The result for a network without any emitter. */
    public static final Evaluation EMPTY =
            new Evaluation(new Long2IntOpenHashMap(), new Long2IntOpenHashMap(), new LongOpenHashSet(),
                    new Long2IntOpenHashMap(), new Long2ObjectOpenHashMap<>(), new Long2LongOpenHashMap(), new Long2DoubleOpenHashMap());

    private final Long2IntMap hops;
    private final Long2IntMap poweredInputs;
    private final LongSet unloadedFrontier;
    /** The levels of the power that arrives at a node, only where a dimmer has lowered them. */
    private final Long2IntMap dimmedLevels;
    private final Long2ObjectMap<Circuit> circuits;
    private final Long2LongMap flows;
    private final Long2DoubleMap storedWatts;

    Evaluation(Long2IntOpenHashMap hops, Long2IntOpenHashMap poweredInputs, LongOpenHashSet unloadedFrontier,
            Long2IntOpenHashMap dimmedLevels, Long2ObjectOpenHashMap<Circuit> circuits, Long2LongOpenHashMap flows,
            Long2DoubleOpenHashMap storedWatts) {
        hops.defaultReturnValue(NOT_ENERGIZED);
        this.hops = Long2IntMaps.unmodifiable(hops);
        this.poweredInputs = Long2IntMaps.unmodifiable(poweredInputs);
        this.unloadedFrontier = LongSets.unmodifiable(unloadedFrontier);
        dimmedLevels.defaultReturnValue(PowerLevel.FULL);
        this.dimmedLevels = Long2IntMaps.unmodifiable(dimmedLevels);
        this.circuits = Long2ObjectMaps.unmodifiable(circuits);
        this.flows = Long2LongMaps.unmodifiable(flows);
        this.storedWatts = Long2DoubleMaps.unmodifiable(storedWatts);
    }

    /** Whether the node emits power or passes it on. Always false for a pure receiver, and for an outlet out of range. */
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

    /**
     * The {@link PowerLevel} of the power that arrives at the node, or 0 if there is none. If it arrives at several inputs, the
     * highest one counts. Always 0 for an emitter without inputs.
     */
    public int level(long pos) {
        return poweredInputs.get(pos) == 0 ? 0 : dimmedLevels.get(pos);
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

    /**
     * The circuit that an energized node or a receiver with power belongs to. Null for all other positions, and if the
     * evaluation was made without circuits.
     */
    @Nullable
    public Circuit circuit(long pos) {
        return circuits.get(pos);
    }

    /**
     * The watts that the appliances of the circuit draw through a meter. That is also the answer if the circuit is
     * overloaded. 0 for all positions that are not a meter, and if the evaluation was made without circuits.
     */
    public long flow(long meter) {
        return flows.get(meter);
    }

    /**
     * The watts that a storage takes in, or that it gives if the number is negative. That is also the answer if the circuit is
     * overloaded. 0 for all positions that are not a storage, and if the evaluation was made without circuits.
     */
    public double storedWatts(long storage) {
        return storedWatts.get(storage);
    }

    /** Two evaluations are equal if they say the same about every position. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Evaluation that && hops.equals(that.hops) && poweredInputs.equals(that.poweredInputs)
                && unloadedFrontier.equals(that.unloadedFrontier) && dimmedLevels.equals(that.dimmedLevels) && circuits.equals(that.circuits)
                && flows.equals(that.flows) && storedWatts.equals(that.storedWatts);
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
