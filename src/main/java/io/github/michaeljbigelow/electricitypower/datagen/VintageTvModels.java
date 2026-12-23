package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;
import net.neoforged.neoforge.client.model.generators.template.FaceBuilder;

/**
 * The look of the Vintage TV: a wooden cabinet on four splayed legs, with a cream frame around the screen and two brass knobs
 * next to it. The front is in the north, and the plug in the south. VintageTvBlock has the same shape.
 */
final class VintageTvModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot WOOD = TextureSlot.create("wood");
    private static final TextureSlot SCREEN = TextureSlot.create("screen");
    private static final TextureSlot KNOB = TextureSlot.create("knob");
    private static final TextureSlot LEG = TextureSlot.create("leg");

    /** The lower edge of the cabinet. */
    private static final float BOTTOM = 3;
    /** How far the legs lean outwards, in degrees. */
    private static final float SPLAY = 12;
    private static final int GLOW = 15;

    private VintageTvModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block tv = ModBlocks.VINTAGE_TV.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(tv, "_wood"))
                .put(FRONT, TextureMapping.getBlockTexture(tv, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(tv, "_back"))
                .put(WOOD, TextureMapping.getBlockTexture(tv, "_wood"))
                .put(SCREEN, TextureMapping.getBlockTexture(tv, "_screen"))
                .put(KNOB, TextureMapping.getBlockTexture(tv, "_knob"))
                .put(LEG, TextureMapping.getBlockTexture(tv, "_leg"));
        TextureMapping on = off.copyAndUpdate(SCREEN, TextureMapping.getBlockTexture(tv, "_screen_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(tv)
                .with(ModModelProvider.whileRunning(
                        BlockModelGenerators.plainVariant(shape(GLOW).createWithSuffix(tv, "_on", on, blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(shape(0).create(tv, off, blockModels.modelOutput))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** @param glow how much the screen glows, or 0 while the TV is off */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(WOOD)
                .requiredTextureSlot(SCREEN).requiredTextureSlot(KNOB).requiredTextureSlot(LEG);
        model.element(cabinet -> cabinet.from(0, BOTTOM, 1).to(16, 16, 16).allFaces((side, face) -> {
            face.texture(side == Direction.NORTH ? FRONT : side == Direction.SOUTH ? TextureSlot.BACK : WOOD);
            if (side == Direction.SOUTH) {
                face.cullface(side);
            }
        }));
        // The edge of the cabinet stands out around the front.
        edge(model, 0, 15, 16, 16);
        edge(model, 0, BOTTOM, 16, BOTTOM + 1);
        edge(model, 0, BOTTOM + 1, 1, 15);
        edge(model, 15, BOTTOM + 1, 16, 15);
        // The frame of the screen touches the edge at the top and on one side, so only two of its narrow sides can be seen.
        model.element(frame -> frame.from(4.5F, 6, 0.5F).to(15, 15, 1)
                .face(Direction.NORTH, face -> face.texture(FRONT))
                .face(Direction.WEST, face -> face.texture(FRONT).uvs(10.5F, 1.5F, 11, 9.5F))
                .face(Direction.DOWN, face -> face.texture(FRONT).uvs(2, 9, 11, 9.5F)));
        model.element(screen -> screen.from(5.25F, 7, 0.4F).to(14.25F, 14, 0.4F).lightEmission(glow)
                .face(Direction.NORTH, face -> face.texture(SCREEN).uvs(0, 0, 16, 16)));
        knob(model, 2.75F, 13);
        knob(model, 2.75F, 10);
        leg(model, 2, 2, SPLAY, -SPLAY);
        leg(model, 12.5F, 2, SPLAY, SPLAY);
        leg(model, 2, 12.5F, -SPLAY, -SPLAY);
        leg(model, 12.5F, 12.5F, -SPLAY, SPLAY);
        return model.build();
    }

    private static void edge(ExtendedModelTemplateBuilder model, float x0, float y0, float x1, float y1) {
        model.element(part -> part.from(x0, y0, 0).to(x1, y1, 1).allFacesExcept((side, face) ->
                face.texture(side == Direction.NORTH ? FRONT : WOOD), Set.of(Direction.SOUTH)));
    }

    /** Two boxes, one of them turned, look almost round. */
    private static void knob(ExtendedModelTemplateBuilder model, float x, float y) {
        model.element(part -> part.from(x - 1, y - 1, 0.3F).to(x + 1, y + 1, 1)
                .allFacesExcept((side, face) -> knobFace(side, face), Set.of(Direction.SOUTH)));
        model.element(part -> part.from(x - 1, y - 1, 0.35F).to(x + 1, y + 1, 1)
                .rotation(turn -> turn.origin(x, y, 0.5F).singleAxis(Direction.Axis.Z, 45))
                .allFacesExcept((side, face) -> knobFace(side, face), Set.of(Direction.SOUTH)));
    }

    private static void knobFace(Direction side, FaceBuilder face) {
        if (side == Direction.NORTH) {
            face.texture(KNOB).uvs(0, 0, 16, 16);
        } else {
            face.texture(KNOB).uvs(0, 0, 16, 2);
        }
    }

    /** The upper end is hidden in the cabinet, so that there is no gap where the leg leans. */
    private static void leg(ExtendedModelTemplateBuilder model, float x, float z, float angleX, float angleZ) {
        model.element(part -> part.from(x, 0.1F, z).to(x + 1.5F, BOTTOM + 0.5F, z + 1.5F)
                .rotation(lean -> lean.origin(x + 0.75F, BOTTOM + 0.5F, z + 0.75F).eulerXYZ(angleX, 0, angleZ))
                .allFacesExcept((side, face) -> {
                    face.texture(LEG);
                    if (side == Direction.DOWN) {
                        face.uvs(0, 14, 2, 16);
                    } else {
                        face.uvs(0, 0, 4, 16);
                    }
                }, Set.of(Direction.UP)));
    }
}
