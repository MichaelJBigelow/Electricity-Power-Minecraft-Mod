package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Vintage Radio: a cabinet with a fluted column on both sides, a dial and knobs at the top, and cloth in front
 * of the speaker. The front is in the north, and the plug in the south. VintageRadioBlock has the same shape.
 *
 * <p>The needle of the dial is a model of its own, one for every channel.
 */
final class VintageRadioModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot WOOD = TextureSlot.create("wood");
    private static final TextureSlot COLUMN = TextureSlot.create("column");
    private static final TextureSlot DIAL = TextureSlot.create("dial");
    private static final TextureSlot KNOB = TextureSlot.create("knob");
    private static final TextureSlot NEEDLE = TextureSlot.create("needle");

    private static final int GLOW = 15;
    /** Where the needle is on the first channel, and how far it moves for the next one. The dial has a line at each place. */
    private static final float FIRST_CHANNEL = 10.7F;
    private static final float CHANNEL_STEP = 0.6F;

    private VintageRadioModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block radio = ModBlocks.VINTAGE_RADIO.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(radio, "_wood"))
                .put(FRONT, TextureMapping.getBlockTexture(radio, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(radio, "_back"))
                .put(WOOD, TextureMapping.getBlockTexture(radio, "_wood"))
                .put(COLUMN, TextureMapping.getBlockTexture(radio, "_column"))
                .put(DIAL, TextureMapping.getBlockTexture(radio, "_dial"))
                .put(KNOB, TextureMapping.getBlockTexture(radio, "_knob"));
        TextureMapping on = off.copyAndUpdate(DIAL, TextureMapping.getBlockTexture(radio, "_dial_on"));
        MultiVariant idle = BlockModelGenerators.plainVariant(cabinet(0).create(radio, off, blockModels.modelOutput));
        MultiVariant running = BlockModelGenerators.plainVariant(
                cabinet(GLOW).createWithSuffix(radio, "_on", on, blockModels.modelOutput));
        MultiVariant[] needles = new MultiVariant[VintageRadioBlock.CHANNELS + 1];
        TextureMapping needle = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(radio, "_wood"))
                .put(NEEDLE, TextureMapping.getBlockTexture(radio, "_needle"));
        for (int channel = 1; channel <= VintageRadioBlock.CHANNELS; channel++) {
            needles[channel] = BlockModelGenerators.plainVariant(
                    needle(channel).createWithSuffix(radio, "_needle_" + channel, needle, blockModels.modelOutput));
        }

        MultiPartGenerator parts = MultiPartGenerator.multiPart(radio);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (boolean powered : new boolean[] {false, true}) {
                for (boolean isOn : new boolean[] {false, true}) {
                    parts.with(BlockModelGenerators.condition().term(VintageRadioBlock.FACING, front)
                            .term(VintageRadioBlock.POWERED, powered).term(VintageRadioBlock.ON, isOn),
                            WiringModels.onSide(powered && isOn ? running : idle, front));
                }
            }
            for (int channel = 1; channel <= VintageRadioBlock.CHANNELS; channel++) {
                parts.with(BlockModelGenerators.condition().term(VintageRadioBlock.FACING, front)
                        .term(VintageRadioBlock.CHANNEL, channel), WiringModels.onSide(needles[channel], front));
            }
        }
        blockModels.blockStateOutput.accept(parts);
    }

    /** @param glow how much the dial glows, or 0 while the radio is off */
    private static ModelTemplate cabinet(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(WOOD)
                .requiredTextureSlot(COLUMN).requiredTextureSlot(DIAL).requiredTextureSlot(KNOB);
        // The panel between the columns.
        model.element(panel -> panel.from(3.5F, 1, 6).to(12.5F, 15, 16)
                .face(Direction.NORTH, face -> face.texture(FRONT))
                .face(Direction.SOUTH, face -> face.texture(TextureSlot.BACK).cullface(Direction.SOUTH)));
        column(model, 1.5F, 3.5F);
        column(model, 12.5F, 14.5F);
        // The top and the foot stand out a little.
        slab(model, 15, 16);
        slab(model, 0, 1);
        // Two bars in front of the cloth.
        bar(model, 3);
        bar(model, 4.5F);
        model.element(frame -> frame.from(4, 9.25F, 5.5F).to(12, 13.75F, 6)
                .allFacesExcept((side, face) -> face.texture(FRONT), Set.of(Direction.SOUTH)));
        model.element(dial -> dial.from(4.75F, 9.75F, 5.4F).to(11.25F, 13.25F, 5.4F).lightEmission(glow)
                .face(Direction.NORTH, face -> face.texture(DIAL).uvs(0, 0, 16, 16)));
        for (float x : new float[] {5.25F, 8, 10.75F}) {
            knob(model, x, 8.1F);
        }
        return model.build();
    }

    private static void column(ExtendedModelTemplateBuilder model, float x0, float x1) {
        model.element(column -> column.from(x0, 1, 5.5F).to(x1, 15, 16).allFacesExcept((side, face) -> {
            if (side == Direction.NORTH) {
                face.texture(COLUMN).uvs(0, 1, 4, 15);
            } else if (side == Direction.SOUTH) {
                face.texture(TextureSlot.BACK).cullface(side);
            } else {
                face.texture(WOOD);
            }
        }, Set.of(Direction.UP, Direction.DOWN)));
    }

    private static void slab(ExtendedModelTemplateBuilder model, float y0, float y1) {
        model.element(slab -> slab.from(1, y0, 5).to(15, y1, 16).allFaces((side, face) -> {
            face.texture(side == Direction.NORTH ? FRONT : side == Direction.SOUTH ? TextureSlot.BACK : WOOD);
            if (side == Direction.SOUTH || side == (y0 == 0 ? Direction.DOWN : Direction.UP)) {
                face.cullface(side);
            }
        }));
    }

    private static void bar(ExtendedModelTemplateBuilder model, float y) {
        model.element(bar -> bar.from(3.5F, y, 5.6F).to(12.5F, y + 0.5F, 6)
                .face(Direction.NORTH, face -> face.texture(FRONT))
                .face(Direction.UP, face -> face.texture(FRONT).uvs(3.5F, 12.5F, 12.5F, 13))
                .face(Direction.DOWN, face -> face.texture(FRONT).uvs(3.5F, 12.5F, 12.5F, 13)));
    }

    /** Two boxes, one of them turned, look almost round. */
    private static void knob(ExtendedModelTemplateBuilder model, float x, float y) {
        for (int angle : new int[] {0, 45}) {
            float front = angle == 0 ? 5.3F : 5.35F;
            model.element(part -> part.from(x - 0.5F, y - 0.5F, front).to(x + 0.5F, y + 0.5F, 6)
                    .rotation(turn -> turn.origin(x, y, 5.5F).singleAxis(Direction.Axis.Z, angle))
                    .allFacesExcept((side, face) -> {
                        if (side == Direction.NORTH) {
                            face.texture(KNOB).uvs(0, 0, 16, 16);
                        } else {
                            face.texture(KNOB).uvs(0, 0, 16, 2);
                        }
                    }, Set.of(Direction.SOUTH)));
        }
    }

    private static ModelTemplate needle(int channel) {
        float x = FIRST_CHANNEL - (channel - 1) * CHANNEL_STEP;
        return ExtendedModelTemplateBuilder.builder().requiredTextureSlot(TextureSlot.PARTICLE).requiredTextureSlot(NEEDLE)
                .element(needle -> needle.from(x - 0.1F, 10, 5.35F).to(x + 0.1F, 12.75F, 5.35F)
                        .face(Direction.NORTH, face -> face.texture(NEEDLE).uvs(0, 0, 16, 16)))
                .build();
    }
}
