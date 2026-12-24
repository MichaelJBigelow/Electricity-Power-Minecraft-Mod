package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.power.core.LoadLookup;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.NodeLookup;
import io.github.michaeljbigelow.electricitypower.power.core.PackedPos;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** Reads network nodes from a dimension. It never loads or generates a chunk. Use a new one for each evaluation. */
final class LevelNodeLookup implements NodeLookup, LoadLookup {
    private final ServerLevel level;
    private final PowerSettings settings;
    private final BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    // Positions that are looked up one after the other are mostly in the same chunk, so remember the last one.
    private long lastChunkPos = ChunkPos.INVALID_CHUNK_POS;
    private @Nullable LevelChunk lastChunk;
    private FaceWirings lastWirings = FaceWirings.NONE;

    /** The appliances that were found, and what they use. */
    private final Long2IntOpenHashMap applianceLoads = new Long2IntOpenHashMap();
    /** Chunks in front of an outlet that could contain an appliance, but are not loaded. */
    private final LongSet missingChunks = new LongOpenHashSet();

    LevelNodeLookup(ServerLevel level, PowerSettings settings) {
        this.level = level;
        this.settings = settings;
    }

    @Override
    public boolean isLoaded(long pos) {
        return chunkAt(pos) != null;
    }

    @Override
    public @Nullable NodeDescriptor node(long pos) {
        LevelChunk chunk = chunkAt(pos);
        if (chunk == null) {
            return null;
        }
        BlockState state = chunk.getBlockState(blockPos.set(pos));
        return state.getBlock() instanceof PowerNode node ? node.describeNode(state, lastWirings.get(blockPos)) : null;
    }

    @Override
    public long supply(long emitter) {
        return watts(emitter, PowerNode::supply);
    }

    @Override
    public long intake(long storage) {
        return watts(storage, PowerNode::intake);
    }

    /** One of the two methods of a {@link PowerNode} that are used above. */
    @FunctionalInterface
    private interface Watts {
        long of(PowerNode node, BlockState state, PowerSettings settings);
    }

    private long watts(long pos, Watts watts) {
        LevelChunk chunk = chunkAt(pos);
        if (chunk == null) {
            return 0;
        }
        BlockState state = chunk.getBlockState(blockPos.set(pos));
        return state.getBlock() instanceof PowerNode node ? watts.of(node, state, settings) : 0;
    }

    /** An outlet supplies the block in front of it. Every other receiver only uses power itself. */
    @Override
    public void findAppliances(long receiver, int level, ApplianceConsumer appliances) {
        LevelChunk receiverChunk = chunkAt(receiver);
        BlockState receiverState = receiverChunk == null ? null : receiverChunk.getBlockState(blockPos.set(receiver));
        if (receiverState == null) {
            return;
        }
        if (!(receiverState.getBlock() instanceof OutletBlock)) {
            if (receiverState.getBlock() instanceof PowerNode node) {
                appliances.accept(receiver, dimmed(receiverState, node.load(receiverState, settings), level));
            }
            return;
        }
        Direction front = receiverState.getValue(OutletBlock.FACING);
        long pos = PackedPos.offset(receiver, Faces.face(front));
        LevelChunk chunk = chunkAt(pos);
        if (chunk == null) {
            missingChunks.add(lastChunkPos);
            return;
        }
        BlockState state = chunk.getBlockState(blockPos.set(pos));
        if (state.getBlock() instanceof Appliance appliance && appliance.plugsInto(state, front.getOpposite())) {
            int load = dimmed(state, appliance.load(state, settings), level);
            applianceLoads.mergeInt(pos, load, Math::max);
            appliances.accept(pos, load);
        }
    }

    /** What a block uses at a {@link PowerLevel}. Everything that cannot be dimmed uses the same at every level. */
    static int dimmed(BlockState state, int load, int level) {
        return state.getBlock() instanceof DimmableLight ? (int) PowerLevel.scale(load, level) : load;
    }

    Long2IntMap applianceLoads() {
        return applianceLoads;
    }

    LongSet missingChunks() {
        return missingChunks;
    }

    private @Nullable LevelChunk chunkAt(long pos) {
        int x = SectionPos.blockToSectionCoord(PackedPos.x(pos));
        int z = SectionPos.blockToSectionCoord(PackedPos.z(pos));
        long chunkPos = ChunkPos.pack(x, z);
        if (chunkPos != lastChunkPos) {
            lastChunkPos = chunkPos;
            lastChunk = level.getChunkSource().getChunkNow(x, z);
            lastWirings = lastChunk == null ? FaceWirings.NONE : FaceWirings.in(lastChunk);
        }
        return lastChunk;
    }
}
