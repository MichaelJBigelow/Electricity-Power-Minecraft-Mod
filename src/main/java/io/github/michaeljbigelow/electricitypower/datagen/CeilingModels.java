package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/** The blocks that hang from the ceiling: the Ceiling Fan and the Chandelier. Their blocks have the same shapes. */
final class CeilingModels {
    private static final TextureSlot METAL = TextureSlot.create("metal");
    private static final TextureSlot CANDLE = TextureSlot.create("candle");
    private static final TextureSlot GLASS = TextureSlot.create("glass");

    private CeilingModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        createFan(blockModels);
        createChandelier(blockModels);
    }

    /** The base and the motor. The hub and the blades move, so CeilingFanRenderer draws them. */
    private static void createFan(BlockModelGenerators blockModels) {
        Block fan = ModBlocks.CEILING_FAN.get();
        ModelTemplate shape = ExtendedModelTemplateBuilder.builder().parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE).requiredTextureSlot(TextureSlot.TOP)
                .requiredTextureSlot(TextureSlot.SIDE).requiredTextureSlot(TextureSlot.BOTTOM).requiredTextureSlot(METAL)
                .element(base -> base.from(0, 8, 0).to(16, 16, 16).allFaces((side, face) -> {
                    face.texture(side == Direction.UP ? TextureSlot.TOP : side == Direction.DOWN ? TextureSlot.BOTTOM : TextureSlot.SIDE);
                    if (side != Direction.DOWN) {
                        face.cullface(side);
                    }
                }))
                .element(motor -> motor.from(5, 5, 5).to(11, 8, 11).allFaces((side, face) -> face.texture(METAL)))
                .build();
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(fan, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(fan, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(fan, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(fan, "_bottom"))
                .put(METAL, TextureMapping.getBlockTexture(ModBlocks.CHANDELIER.get(), "_metal"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(fan,
                BlockModelGenerators.plainVariant(shape.create(fan, textures, blockModels.modelOutput))));
        blockModels.registerSimpleFlatItemModel(fan.asItem());
    }

    private static void createChandelier(BlockModelGenerators blockModels) {
        Block chandelier = ModBlocks.CHANDELIER.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(chandelier, "_metal"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(chandelier, "_top"))
                .put(METAL, TextureMapping.getBlockTexture(chandelier, "_metal"))
                .put(CANDLE, TextureMapping.getBlockTexture(chandelier, "_candle"))
                .put(GLASS, TextureMapping.getBlockTexture(chandelier, "_glass"));
        TextureMapping on = off.copyAndUpdate(GLASS, TextureMapping.getBlockTexture(chandelier, "_glass_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(chandelier).with(
                ModModelProvider.dimmableModels(chandelier,
                        BlockModelGenerators.plainVariant(chandelierShape(0).create(chandelier, off, blockModels.modelOutput)),
                        (glow, suffix) ->
                                chandelierShape(glow).createWithSuffix(chandelier, suffix, on, blockModels.modelOutput))));
    }

    /** @param light how much the bulbs glow, or 0 if they are off */
    private static ModelTemplate chandelierShape(int light) {
        ExtendedModelTemplateBuilder shape = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TextureSlot.TOP).requiredTextureSlot(METAL).requiredTextureSlot(CANDLE)
                .requiredTextureSlot(GLASS);
        shape.element(plate -> plate.from(4, 15, 4).to(12, 16, 12).allFaces((side, face) -> {
            face.texture(side == Direction.UP ? TextureSlot.TOP : METAL);
            if (side == Direction.UP) {
                face.cullface(side);
            }
        }));
        metal(shape, 7.5F, 7, 7.5F, 8.5F, 15, 8.5F); // Rod
        metal(shape, 6, 4, 6, 10, 7, 10); // Hub
        metal(shape, 1.5F, 5, 7.5F, 14.5F, 6, 8.5F); // Arms
        metal(shape, 7.5F, 5, 1.5F, 8.5F, 6, 14.5F);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            float x = 8 + 5 * side.getStepX();
            float z = 8 + 5 * side.getStepZ();
            metal(shape, x - 2, 6, z - 2, x + 2, 7, z + 2); // The dish of a candle
            shape.element(candle -> candle.from(x - 1, 7, z - 1).to(x + 1, 9, z + 1).allFaces((face, builder) ->
                    builder.texture(CANDLE).uvs(0, 0, 2, 2)));
            shape.element(bulb -> bulb.from(x - 1.5F, 9, z - 1.5F).to(x + 1.5F, 13, z + 1.5F).lightEmission(light)
                    .allFaces((face, builder) -> builder.texture(GLASS).uvs(0, 0, 3, face.getAxis().isVertical() ? 3 : 4)));
        }
        shape.element(drop -> drop.from(7, 2, 7).to(9, 4, 9).lightEmission(light)
                .allFaces((face, builder) -> builder.texture(GLASS).uvs(4, 0, 6, 2)));
        return shape.build();
    }

    private static void metal(ExtendedModelTemplateBuilder shape, float x0, float y0, float z0, float x1, float y1, float z1) {
        shape.element(part -> part.from(x0, y0, z0).to(x1, y1, z1).allFaces((side, face) -> face.texture(METAL)));
    }
}
