package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.PrinterBlock;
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
 * The look of the Printer: a flat beige case with a lid, a knob on the side and a slot in the front. While it prints, a map goes in
 * at the top and comes out of the slot. The front is in the north, and the plug in the south. PrinterBlock has the same shape.
 */
final class PrinterModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot KNOB = TextureSlot.create("knob");
    private static final TextureSlot LIGHT = TextureSlot.create("light");
    private static final TextureSlot PAPER = TextureSlot.create("paper");
    private static final TextureSlot PRINTED = TextureSlot.create("printed");

    private static final int GLOW = 15;

    private PrinterModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block printer = ModBlocks.PRINTER.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(printer, "_side"))
                .put(FRONT, TextureMapping.getBlockTexture(printer, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(printer, "_back"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(printer, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(printer, "_top"))
                .put(KNOB, TextureMapping.getBlockTexture(printer, "_knob"))
                .put(LIGHT, TextureMapping.getBlockTexture(printer, "_light"));
        TextureMapping ready = off.copyAndUpdate(LIGHT, TextureMapping.getBlockTexture(printer, "_light_on"));
        TextureMapping printing = off.copyAndUpdate(LIGHT, TextureMapping.getBlockTexture(printer, "_light_blinking"))
                .put(PAPER, TextureMapping.getBlockTexture(printer, "_paper"))
                .put(PRINTED, TextureMapping.getBlockTexture(printer, "_paper_printed"));
        MultiVariant offModel = BlockModelGenerators.plainVariant(
                shape(0, false).create(printer, off, blockModels.modelOutput));
        MultiVariant readyModel = BlockModelGenerators.plainVariant(
                shape(GLOW, false).createWithSuffix(printer, "_ready", ready, blockModels.modelOutput));
        MultiVariant printingModel = BlockModelGenerators.plainVariant(
                shape(GLOW, true).createWithSuffix(printer, "_on", printing, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(printer)
                .with(PropertyDispatch.initial(PrinterBlock.POWERED, PrinterBlock.ON)
                        .generate((powered, on) -> !powered ? offModel : on ? printingModel : readyModel))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** @param glow how much the light glows, or 0 without power */
    private static ModelTemplate shape(int glow, boolean printing) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(TextureSlot.SIDE)
                .requiredTextureSlot(TextureSlot.TOP).requiredTextureSlot(KNOB).requiredTextureSlot(LIGHT);
        model.element(box -> box.from(0.5F, 0, 4).to(15.5F, 6, 16).allFaces((side, face) -> {
            face.texture(switch (side) {
                case NORTH -> FRONT;
                case SOUTH -> TextureSlot.BACK;
                case UP -> TextureSlot.TOP;
                default -> TextureSlot.SIDE;
            });
            if (side == Direction.SOUTH || side == Direction.DOWN) {
                face.cullface(side);
            }
        }));
        // The lid behind the window, with a gap where the empty maps go in.
        model.element(lid -> lid.from(1.5F, 6, 11).to(14.5F, 7.5F, 12.5F)
                .allFacesExcept((side, face) -> face.texture(TextureSlot.SIDE).uvs(1, 11, 15, 12), Set.of(Direction.DOWN)));
        model.element(lid -> lid.from(1.5F, 6, 13).to(14.5F, 8, 15)
                .allFacesExcept((side, face) -> face.texture(TextureSlot.SIDE).uvs(1, 11, 15, 13), Set.of(Direction.DOWN)));
        // The knob on the right side.
        for (int angle : new int[] {0, 45}) {
            float end = angle == 0 ? 0 : 0.05F;
            model.element(knob -> knob.from(end, 3.75F, 11).to(0.5F, 5.25F, 12.5F)
                    .rotation(turn -> turn.origin(0.25F, 4.5F, 11.75F).singleAxis(Direction.Axis.X, angle))
                    .allFacesExcept((side, face) -> face.texture(KNOB).uvs(0, 0, 16, 16), Set.of(Direction.EAST)));
        }
        model.element(light -> light.from(3.5F, 1.75F, 3.95F).to(4, 2.25F, 3.95F).lightEmission(glow)
                .face(Direction.NORTH, face -> face.texture(LIGHT).uvs(0, 0, 16, 16)));
        if (printing) {
            model.requiredTextureSlot(PAPER).requiredTextureSlot(PRINTED);
            model.element(paper -> paper.from(4, 6, 12.75F).to(12, 13, 12.75F)
                    .rotation(turn -> turn.origin(8, 6, 12.75F).singleAxis(Direction.Axis.X, 15))
                    .face(Direction.NORTH, face -> face.texture(PAPER).uvs(0, 0, 16, 14))
                    .face(Direction.SOUTH, face -> face.texture(PAPER).uvs(0, 0, 16, 14)));
            model.element(paper -> paper.from(6, 2.5F, 0.5F).to(13, 2.5F, 4)
                    .rotation(turn -> turn.origin(8, 2.5F, 4).singleAxis(Direction.Axis.X, -8))
                    .face(Direction.UP, face -> face.texture(PRINTED).uvs(16, 8, 0, 0))
                    .face(Direction.DOWN, face -> face.texture(PAPER).uvs(0, 0, 16, 8)));
        }
        return model.build();
    }
}
