package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.VariablePistonArmBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The models of the Variable Piston. All of them push upwards, and the block state turns them. The rod gets thinner towards the
 * plate, so that a part that moves is never in the same place as the surface of one that does not.
 */
final class VariablePistonModels {
    private static final TextureSlot ROD = TextureSlot.create("rod");
    /** How thick the plate is. */
    private static final int PLATE = 4;

    private VariablePistonModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block piston = ModBlocks.VARIABLE_PISTON.get();
        Material side = TextureMapping.getBlockTexture(piston, "_side");
        TextureMapping whole = new TextureMapping().put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(piston, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(piston, "_bottom"));
        TextureMapping parts = whole.copyAndUpdate(ROD, TextureMapping.getBlockTexture(piston, "_rod"))
                .put(TextureSlot.PARTICLE, side).put(TextureSlot.INSIDE, TextureMapping.getBlockTexture(piston, "_inside"));

        // A sticky one only has a different plate.
        Material stickyTop = TextureMapping.getBlockTexture(piston, "_top_sticky");
        TextureMapping stickyWhole = whole.copyAndUpdate(TextureSlot.TOP, stickyTop);
        TextureMapping stickyParts = parts.copyAndUpdate(TextureSlot.TOP, stickyTop);

        MultiVariant housing = BlockModelGenerators.plainVariant(
                housing().build().createWithSuffix(piston, "_extended", parts, blockModels.modelOutput));
        MultiVariant wholeNormal = BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE_BOTTOM_TOP.create(piston, whole, blockModels.modelOutput));
        MultiVariant wholeSticky = BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(piston, "_sticky", stickyWhole, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(piston)
                .with(PropertyDispatch.initial(VariablePistonBlock.EXTENDED, VariablePistonBlock.STICKY).generate(
                        (extended, sticky) -> extended ? housing : sticky ? wholeSticky : wholeNormal))
                .with(BlockModelGenerators.ROTATIONS_COLUMN_WITH_FACING));

        Block arm = ModBlocks.VARIABLE_PISTON_ARM.get();
        MultiVariant headNormal = BlockModelGenerators.plainVariant(
                head().build().createWithSuffix(arm, "_head", parts, blockModels.modelOutput));
        MultiVariant headSticky = BlockModelGenerators.plainVariant(
                head().build().createWithSuffix(arm, "_head_sticky", stickyParts, blockModels.modelOutput));
        MultiVariant rod = BlockModelGenerators.plainVariant(
                rod().build().createWithSuffix(arm, "_rod", parts, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(arm)
                .with(PropertyDispatch.initial(VariablePistonArmBlock.HEAD, VariablePistonArmBlock.STICKY).generate(
                        (isHead, sticky) -> !isHead ? rod : sticky ? headSticky : headNormal))
                .with(BlockModelGenerators.ROTATIONS_COLUMN_WITH_FACING));
        blockModels.createAirLikeBlock(ModBlocks.VARIABLE_PISTON_MOVING.get(), side);
    }

    private static ExtendedModelTemplateBuilder shape(TextureSlot... slots) {
        ExtendedModelTemplateBuilder shape = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(ROD);
        for (TextureSlot slot : slots) {
            shape.requiredTextureSlot(slot);
        }
        return shape;
    }

    /** What is left of the block when the plate is gone, with the beginning of the rod. */
    private static ExtendedModelTemplateBuilder housing() {
        ExtendedModelTemplateBuilder shape = shape(TextureSlot.SIDE, TextureSlot.BOTTOM, TextureSlot.INSIDE);
        shape.element(housing -> {
            housing.from(0, 0, 0).to(16, 16 - PLATE, 16);
            housing.face(Direction.UP, face -> face.texture(TextureSlot.INSIDE));
            housing.face(Direction.DOWN, face -> face.texture(TextureSlot.BOTTOM).cullface(Direction.DOWN));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                housing.face(side, face -> face.texture(TextureSlot.SIDE).uvs(0, PLATE, 16, 16).cullface(side));
            }
        });
        return thickRod(shape, 16 - PLATE);
    }

    private static ExtendedModelTemplateBuilder head() {
        ExtendedModelTemplateBuilder shape = shape(TextureSlot.SIDE, TextureSlot.TOP, TextureSlot.INSIDE);
        shape.element(plate -> {
            plate.from(0, 16 - PLATE, 0).to(16, 16, 16);
            plate.face(Direction.UP, face -> face.texture(TextureSlot.TOP).cullface(Direction.UP));
            plate.face(Direction.DOWN, face -> face.texture(TextureSlot.INSIDE));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                plate.face(side, face -> face.texture(TextureSlot.SIDE).uvs(0, 0, 16, PLATE).cullface(side));
            }
        });
        return rod(shape, 6, 0, 16 - PLATE);
    }

    private static ExtendedModelTemplateBuilder rod() {
        return thickRod(shape(TextureSlot.INSIDE), 0);
    }

    /** Its end can be seen where the thinner rod of the plate comes out. */
    private static ExtendedModelTemplateBuilder thickRod(ExtendedModelTemplateBuilder shape, int from) {
        int inset = 5;
        shape.element(end -> {
            end.from(inset, 16, inset).to(16 - inset, 16, 16 - inset);
            end.face(Direction.UP, face -> face.texture(TextureSlot.INSIDE).uvs(inset, inset, 16 - inset, 16 - inset));
        });
        return rod(shape, inset, from, 16);
    }

    /** Only the sides. */
    private static ExtendedModelTemplateBuilder rod(ExtendedModelTemplateBuilder shape, int inset, int from, int to) {
        return shape.element(rod -> {
            rod.from(inset, from, inset).to(16 - inset, to, 16 - inset);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                rod.face(side, face -> face.texture(ROD).uvs(inset, 16 - to, 16 - inset, 16 - from));
            }
        });
    }
}
