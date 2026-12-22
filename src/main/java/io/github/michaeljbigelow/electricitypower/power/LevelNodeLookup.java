package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.NodeLookup;
import io.github.michaeljbigelow.electricitypower.power.core.PackedPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** Reads network nodes from a dimension. It never loads or generates a chunk. Use a new one for each evaluation. */
final class LevelNodeLookup implements NodeLookup {
    private final ServerLevel level;
    private final BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    // Positions that are looked up one after the other are mostly in the same chunk, so remember the last one.
    private long lastChunkPos = ChunkPos.INVALID_CHUNK_POS;
    private @Nullable LevelChunk lastChunk;

    LevelNodeLookup(ServerLevel level) {
        this.level = level;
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
        return state.getBlock() instanceof PowerNode node ? node.describeNode(state) : null;
    }

    private @Nullable LevelChunk chunkAt(long pos) {
        int x = SectionPos.blockToSectionCoord(PackedPos.x(pos));
        int z = SectionPos.blockToSectionCoord(PackedPos.z(pos));
        long chunkPos = ChunkPos.pack(x, z);
        if (chunkPos != lastChunkPos) {
            lastChunkPos = chunkPos;
            lastChunk = level.getChunkSource().getChunkNow(x, z);
        }
        return lastChunk;
    }
}
