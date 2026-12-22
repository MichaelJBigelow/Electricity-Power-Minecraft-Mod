package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.Evaluation;
import io.github.michaeljbigelow.electricitypower.power.core.PackedPos;
import io.github.michaeljbigelow.electricitypower.power.core.PowerEvaluator;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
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
    /** Stands for "not told anything yet"; every real value is a set of faces, which is not negative. */
    private static final int NOTHING_TOLD = -1;

    private final ServerLevel level;
    /** The loaded blocks that may emit power or that listen for it. */
    private final Long2ObjectMap<PowerNodeBlockEntity> tracked = new Long2ObjectOpenHashMap<>();
    /** The powered inputs that each listener was last told about. */
    private final Long2IntOpenHashMap toldInputs = new Long2IntOpenHashMap();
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
    /** The chunks that contain nodes with power. */
    private LongSet poweredChunks = LongSet.of();
    /** The chunks that power would flow into, or might come from, if they were loaded. */
    private LongSet frontierChunks = LongSet.of();

    private long evaluationCount;
    private long lastEvaluationNanos;

    private PowerNetwork(ServerLevel level) {
        this.level = level;
        toldInputs.defaultReturnValue(NOTHING_TOLD);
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
        toldInputs.remove(pos.asLong());
        listenersToTell.add(pos.asLong());
    }

    /** Whether a listener has been told about its powered inputs since it was loaded or placed. */
    public boolean wasTold(BlockPos pos) {
        return toldInputs.containsKey(pos.asLong());
    }

    void track(PowerNodeBlockEntity blockEntity) {
        long pos = blockEntity.getBlockPos().asLong();
        tracked.put(pos, blockEntity);
        toldInputs.remove(pos);
        dirty = true;
    }

    /** Does nothing if the dimension is already gone, because block entities are removed after it. */
    static void untrack(ServerLevel level, PowerNodeBlockEntity blockEntity) {
        PowerNetwork network = NETWORKS.get(level);
        long pos = blockEntity.getBlockPos().asLong();
        if (network != null && network.tracked.get(pos) == blockEntity) {
            network.tracked.remove(pos);
            network.toldInputs.remove(pos);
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
        evaluation = PowerEvaluator.evaluate(new LevelNodeLookup(level), tracked.keySet(), settings.maxRange());
        lastEvaluationNanos = System.nanoTime() - start;
        evaluationCount++;

        poweredChunks = new LongOpenHashSet();
        evaluation.energized().forEach(pos -> poweredChunks.add(chunkOf(pos)));
        evaluation.withPoweredInputs().forEach(pos -> poweredChunks.add(chunkOf(pos)));
        frontierChunks = new LongOpenHashSet();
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
            int poweredInputs = evaluation.poweredInputs(pos);
            if (!tracked.containsKey(pos) || toldInputs.get(pos) == poweredInputs) {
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
                toldInputs.put(pos, poweredInputs);
                listener.onPowerChanged(level, blockPos, state, Faces.directions(poweredInputs));
            }
        }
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

    /** Whether power arrives at one input face of the block. */
    public boolean isInputPowered(BlockPos pos, Direction input) {
        return (evaluation.poweredInputs(pos.asLong()) & Faces.mask(input)) != 0;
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
