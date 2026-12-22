package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/** Block states, block models and the definitions of how items look. */
public class ModModelProvider extends ModelProvider {
    /** A bar that is 4 pixels thick and runs from the input in the south to the output in the north. */
    private static final ModelTemplate WIRE = ExtendedModelTemplateBuilder.builder()
            .parent(Identifier.withDefaultNamespace("block/block"))
            .requiredTextureSlot(TextureSlot.TEXTURE)
            .requiredTextureSlot(TextureSlot.PARTICLE)
            .element(bar -> bar.from(6, 6, 0).to(10, 10, 16).allFaces((side, face) -> {
                face.texture(TextureSlot.TEXTURE);
                if (side.getAxis() == Direction.Axis.Z) {
                    face.cullface(side);
                }
            }))
            .build();

    public ModModelProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        blockModels.createFurnace(ModBlocks.COAL_GENERATOR.get(), TexturedModel.ORIENTABLE_ONLY_TOP);
        blockModels.createTrivialCube(ModBlocks.CREATIVE_POWER_SOURCE.get());

        Block outlet = ModBlocks.OUTLET.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(outlet)
                .with(BlockModelGenerators.createBooleanModelDispatch(OutletBlock.POWERED,
                        withFront(blockModels, outlet, "_on"), withFront(blockModels, outlet, "")))
                .with(BlockModelGenerators.ROTATION_FACING));

        Block lamp = ModBlocks.LAMP.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp)
                .with(BlockModelGenerators.createBooleanModelDispatch(LampBlock.LIT,
                        BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ALL.createWithSuffix(lamp, "_on",
                                TextureMapping.cube(TextureMapping.getBlockTexture(lamp, "_on")), blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(
                                ModelTemplates.CUBE_ALL.create(lamp, TextureMapping.cube(lamp), blockModels.modelOutput)))));

        Block wire = ModBlocks.WIRE.get();
        TextureMapping wireTextures = TextureMapping.defaultTexture(Blocks.CONCRETE.gray())
                .copySlot(TextureSlot.TEXTURE, TextureSlot.PARTICLE);
        MultiVariant wireModel = BlockModelGenerators.plainVariant(WIRE.create(wire, wireTextures, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(wire, wireModel).with(BlockModelGenerators.ROTATION_FACING));
    }

    /** A cube with the texture {@code _front} on the north side and {@code _side} on all others. */
    private static MultiVariant withFront(BlockModelGenerators blockModels, Block block, String suffix) {
        Material side = TextureMapping.getBlockTexture(block, "_side");
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(block, "_front" + suffix))
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, side);
        return BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(block, suffix, textures, blockModels.modelOutput));
    }
}
