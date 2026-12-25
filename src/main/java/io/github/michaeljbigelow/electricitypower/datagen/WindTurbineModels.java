package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.LargeWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The foot, the pole and the housing of the two wind turbines. The blades move, so WindTurbineRenderer draws them. The block
 * classes have the same shapes.
 */
final class WindTurbineModels {
    private static final TextureSlot METAL = TextureSlot.create("metal");
    private static final TextureSlot HOUSING = TextureSlot.create("housing");

    private WindTurbineModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Material iron = TextureMapping.getBlockTexture(Blocks.IRON_BLOCK);
        TextureMapping textures = new TextureMapping().put(TextureSlot.PARTICLE, iron).put(METAL, iron)
                .put(HOUSING, new Material(Identifier.withDefaultNamespace("block/cut_copper")));

        Block small = ModBlocks.SMALL_WIND_TURBINE.get();
        ExtendedModelTemplateBuilder smallShape = builder();
        part(smallShape, METAL, 4, 0, 4, 12, 2, 12); // Foot
        part(smallShape, METAL, 7, 2, 7, 9, 10, 9); // Pole
        part(smallShape, HOUSING, 6, 10, 4.5F, 10, 14, 13);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(small, BlockModelGenerators.plainVariant(
                        smallShape.build().create(small, textures, blockModels.modelOutput)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleFlatItemModel(small.asItem());

        Block large = ModBlocks.LARGE_WIND_TURBINE.get();
        ExtendedModelTemplateBuilder lowerShape = builder();
        part(lowerShape, METAL, 3, 0, 3, 13, 3, 13); // Foot
        part(lowerShape, METAL, 6, 3, 6, 10, 16, 10); // Pole
        ExtendedModelTemplateBuilder upperShape = builder();
        part(upperShape, METAL, 6.5F, 0, 6.5F, 9.5F, 8, 9.5F); // Pole, which gets thinner
        part(upperShape, HOUSING, 5, 8, 4, 11, 14, 14);
        MultiVariant lower = BlockModelGenerators.plainVariant(
                lowerShape.build().createWithSuffix(large, "_bottom", textures, blockModels.modelOutput));
        MultiVariant upper = BlockModelGenerators.plainVariant(
                upperShape.build().createWithSuffix(large, "_top", textures, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(large)
                .with(PropertyDispatch.initial(LargeWindTurbineBlock.HALF)
                        .generate(half -> half == DoubleBlockHalf.LOWER ? lower : upper))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleFlatItemModel(large.asItem());
    }

    private static ExtendedModelTemplateBuilder builder() {
        return ExtendedModelTemplateBuilder.builder().parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE).requiredTextureSlot(METAL).requiredTextureSlot(HOUSING);
    }

    private static void part(ExtendedModelTemplateBuilder shape, TextureSlot texture, float x0, float y0, float z0,
            float x1, float y1, float z1) {
        shape.element(part -> part.from(x0, y0, z0).to(x1, y1, z1).allFaces((side, face) -> face.texture(texture)));
    }
}
