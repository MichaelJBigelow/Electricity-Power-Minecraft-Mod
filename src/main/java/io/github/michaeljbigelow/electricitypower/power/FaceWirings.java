package io.github.michaeljbigelow.electricitypower.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.michaeljbigelow.electricitypower.power.core.Face;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.registry.ModAttachments;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jspecify.annotations.Nullable;

/**
 * What players have changed with the Config Tool about the blocks of one chunk. Immutable.
 *
 * <p>This is not a part of the block states, because each of the thousands of wired blocks would need 4096 times as many of
 * them. It is saved with the chunk, and clients get a copy of it.
 *
 * @param blocks only the blocks where something is different from the default
 */
public record FaceWirings(Map<BlockPos, FaceWiring> blocks) {
    public static final FaceWirings NONE = new FaceWirings(Map.of());

    private static final Codec<FaceSetting> SETTING_CODEC = Codec.STRING.comapFlatMap(
            name -> Arrays.stream(FaceSetting.values()).filter(setting -> nameOf(setting).equals(name)).findFirst()
                    .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown setting of a face: " + name)),
            FaceWirings::nameOf);

    private static final Codec<FaceWiring> WIRING_CODEC = Codec.unboundedMap(
            Direction.CODEC, SETTING_CODEC).xmap(FaceWirings::fromMap, FaceWirings::toMap);

    private record Entry(BlockPos pos, FaceWiring wiring) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
                WIRING_CODEC.fieldOf("faces").forGetter(Entry::wiring)).apply(instance, Entry::new));
    }

    public static final MapCodec<FaceWirings> CODEC = Entry.CODEC.listOf().fieldOf("blocks").xmap(
            entries -> {
                Map<BlockPos, FaceWiring> blocks = new HashMap<>();
                entries.forEach(entry -> blocks.put(entry.pos, entry.wiring));
                return new FaceWirings(blocks);
            },
            wirings -> wirings.blocks.entrySet().stream().map(entry -> new Entry(entry.getKey(), entry.getValue())).toList());

    /**
     * The copies of a client, by chunk. The game builds the looks of blocks on other threads, which cannot ask a chunk. There
     * is only one dimension at a time on a client.
     */
    private static final Map<Long, FaceWirings> CLIENT = new ConcurrentHashMap<>();

    public FaceWirings {
        blocks = Map.copyOf(blocks);
    }

    public FaceWiring get(BlockPos pos) {
        // A key of the map has to be immutable, but the one to look for does not.
        return blocks.isEmpty() ? FaceWiring.DEFAULT : blocks.getOrDefault(pos, FaceWiring.DEFAULT);
    }

    private FaceWirings with(BlockPos pos, FaceWiring wiring) {
        Map<BlockPos, FaceWiring> changed = new HashMap<>(blocks);
        if (wiring.isDefault()) {
            changed.remove(pos);
        } else {
            changed.put(pos.immutable(), wiring);
        }
        return new FaceWirings(changed);
    }

    private static String nameOf(FaceSetting setting) {
        return setting.name().toLowerCase(Locale.ROOT);
    }

    private static FaceWiring fromMap(Map<Direction, FaceSetting> faces) {
        FaceWiring wiring = FaceWiring.DEFAULT;
        for (Map.Entry<Direction, FaceSetting> face : faces.entrySet()) {
            wiring = wiring.with(Faces.face(face.getKey()), face.getValue());
        }
        return wiring;
    }

    private static Map<Direction, FaceSetting> toMap(FaceWiring wiring) {
        Map<Direction, FaceSetting> faces = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            FaceSetting setting = wiring.get(Faces.face(side));
            if (setting != null) {
                faces.put(side, setting);
            }
        }
        return faces;
    }

    // Reading

    /** What was changed about the block at a position. In a chunk that is not loaded, nothing was. */
    public static FaceWiring at(BlockGetter level, BlockPos pos) {
        if (!(level instanceof Level world)) {
            return FaceWiring.DEFAULT;
        }
        LevelChunk chunk = world.getChunkSource().getChunkNow(
                SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
        return chunk == null ? FaceWiring.DEFAULT : in(chunk).get(pos);
    }

    public static FaceWirings in(LevelChunk chunk) {
        FaceWirings wirings = chunk.getExistingDataOrNull(ModAttachments.FACE_WIRINGS.get());
        return wirings == null ? NONE : wirings;
    }

    /** The same as {@link #at}, but only on a client, and also on the threads that build the looks of the blocks. */
    public static FaceWiring onClient(BlockPos pos) {
        FaceWirings wirings = CLIENT.get(ChunkPos.pack(pos));
        return wirings == null ? FaceWiring.DEFAULT : wirings.get(pos);
    }

    // Changing

    /** Stores the settings of a block without telling anybody. Call {@link #changed} afterwards. */
    public static void store(ServerLevel level, BlockPos pos, FaceWiring wiring) {
        LevelChunk chunk = level.getChunkAt(pos);
        FaceWirings wirings = in(chunk);
        if (!wirings.get(pos).equals(wiring)) {
            // Never removed, not even when it is empty, because clients are not told about that.
            chunk.setData(ModAttachments.FACE_WIRINGS.get(), wirings.with(pos, wiring));
        }
    }

    /**
     * What a click in the dialog of the Config Tool does.
     *
     * @return false if the side cannot have the setting, or if it has it already
     */
    public static boolean choose(ServerLevel level, BlockPos pos, Direction side, FaceSetting setting) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PowerNode node) || !node.faceOptions(state, side).contains(setting)) {
            return false;
        }
        FaceWiring before = at(level, pos);
        // Only what is different from the default is worth remembering.
        boolean isDefault = setting == FaceSetting.of(node.describeNode(state), Faces.face(side));
        FaceWiring after = before.with(Faces.face(side), isDefault ? null : setting);
        if (after.equals(before)) {
            return false;
        }
        store(level, pos, after);
        changed(level, pos);
        return true;
    }

    /** Tells the network and the blocks next to a block that its faces work differently now. */
    public static void changed(ServerLevel level, BlockPos pos) {
        PowerNetwork network = PowerNetwork.get(level);
        network.markDirty();
        network.tellAgain(pos);
        // A Power Meter, for example, only connects to a face that takes or gives power.
        level.getBlockState(pos).updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
    }

    /** Turns or mirrors the settings of a block together with the block itself. */
    public static FaceWiring moved(FaceWiring wiring, UnaryOperator<Direction> move) {
        return wiring.isDefault() ? wiring : wiring.moved(face -> Faces.face(move.apply(Faces.direction(face))));
    }

    /**
     * Forgets the settings of a block that was replaced, unless the new one is of the same kind. The Paintbrush, for example,
     * replaces a block by one that only looks different.
     */
    public static void blockReplaced(ServerLevel level, BlockPos pos, BlockState oldState, BlockState newState) {
        if (oldState.getBlock().getClass() != newState.getBlock().getClass()) {
            store(level, pos, FaceWiring.DEFAULT);
        }
    }

    // Clients

    /** Keeps the copies of the clients up to date. */
    public static final class Sync implements AttachmentSyncHandler<FaceWirings> {
        @Override
        public void write(RegistryFriendlyByteBuf buf, FaceWirings wirings, boolean initialSync) {
            buf.writeVarInt(wirings.blocks.size());
            wirings.blocks.forEach((pos, wiring) -> {
                buf.writeBlockPos(pos);
                buf.writeVarInt(wiring.bits());
            });
        }

        @Override
        public FaceWirings read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable FaceWirings previousValue) {
            Map<BlockPos, FaceWiring> blocks = new HashMap<>();
            for (int count = buf.readVarInt(); count > 0; count--) {
                blocks.put(buf.readBlockPos(), new FaceWiring(buf.readVarInt()));
            }
            FaceWirings wirings = new FaceWirings(blocks);
            if (holder instanceof LevelChunk chunk) {
                CLIENT.put(chunk.getPos().pack(), wirings);
                redraw(chunk.getLevel(), previousValue == null ? NONE : previousValue, wirings);
            }
            return wirings;
        }

        private static void redraw(Level level, FaceWirings before, FaceWirings now) {
            Set<BlockPos> positions = new HashSet<>(before.blocks.keySet());
            positions.addAll(now.blocks.keySet());
            for (BlockPos pos : List.copyOf(positions)) {
                if (!before.get(pos).equals(now.get(pos))) {
                    BlockState state = level.getBlockState(pos);
                    level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
                }
            }
        }
    }

    static void forgetClientChunk(long chunkPos) {
        CLIENT.remove(chunkPos);
    }

    static void forgetClientChunks() {
        CLIENT.clear();
    }
}
