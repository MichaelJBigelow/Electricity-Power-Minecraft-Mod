package io.github.michaeljbigelow.electricitypower.registry;

import com.google.gson.JsonParser;
import com.mojang.math.Quadrant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

/**
 * One line of the catalog {@code wired_blocks.json}: a vanilla block that there are wired copies of. The format is
 * described in {@code docs/wired-blocks.md}.
 *
 * @param source the vanilla block
 * @param baseModel what the vanilla block looks like in its default state; one of these is picked at random
 * @param miningTags the block tags that say which tools work on the vanilla block
 */
public record WiredBlockEntry(Identifier source, List<BaseModel> baseModel, List<Identifier> miningTags) {
    /** A block model, its rotation in degrees, and how often it is picked compared to the others. */
    public record BaseModel(Identifier model, Quadrant x, Quadrant y, Quadrant z, boolean uvLock, int weight) {
        private static final Codec<BaseModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("model").forGetter(BaseModel::model),
                Quadrant.CODEC.optionalFieldOf("x", Quadrant.R0).forGetter(BaseModel::x),
                Quadrant.CODEC.optionalFieldOf("y", Quadrant.R0).forGetter(BaseModel::y),
                Quadrant.CODEC.optionalFieldOf("z", Quadrant.R0).forGetter(BaseModel::z),
                Codec.BOOL.optionalFieldOf("uvlock", false).forGetter(BaseModel::uvLock),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(BaseModel::weight)
        ).apply(instance, BaseModel::new));
    }

    private static final Codec<WiredBlockEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("source").forGetter(WiredBlockEntry::source),
            ExtraCodecs.nonEmptyList(BaseModel.CODEC.listOf()).fieldOf("base_model").forGetter(WiredBlockEntry::baseModel),
            Identifier.CODEC.listOf().fieldOf("mining_tags").forGetter(WiredBlockEntry::miningTags)
    ).apply(instance, WiredBlockEntry::new));

    /** The whole catalog. */
    public static final Codec<List<WiredBlockEntry>> CATALOG_CODEC = CODEC.listOf();

    /** Reads the catalog that is part of the mod. */
    static List<WiredBlockEntry> readCatalog() {
        try (InputStream file = WiredBlockEntry.class.getResourceAsStream("/electricitypower/wired_blocks.json")) {
            if (file == null) {
                throw new IllegalStateException("The catalog of wired blocks is missing");
            }
            return CATALOG_CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)))
                    .getOrThrow(error -> new IllegalStateException("The catalog of wired blocks is broken: " + error));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
