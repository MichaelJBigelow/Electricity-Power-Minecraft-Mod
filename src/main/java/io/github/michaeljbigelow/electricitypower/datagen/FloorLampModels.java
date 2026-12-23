package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.FloorLampBlock;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The Floor Lamp: the same parts as those of the Lamp, but with a long pole and a bigger shade. FloorLampBlock has the same
 * shape. Only the upper half looks different while it is lit.
 */
final class FloorLampModels {
    private FloorLampModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block lamp = ModBlocks.FLOOR_LAMP.get();
        MultiVariant lower = BlockModelGenerators.plainVariant(
                lowerShape().createWithSuffix(lamp, "_bottom", textures(lamp, "_bottom"), blockModels.modelOutput));
        MultiVariant[] upper = new MultiVariant[PowerLevel.STEPS + 1];
        upper[0] = BlockModelGenerators.plainVariant(
                upperShape(0).createWithSuffix(lamp, "_top", textures(lamp, "_top"), blockModels.modelOutput));
        for (int power = 1; power <= PowerLevel.STEPS; power++) {
            upper[power] = BlockModelGenerators.plainVariant(upperShape(ModModelProvider.glow(power)).createWithSuffix(lamp,
                    "_top" + ModModelProvider.litSuffix(power), textures(lamp, "_top_on"), blockModels.modelOutput));
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp).with(
                PropertyDispatch.initial(FloorLampBlock.HALF, FloorLampBlock.LIT, DimmableLight.POWER).generate(
                        (half, lit, power) -> half == DoubleBlockHalf.LOWER ? lower : upper[lit ? power : 0])));
        blockModels.registerSimpleFlatItemModel(lamp.asItem());
    }

    private static TextureMapping textures(Block lamp, String side) {
        return new TextureMapping().put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(lamp, side))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(lamp, side))
                .put(TextureSlot.END, TextureMapping.getBlockTexture(ModBlocks.LAMP.get(), "_base"));
    }

    private static ModelTemplate lowerShape() {
        ExtendedModelTemplateBuilder shape = ModModelProvider.lampBuilder();
        ModModelProvider.lampPart(shape, 2, 0, 2, 14, 2, 14, 0); // Foot
        ModModelProvider.lampPart(shape, 4, 2, 4, 12, 3, 12, 0);
        ModModelProvider.lampPart(shape, 7, 3, 7, 9, 16, 9, 0); // Pole
        return shape.build();
    }

    private static ModelTemplate upperShape(int glassLight) {
        ExtendedModelTemplateBuilder shape = ModModelProvider.lampBuilder();
        ModModelProvider.lampPart(shape, 7, 0, 7, 9, 4, 9, 0); // Pole
        ModModelProvider.lampPart(shape, 3, 4, 3, 13, 5, 13, 0); // Lower edge of the shade
        for (int x : new int[] {3, 12}) {
            for (int z : new int[] {3, 12}) {
                ModModelProvider.lampPart(shape, x, 5, z, x + 1, 14, z + 1, 0);
            }
        }
        ModModelProvider.lampPart(shape, 3.5F, 5, 3.5F, 12.5F, 14, 12.5F, glassLight);
        ModModelProvider.lampPart(shape, 2, 14, 2, 14, 15, 14, 0); // Lid
        ModModelProvider.lampPart(shape, 7, 15, 7, 9, 16, 9, 0); // Knob
        return shape.build();
    }
}
