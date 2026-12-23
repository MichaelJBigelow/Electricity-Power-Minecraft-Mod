package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.power.core.Evaluation;
import io.github.michaeljbigelow.electricitypower.power.core.Face;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PackedPos;
import io.github.michaeljbigelow.electricitypower.power.core.PowerEvaluator;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * The power network of one dimension.
 *
 * <p>It is worked out from the blocks in the loaded chunks, at the end of a tick in which something changed. Nothing is
 * saved to disk. It never loads a chunk, and never keeps one loaded.
 */
public final class PowerNetwork {
    private static final Map<ServerLevel, PowerNetwork> NETWORKS = new IdentityHashMap<>();
    /** Stands for "not told anything yet"; every real value is one of {@link #whatToTell}, which is not negative. */
    private static final int NOTHING_TOLD = -1;

    private final ServerLevel level;
    /** The loaded blocks that may emit power or that listen for it. */
    private final Long2ObjectMap<BlockEntity> tracked = new Long2ObjectOpenHashMap<>();
    /** {@link #whatToTell} for each listener when it was last told. */
    private final Long2LongOpenHashMap told = new Long2LongOpenHashMap();
    /** Listeners that still have to be told about a change. */
    private final LongSet listenersToTell = new LongOpenHashSet();
    /** Chunks that are being loaded (true) or unloaded (false), which takes effect some time after it is announced. */
    private final Long2BooleanMap changingChunks = new Long2BooleanOpenHashMap();

    private boolean dirty = true;
    /** Replaces the settings of the server if it is not null. */
    private @Nullable PowerSettings ownSettings;
    /** The settings that the network was last worked out with. */
    private PowerSettings settings = PowerSettings.defaults();
    private Evaluation evaluation = Evaluation.EMPTY;
    /** Whether supply and load were worked out: for the limits, for a Power Meter or for a Power Bank. */
    private boolean measured;
    /** The appliances at outlets with power, and the watts they use. Empty if they were not {@link #measured}. */
    private Long2IntMap applianceLoads = new Long2IntOpenHashMap();
    /** The chunks that contain nodes with power. */
    private LongSet poweredChunks = LongSet.of();
    /** The chunks that power would flow into, or might come from, if they were loaded. */
    private LongSet frontierChunks = LongSet.of();

    private long evaluationCount;
    private long lastEvaluationNanos;

    private PowerNetwork(ServerLevel level) {
        this.level = level;
        told.defaultReturnValue(NOTHING_TOLD);
    }

    public static PowerNetwork get(ServerLevel level) {
        return NETWORKS.computeIfAbsent(level, PowerNetwork::new);
    }

    /** Forgets the network of a dimension that was unloaded. */
    static void remove(ServerLevel level) {
        NETWORKS.remove(level);
    }

    /** Makes this dimension use other settings than the rest of the server, or the same again with null. For tests. */
    public void useSettings(@Nullable PowerSettings settings) {
        ownSettings = settings;
    }

    /** Works the network out again at the end of this tick. */
    public void markDirty() {
        dirty = true;
    }

    /** Tells a listener about its powered inputs again at the end of this tick, even if they did not change. */
    public void tellAgain(BlockPos pos) {
        told.remove(pos.asLong());
        listenersToTell.add(pos.asLong());
    }

    /** Whether a listener has been told about its powered inputs since it was loaded or placed. */
    public boolean wasTold(BlockPos pos) {
        return told.containsKey(pos.asLong());
    }

    /** Call this when a block that may emit power or that listens for it was placed or loaded. */
    public void track(BlockEntity blockEntity) {
        long pos = blockEntity.getBlockPos().asLong();
        tracked.put(pos, blockEntity);
        told.remove(pos);
        dirty = true;
    }

    /**
     * Call this when a block entity that is {@linkplain #track tracked} was removed or unloaded. Does nothing if the
     * dimension is already gone, because block entities are removed after it.
     */
    public static void untrack(ServerLevel level, BlockEntity blockEntity) {
        PowerNetwork network = NETWORKS.get(level);
        long pos = blockEntity.getBlockPos().asLong();
        if (network != null && network.tracked.get(pos) == blockEntity) {
            network.tracked.remove(pos);
            network.told.remove(pos);
            network.listenersToTell.remove(pos);
            network.dirty = true;
        }
    }

    /** Called when a chunk starts to load or unload. Does nothing if the dimension has no network to update yet. */
    static void chunkChanges(ServerLevel level, long chunkPos, boolean loading) {
        PowerNetwork network = NETWORKS.get(level);
        if (network != null) {
            network.changingChunks.put(chunkPos, loading);
        }
    }

    /** Call this when the block in front of an outlet has changed, because it may be or have been an appliance. */
    public void blockInFrontOfOutletChanged(BlockPos outlet, Direction front, BlockState neighborState) {
        if (measured && evaluation.poweredInputs(outlet.asLong()) != 0) {
            int load = neighborState.getBlock() instanceof Appliance appliance
                    && appliance.plugsInto(neighborState, front.getOpposite())
                            ? LevelNodeLookup.dimmed(neighborState, appliance.load(neighborState, settings),
                                    evaluation.level(outlet.asLong())) : 0;
            if (load != applianceLoads.get(outlet.relative(front).asLong())) {
                dirty = true;
            }
        }
    }

    void endTick() {
        checkChangingChunks();
        PowerSettings current = ownSettings != null ? ownSettings : PowerSettings.configured();
        if (dirty || !current.equals(settings)) {
            settings = current;
            evaluate();
        }
        if (!listenersToTell.isEmpty()) {
            tellListeners();
        }
    }

    private void checkChangingChunks() {
        Iterator<Long2BooleanMap.Entry> iterator = changingChunks.long2BooleanEntrySet().iterator();
        while (iterator.hasNext()) {
            Long2BooleanMap.Entry entry = iterator.next();
            long chunkPos = entry.getLongKey();
            boolean loading = entry.getBooleanValue();
            if (loading == (loadedChunk(chunkPos) != null)) {
                iterator.remove();
                if ((loading ? frontierChunks : poweredChunks).contains(chunkPos)) {
                    dirty = true;
                }
            }
        }
    }

    private void evaluate() {
        dirty = false;
        long start = System.nanoTime();
        LevelNodeLookup lookup = new LevelNodeLookup(level, settings);
        LongList meters = new LongArrayList();
        tracked.forEach((pos, blockEntity) -> {
            if (blockEntity.getBlockState().getBlock() instanceof PowerMeterBlock) {
                meters.add(pos);
            }
        });
        boolean hasBanks = tracked.values().stream()
                .anyMatch(blockEntity -> blockEntity.getBlockState().getBlock() instanceof PowerBankBlock);
        measured = settings.limits() || !meters.isEmpty() || hasBanks;
        evaluation = PowerEvaluator.evaluate(lookup, tracked.keySet(), settings.maxRange(), measured ? lookup : null, meters);
        applianceLoads = lookup.applianceLoads();
        lastEvaluationNanos = System.nanoTime() - start;
        evaluationCount++;

        poweredChunks = new LongOpenHashSet();
        evaluation.energized().forEach(pos -> poweredChunks.add(chunkOf(pos)));
        evaluation.withPoweredInputs().forEach(pos -> poweredChunks.add(chunkOf(pos)));
        applianceLoads.keySet().forEach(pos -> poweredChunks.add(chunkOf(pos)));
        frontierChunks = new LongOpenHashSet(lookup.missingChunks());
        evaluation.unloadedFrontier().forEach(pos -> frontierChunks.add(chunkOf(pos)));

        tracked.forEach((pos, blockEntity) -> {
            // A chunk that is given up keeps its block entities for a while, and may be used again without loading them.
            if (loadedChunk(chunkOf(pos)) == null) {
                frontierChunks.add(chunkOf(pos));
            }
            if (blockEntity.getBlockState().getBlock() instanceof PowerListener) {
                listenersToTell.add(pos);
            }
        });
    }

    private void tellListeners() {
        for (long pos : listenersToTell.toLongArray()) {
            long whatToTell = whatToTell(pos);
            if (!tracked.containsKey(pos) || told.get(pos) == whatToTell) {
                listenersToTell.remove(pos);
                continue;
            }
            // Listeners usually change their block, which updates the blocks around it. At the edge of the loaded area
            // that would load the next chunk, so such a listener waits until its neighbours are there.
            LevelChunk chunk = loadedChunk(chunkOf(pos));
            if (chunk == null || !level.getChunkSource().isPositionTicking(chunkOf(pos))) {
                continue;
            }
            listenersToTell.remove(pos);
            BlockPos blockPos = BlockPos.of(pos);
            BlockState state = chunk.getBlockState(blockPos);
            if (state.getBlock() instanceof PowerListener listener) {
                told.put(pos, whatToTell);
                listener.onPowerChanged(level, blockPos, state, Faces.directions(evaluation.poweredInputs(pos)));
            }
        }
    }

    /**
     * Everything that a listener has to know about, as one number: its powered inputs, how its circuit is doing, how much the
     * power is dimmed and, for a Power Meter, the watts that flow through it.
     */
    private long whatToTell(long pos) {
        Circuit circuit = circuit(pos);
        int circuitState = circuit == null || circuit.isSufficient() ? 0 : circuit.isOverloaded() ? 1 : 2;
        return evaluation.poweredInputs(pos) | circuitState << Face.COUNT
                | PowerLevel.steps(evaluation.level(pos)) << Face.COUNT + 2 | flow(pos) << Face.COUNT + 6;
    }

    private @Nullable LevelChunk loadedChunk(long chunkPos) {
        return level.getChunkSource().getChunkNow(ChunkPos.getX(chunkPos), ChunkPos.getZ(chunkPos));
    }

    private static long chunkOf(long pos) {
        return ChunkPos.pack(SectionPos.blockToSectionCoord(PackedPos.x(pos)), SectionPos.blockToSectionCoord(PackedPos.z(pos)));
    }

    // The methods below describe the network as it was when it was last worked out.

    /** Whether the block emits power or passes it on. */
    public boolean isEnergized(BlockPos pos) {
        return evaluation.isEnergized(pos.asLong());
    }

    /** The input faces of the block that power arrives at. */
    public Set<Direction> poweredInputs(BlockPos pos) {
        return Faces.directions(evaluation.poweredInputs(pos.asLong()));
    }

    /** The faces that power leaves the block through right now. */
    public Set<Direction> poweredOutputs(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isEnergized(pos) || !(state.getBlock() instanceof PowerNode block)) {
            return Set.of();
        }
        return Faces.directions(block.describeNode(state).outputs());
    }

    /** Whether power arrives at one input face of the block. */
    public boolean isInputPowered(BlockPos pos, Direction input) {
        return (evaluation.poweredInputs(pos.asLong()) & Faces.mask(input)) != 0;
    }

    /**
     * How much of the full power arrives at the block, from 1 to {@link PowerLevel#STEPS}. It is less behind a Dimmer Switch. 0
     * if no power arrives.
     */
    public int powerLevel(BlockPos pos) {
        return PowerLevel.steps(evaluation.level(pos.asLong()));
    }

    /** Whether power arrives at the block but does not get through, because it has travelled too far without a booster. */
    public boolean isOutOfRange(BlockPos pos) {
        return !isEnergized(pos) && evaluation.poweredInputs(pos.asLong()) != 0
                && level.getBlockState(pos).getBlock() instanceof PowerNode node
                && node.describeNode(level.getBlockState(pos)).conducting();
    }

    /** How many nodes the power has crossed since the last emitter or booster, or -1 without power. */
    public int hops(BlockPos pos) {
        return evaluation.hops(pos.asLong());
    }

    /**
     * The supply and load of the circuit that the block belongs to. Null if the block has no power, or if the limits are
     * turned off.
     */
    public @Nullable Circuit circuit(BlockPos pos) {
        return circuit(pos.asLong());
    }

    private @Nullable Circuit circuit(long pos) {
        return settings.limits() ? evaluation.circuit(pos) : null;
    }

    /**
     * The watts that flow through a Power Meter right now, no matter in which direction. 0 for every other block, and in
     * an overloaded circuit, because nothing at its outlets runs.
     */
    public long flow(BlockPos pos) {
        return flow(pos.asLong());
    }

    private long flow(long pos) {
        return isRunning(pos) ? evaluation.flow(pos) : 0;
    }

    /** Whether the appliances in the circuit of this block, if there are any, get what they need. */
    private boolean isRunning(long pos) {
        Circuit circuit = circuit(pos);
        return circuit == null || circuit.isSufficient();
    }

    /**
     * The watts that a Power Bank charges with right now, or that it supplies if the number is negative. 0 for every other
     * block, and in an overloaded circuit.
     */
    public double storedWatts(BlockPos pos) {
        return isRunning(pos.asLong()) ? evaluation.storedWatts(pos.asLong()) : 0;
    }

    /** Whether power arrives at the block, and its circuit has enough of it for all appliances. */
    public boolean canSupplyAppliances(BlockPos pos) {
        Circuit circuit = circuit(pos);
        return evaluation.poweredInputs(pos.asLong()) != 0 && (circuit == null || circuit.isSufficient());
    }

    /** Whether the appliances in the circuit of this block use more than its generators supply. */
    public boolean isOverloaded(BlockPos pos) {
        Circuit circuit = circuit(pos);
        return circuit != null && circuit.isOverloaded();
    }

    /** The settings that were used. */
    public PowerSettings settings() {
        return settings;
    }

    public int energizedCount() {
        return evaluation.energized().size();
    }

    /** How many loaded blocks emit power right now. */
    public int emitterCount() {
        return (int) tracked.values().stream().filter(blockEntity -> {
            BlockState state = blockEntity.getBlockState();
            return loadedChunk(ChunkPos.pack(blockEntity.getBlockPos())) != null
                    && state.getBlock() instanceof PowerNode node && node.describeNode(state).emitting();
        }).count();
    }

    /** How many loaded blocks react to power. */
    public int listenerCount() {
        return (int) tracked.values().stream()
                .filter(blockEntity -> loadedChunk(ChunkPos.pack(blockEntity.getBlockPos())) != null
                        && blockEntity.getBlockState().getBlock() instanceof PowerListener).count();
    }

    /** How often the network was worked out since the dimension was loaded. */
    public long evaluationCount() {
        return evaluationCount;
    }

    public long lastEvaluationNanos() {
        return lastEvaluationNanos;
    }
}
