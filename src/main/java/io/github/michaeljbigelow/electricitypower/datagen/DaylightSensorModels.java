package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.DaylightSensorBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Daylight Sensor: a housing with a dome of glass on it. The front is in the north. It shows a sun or a moon for
 * the light that the sensor waits for, and a green light while power gets through. DaylightSensorBlock has the same shape.
 */
final class DaylightSensorModels {
    private static final TextureSlot DOME = TextureSlot.create("dome");
    private static final TextureSlot CELL = TextureSlot.create("cell");

    private DaylightSensorModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block sensor = ModBlocks.DAYLIGHT_SENSOR.get();
        ModelTemplate shape = shape();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(sensor)
                .with(PropertyDispatch.initial(DaylightSensorBlock.INVERTED, DaylightSensorBlock.SUNLIGHT)
                        .generate((inverted, sunlight) -> model(blockModels, sensor, shape,
                                (inverted ? "_inverted" : "") + (sunlight != inverted ? "_on" : ""))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** Only the front is different. */
    private static MultiVariant model(BlockModelGenerators blockModels, Block sensor, ModelTemplate shape, String suffix) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(sensor, "_back"))
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(sensor, "_front" + suffix))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(sensor, "_back"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(sensor, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(sensor, "_top"))
                .put(DOME, TextureMapping.getBlockTexture(sensor, "_dome"))
                .put(CELL, TextureMapping.getBlockTexture(sensor, "_cell"));
        return BlockModelGenerators.plainVariant(shape.createWithSuffix(sensor, suffix, textures, blockModels.modelOutput));
    }

    private static ModelTemplate shape() {
        return ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TextureSlot.FRONT).requiredTextureSlot(TextureSlot.BACK)
                .requiredTextureSlot(TextureSlot.SIDE).requiredTextureSlot(TextureSlot.TOP)
                .requiredTextureSlot(DOME).requiredTextureSlot(CELL)
                .element(housing -> housing.from(0, 0, 2).to(16, 12, 14).allFaces((side, face) -> {
                    face.texture(switch (side) {
                        case NORTH -> TextureSlot.FRONT;
                        case EAST, WEST -> TextureSlot.SIDE;
                        case UP -> TextureSlot.TOP;
                        case SOUTH, DOWN -> TextureSlot.BACK;
                    });
                    if (side.getAxis() == Direction.Axis.X || side == Direction.DOWN) {
                        face.cullface(side);
                    }
                }))
                .element(dome -> dome.from(5, 12, 5).to(11, 15, 11).allFacesExcept((side, face) ->
                        face.texture(side == Direction.UP ? CELL : DOME).uvs(0, 0, 16, 16), Set.of(Direction.DOWN)))
                .build();
    }
}
