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

/**
 * The look of the Exterior Wall Lamp: a bronze lantern with frosted glass behind a lattice. It hangs at a bracket with two posts
 * and a beam. The front is in the north and the wall in the south. ExteriorWallLampBlock has the same shape.
 */
final class ExteriorWallLampModels {
    private static final TextureSlot METAL = TextureSlot.create("metal");
    private static final TextureSlot GLASS = TextureSlot.create("glass");
    private static final TextureSlot LATTICE = TextureSlot.create("lattice");

    /** The lantern is the same on all four sides. These are its edges, and those of the opening for the glass. */
    private static final float LEFT = 4;
    private static final float RIGHT = 12;
    private static final float BOTTOM = 1;
    private static final float TOP = 10;
    private static final float POST = 0.75F;
    private static final float RAIL = 1;
    /** How far the lattice and the glass are behind the posts. */
    private static final float LATTICE_DEPTH = 0.25F;
    private static final float GLASS_DEPTH = 0.5F;

    private ExteriorWallLampModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block lamp = ModBlocks.EXTERIOR_WALL_LAMP.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(lamp, "_metal"))
                .put(METAL, TextureMapping.getBlockTexture(lamp, "_metal"))
                .put(GLASS, TextureMapping.getBlockTexture(lamp, "_glass"))
                .put(LATTICE, TextureMapping.getBlockTexture(lamp, "_lattice"));
        TextureMapping on = off.copyAndUpdate(GLASS, TextureMapping.getBlockTexture(lamp, "_glass_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp)
                .with(ModModelProvider.dimmableModels(lamp,
                        BlockModelGenerators.plainVariant(shape(0).create(lamp, off, blockModels.modelOutput)),
                        (glow, suffix) -> shape(glow).createWithSuffix(lamp, suffix, on, blockModels.modelOutput)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** @param glow how much the glass glows, or 0 while the lamp is off */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(METAL).requiredTextureSlot(GLASS).requiredTextureSlot(LATTICE);
        // The plate at the wall, with a raised panel on it
        metal(model, 4.5F, 2, 15.25F, 11.5F, 13, 16);
        metal(model, 5.25F, 2.75F, 14.75F, 10.75F, 12.25F, 15.25F);
        addLantern(model, glow);
        // The wide roof and the small one on top of it
        metal(model, 2.5F, TOP, 2.5F, 13.5F, TOP + 0.75F, 13.5F);
        metal(model, 5.5F, 10.75F, 5.5F, 10.5F, 11.75F, 10.5F);
        metal(model, 4.75F, 11.75F, 4.75F, 11.25F, 12.25F, 11.25F);
        metal(model, 6, 12.25F, 6, 10, 12.75F, 10);
        // The bracket: a post on the roof, one at the wall, a beam through both and an arm to the wall
        addPost(model, 8, 12.75F);
        addPost(model, 13.25F, 10.75F);
        metal(model, 7.5F, 13.5F, 5.75F, 8.5F, 14.5F, 14.75F);
        metal(model, 7.5F, 11, 13.25F, 8.5F, 12, 15);
        return model.build();
    }

    /** A post with a cap and a ring below it. */
    private static void addPost(ExtendedModelTemplateBuilder model, float z, float bottom) {
        metal(model, 7.25F, bottom, z - 0.75F, 8.75F, 15.5F, z + 0.75F);
        metal(model, 7, 14.75F, z - 1, 9, 15, z + 1);
        metal(model, 7, 15.5F, z - 1, 9, 16, z + 1);
    }

    private static void addLantern(ExtendedModelTemplateBuilder model, int glow) {
        for (float x : new float[] {LEFT, RIGHT - POST}) {
            for (float z : new float[] {LEFT, RIGHT - POST}) {
                metal(model, x, BOTTOM, z, x + POST, TOP, z + POST);
            }
        }
        for (float y : new float[] {BOTTOM, TOP - RAIL}) {
            metal(model, LEFT + POST, y, LEFT, RIGHT - POST, y + RAIL, LEFT + POST);
            metal(model, LEFT + POST, y, RIGHT - POST, RIGHT - POST, y + RAIL, RIGHT);
            metal(model, LEFT, y, LEFT + POST, LEFT + POST, y + RAIL, RIGHT - POST);
            metal(model, RIGHT - POST, y, LEFT + POST, RIGHT, y + RAIL, RIGHT - POST);
        }
        // The glass is a box that is open at the top, where the roof is. Its bottom can be seen from below.
        model.element(glass -> {
            glass.from(LEFT + GLASS_DEPTH, BOTTOM + 0.5F, LEFT + GLASS_DEPTH)
                    .to(RIGHT - GLASS_DEPTH, TOP, RIGHT - GLASS_DEPTH).lightEmission(glow);
            for (Direction side : Direction.values()) {
                if (side != Direction.UP) {
                    glass.face(side, face -> face.texture(GLASS).uvs(0, 0, 16, 16));
                }
            }
        });
        // Only the pattern itself, so the glass shines through. The sides of this box are around the opening.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean alongX = side.getAxis() == Direction.Axis.Z;
            float depth = side.getAxisDirection() == Direction.AxisDirection.NEGATIVE
                    ? LEFT + LATTICE_DEPTH : RIGHT - LATTICE_DEPTH;
            float near = LEFT + POST;
            float far = RIGHT - POST;
            model.element(lattice -> lattice
                    .from(alongX ? near : depth, BOTTOM + RAIL, alongX ? depth : near)
                    .to(alongX ? far : depth, TOP - RAIL, alongX ? depth : far)
                    .face(side, face -> face.texture(LATTICE).uvs(0, 0, 16, 16)));
        }
    }

    /** A box of bronze. Its light upper edge and its dark lower one come from the texture. */
    private static void metal(ExtendedModelTemplateBuilder model, float x0, float y0, float z0, float x1, float y1, float z1) {
        model.element(part -> part.from(x0, y0, z0).to(x1, y1, z1).allFaces((side, face) -> {
            float width = side.getAxis() == Direction.Axis.X ? z1 - z0 : x1 - x0;
            float height = side.getAxis().isVertical() ? z1 - z0 : y1 - y0;
            face.texture(METAL).uvs(0, 0, Math.max(1, width), Math.max(1, height));
            if (side == Direction.SOUTH && z1 == 16) {
                face.cullface(side);
            }
        }));
    }
}
