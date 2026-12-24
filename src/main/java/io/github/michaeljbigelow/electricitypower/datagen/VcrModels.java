package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.VcrBlock;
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
 * The look of the VCR: a flat black box on four feet, with a flap for the tape, a display and buttons. The front is in the
 * north, and the plug in the south. VcrBlock has the same shape.
 */
final class VcrModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot DISPLAY = TextureSlot.create("display");

    private static final int GLOW = 15;

    private VcrModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block vcr = ModBlocks.VCR.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(vcr, "_side"))
                .put(FRONT, TextureMapping.getBlockTexture(vcr, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(vcr, "_back"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(vcr, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(vcr, "_top"))
                .put(DISPLAY, TextureMapping.getBlockTexture(vcr, "_display"));
        // With power and without a tape, the clock blinks, because nobody ever sets it.
        TextureMapping idle = off.copyAndUpdate(DISPLAY, TextureMapping.getBlockTexture(vcr, "_display_clock"));
        TextureMapping playing = off.copyAndUpdate(DISPLAY, TextureMapping.getBlockTexture(vcr, "_display_play"));
        MultiVariant offModel = BlockModelGenerators.plainVariant(shape(0).create(vcr, off, blockModels.modelOutput));
        MultiVariant idleModel = BlockModelGenerators.plainVariant(
                shape(GLOW).createWithSuffix(vcr, "_idle", idle, blockModels.modelOutput));
        MultiVariant playingModel = BlockModelGenerators.plainVariant(
                shape(GLOW).createWithSuffix(vcr, "_on", playing, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(vcr)
                .with(PropertyDispatch.initial(VcrBlock.POWERED, VcrBlock.ON)
                        .generate((powered, on) -> !powered ? offModel : on ? playingModel : idleModel))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** @param glow how much the display glows, or 0 without power */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(TextureSlot.SIDE)
                .requiredTextureSlot(TextureSlot.TOP).requiredTextureSlot(DISPLAY);
        model.element(box -> box.from(1, 0.5F, 3.5F).to(15, 5, 16).allFaces((side, face) -> {
            face.texture(switch (side) {
                case NORTH -> FRONT;
                case SOUTH -> TextureSlot.BACK;
                case UP -> TextureSlot.TOP;
                default -> TextureSlot.SIDE;
            });
            if (side == Direction.SOUTH) {
                face.cullface(side);
            }
        }));
        // The flap for the tape and the row of buttons stand out a little.
        outstanding(model, 7, 2.5F, 14, 4.5F);
        outstanding(model, 2, 1, 14, 2);
        model.element(display -> display.from(2, 2.5F, 3.4F).to(6.5F, 4.5F, 3.4F).lightEmission(glow)
                .face(Direction.NORTH, face -> face.texture(DISPLAY).uvs(0, 0, 16, 7)));
        for (float x : new float[] {2, 12.5F}) {
            for (float z : new float[] {4.5F, 13.5F}) {
                model.element(foot -> foot.from(x, 0, z).to(x + 1.5F, 0.5F, z + 1.5F)
                        .allFacesExcept((side, face) -> face.texture(TextureSlot.SIDE), Set.of(Direction.UP)));
            }
        }
        return model.build();
    }

    private static void outstanding(ExtendedModelTemplateBuilder model, float x0, float y0, float x1, float y1) {
        model.element(part -> part.from(x0, y0, 3).to(x1, y1, 3.5F)
                .allFacesExcept((side, face) -> face.texture(FRONT), Set.of(Direction.SOUTH)));
    }
}
