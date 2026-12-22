package io.github.michaeljbigelow.electricitypower.catalog;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlockEntry.BaseModel;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Reads from the files of the game which models a vanilla block has. In development they are there on a server too. */
final class VanillaModels {
    /** The models of a block cannot be used for a copy. */
    static final class UnusableException extends Exception {
        private UnusableException(String reason) {
            super(reason);
        }
    }

    private VanillaModels() {
    }

    /** The models of the default state of a block. */
    static List<BaseModel> ofDefaultState(Block block) throws UnusableException {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        JsonObject blockState = read("blockstates", id);
        List<BaseModel> models = blockState.has("variants")
                ? matchingVariant(blockState.getAsJsonObject("variants"), block.defaultBlockState()) : List.of(itemModel(id));
        for (BaseModel model : models) {
            checkElements(model.model());
        }
        return models;
    }

    private static List<BaseModel> matchingVariant(JsonObject variants, BlockState state) throws UnusableException {
        Map<String, String> values = state.getProperties().stream()
                .collect(Collectors.toMap(property -> property.getName(), property -> valueName(state, property)));
        for (Map.Entry<String, JsonElement> variant : variants.entrySet()) {
            boolean matches = variant.getKey().isEmpty() || List.of(variant.getKey().split(",")).stream()
                    .map(condition -> condition.split("="))
                    .allMatch(condition -> condition[1].equals(values.get(condition[0])));
            if (matches) {
                JsonElement models = variant.getValue();
                List<JsonElement> list = models.isJsonArray() ? ((JsonArray) models).asList() : List.of(models);
                return list.stream().map(model -> BaseModel.CODEC.parse(JsonOps.INSTANCE, model).getOrThrow()).toList();
            }
        }
        throw new UnusableException("has no model for its default state");
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /** For blocks that are put together from several parts, for example huge mushrooms: their item is one model. */
    private static BaseModel itemModel(Identifier id) throws UnusableException {
        JsonObject model = read("items", id).getAsJsonObject("model");
        if (!model.get("type").getAsString().equals("minecraft:model") || model.has("tints")) {
            throw new UnusableException("is put together from several models");
        }
        return BaseModel.CODEC.parse(JsonOps.INSTANCE, model).getOrThrow();
    }

    /** Colours that depend on the biome are not copied, and markers only fit on a full cube. */
    private static void checkElements(Identifier model) throws UnusableException {
        JsonObject json = read("models", model);
        while (!json.has("elements")) {
            if (!json.has("parent")) {
                throw new UnusableException("has a model without any elements");
            }
            json = read("models", Identifier.parse(json.get("parent").getAsString()));
        }
        boolean isCube = false;
        for (JsonElement element : json.getAsJsonArray("elements")) {
            JsonObject cuboid = element.getAsJsonObject();
            isCube |= isAll(cuboid.getAsJsonArray("from"), 0) && isAll(cuboid.getAsJsonArray("to"), 16);
            for (JsonElement face : cuboid.getAsJsonObject("faces").asMap().values()) {
                if (face.getAsJsonObject().has("tintindex")) {
                    throw new UnusableException("its colour depends on the biome");
                }
            }
        }
        if (!isCube) {
            throw new UnusableException("its model is not a cube");
        }
    }

    private static boolean isAll(JsonArray position, int value) {
        return position.asList().stream().allMatch(coordinate -> coordinate.getAsDouble() == value);
    }

    private static JsonObject read(String folder, Identifier id) {
        String path = "assets/" + id.getNamespace() + "/" + folder + "/" + id.getPath() + ".json";
        // Not from the class loader of the game, because that one hides these files on a server.
        try (InputStream file = ClassLoader.getSystemResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("The game has no file " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
