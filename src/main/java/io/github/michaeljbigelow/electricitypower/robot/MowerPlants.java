package io.github.michaeljbigelow.electricitypower.robot;

import com.mojang.serialization.Codec;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which plants a Robot Lawnmower cuts. Two block tags list the plants that a player can choose from.
 *
 * @param choices only the plants that are different from the default, and whether the mower cuts them. They are names, so that
 *         nothing gets lost when the mod of a plant is removed
 */
public record MowerPlants(Map<Identifier, Boolean> choices) {
    /** Cuts what is in {@link ModBlockTags#MOWABLE}. */
    public static final MowerPlants DEFAULT = new MowerPlants(Map.of());

    public static final Codec<MowerPlants> CODEC =
            Codec.unboundedMap(Identifier.CODEC, Codec.BOOL).xmap(MowerPlants::new, MowerPlants::choices);
    public static final StreamCodec<ByteBuf, MowerPlants> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, Identifier, Boolean, Map<Identifier, Boolean>>map(
                    HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.BOOL).map(MowerPlants::new, MowerPlants::choices);

    public MowerPlants {
        choices = Map.copyOf(choices);
    }

    /** All plants that a player can choose from, in the order of the dialog. The client knows them as well. */
    public static List<Block> selectable() {
        return Stream.of(ModBlockTags.MOWABLE, ModBlockTags.MOWABLE_ON_REQUEST)
                .flatMap(tag -> StreamSupport.stream(BuiltInRegistries.BLOCK.getTagOrEmpty(tag).spliterator(), false)).map(Holder::value).distinct().toList();
    }

    /** Cuts exactly the plants that the condition is true for. */
    public static MowerPlants of(Predicate<Block> isCut) {
        Map<Identifier, Boolean> choices = new HashMap<>();
        for (Block plant : selectable()) {
            boolean cut = isCut.test(plant);
            if (cut != plant.defaultBlockState().is(ModBlockTags.MOWABLE)) {
                choices.put(BuiltInRegistries.BLOCK.getKey(plant), cut);
            }
        }
        return new MowerPlants(choices);
    }

    public boolean cuts(BlockState state) {
        boolean isDefault = state.is(ModBlockTags.MOWABLE);
        return (isDefault || state.is(ModBlockTags.MOWABLE_ON_REQUEST))
                && choices.getOrDefault(BuiltInRegistries.BLOCK.getKey(state.getBlock()), isDefault);
    }
}
