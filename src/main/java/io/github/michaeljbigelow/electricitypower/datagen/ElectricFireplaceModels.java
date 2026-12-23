package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.ElectricFireplaceBlock;
import io.github.michaeljbigelow.electricitypower.block.FireplaceStyle;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Electric Fireplace: a white mantel around an opening. In there are logs and flames, or a red heating element
 * behind a black grid. The front is in the north. ElectricFireplaceBlock has the same shape.
 *
 * <p>With more power, the flames get taller and brighter. The heating element has a texture for every step of the power.
 */
final class ElectricFireplaceModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. The same goes for the back. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot WOOD = TextureSlot.create("wood");
    private static final TextureSlot SLATE = TextureSlot.create("slate");
    private static final TextureSlot HEARTH = TextureSlot.create("hearth");
    private static final TextureSlot LOGS = TextureSlot.create("logs");
    private static final TextureSlot FLAMES = TextureSlot.create("flames");
    private static final TextureSlot ELEMENT = TextureSlot.create("element");
    private static final TextureSlot GRID = TextureSlot.create("grid");

    /** The opening. */
    private static final float LEFT = 2;
    private static final float RIGHT = 14;
    private static final float BOTTOM = 2;
    private static final float TOP = 12;
    private static final float WALL = 8;

    private static final int FULL_GLOW = 15;

    private ElectricFireplaceModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block fireplace = ModBlocks.ELECTRIC_FIREPLACE.get();
        MultiVariant[] flames = new MultiVariant[PowerLevel.STEPS + 1];
        MultiVariant[] grid = new MultiVariant[PowerLevel.STEPS + 1];
        for (int power = 0; power <= PowerLevel.STEPS; power++) {
            String suffix = power == 0 ? "" : power == PowerLevel.STEPS ? "_on" : "_on_" + power;
            flames[power] = BlockModelGenerators.plainVariant(withLogs(power)
                    .createWithSuffix(fireplace, suffix, logTextures(fireplace, power), blockModels.modelOutput));
            grid[power] = BlockModelGenerators.plainVariant(withGrid(power)
                    .createWithSuffix(fireplace, "_grid" + suffix, gridTextures(fireplace, power), blockModels.modelOutput));
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(fireplace)
                .with(PropertyDispatch.initial(ElectricFireplaceBlock.STYLE, ElectricFireplaceBlock.LIT, DimmableLight.POWER)
                        .generate((style, lit, power) -> (style == FireplaceStyle.GRID ? grid : flames)[lit ? power : 0]))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(fireplace, ModelLocationUtils.getModelLocation(fireplace, "_on"));
    }

    private static TextureMapping textures(Block fireplace) {
        return new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(fireplace, "_wood"))
                .put(FRONT, TextureMapping.getBlockTexture(fireplace, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(fireplace, "_back"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(fireplace, "_bottom"))
                .put(WOOD, TextureMapping.getBlockTexture(fireplace, "_wood"))
                .put(SLATE, TextureMapping.getBlockTexture(fireplace, "_slate"))
                .put(HEARTH, TextureMapping.getBlockTexture(fireplace, "_hearth"));
    }

    private static TextureMapping logTextures(Block fireplace, int power) {
        TextureMapping textures = textures(fireplace)
                .put(LOGS, TextureMapping.getBlockTexture(fireplace, power == 0 ? "_logs" : "_logs_on"));
        return power == 0 ? textures : textures.put(FLAMES, TextureMapping.getBlockTexture(fireplace, "_flames"));
    }

    private static TextureMapping gridTextures(Block fireplace, int power) {
        return textures(fireplace).put(GRID, TextureMapping.getBlockTexture(fireplace, "_grid"))
                .put(ELEMENT, TextureMapping.getBlockTexture(fireplace, "_element" + (power == 0 ? "" : "_" + power)));
    }

    /** Everything around the fire. */
    private static ExtendedModelTemplateBuilder mantel() {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(TextureSlot.BOTTOM)
                .requiredTextureSlot(WOOD).requiredTextureSlot(SLATE).requiredTextureSlot(HEARTH);
        model.element(shelf -> shelf.from(0, 14, 0).to(16, 16, 16).allFaces((side, face) -> {
            face.texture(side == Direction.NORTH ? FRONT : side == Direction.SOUTH ? TextureSlot.BACK : WOOD);
            if (side != Direction.DOWN) {
                face.cullface(side);
            }
        }));
        model.element(foot -> foot.from(0, 0, 0).to(16, BOTTOM, 16).allFaces((side, face) -> {
            face.texture(side == Direction.DOWN ? TextureSlot.BOTTOM : side == Direction.SOUTH ? TextureSlot.BACK
                    : side == Direction.NORTH ? FRONT : SLATE);
            if (side != Direction.UP) {
                face.cullface(side);
            }
        }));
        pillar(model, 0, LEFT, Direction.WEST);
        pillar(model, RIGHT, 16, Direction.EAST);
        model.element(beam -> beam.from(LEFT, TOP, 1).to(RIGHT, 14, 16)
                .face(Direction.NORTH, face -> face.texture(FRONT))
                .face(Direction.DOWN, face -> face.texture(HEARTH))
                .face(Direction.SOUTH, face -> face.texture(TextureSlot.BACK).cullface(Direction.SOUTH)));
        model.element(wall -> wall.from(LEFT, BOTTOM, WALL).to(RIGHT, TOP, 16)
                .face(Direction.NORTH, face -> face.texture(HEARTH))
                .face(Direction.SOUTH, face -> face.texture(TextureSlot.BACK).cullface(Direction.SOUTH)));
        return model;
    }

    /** @param outside the side that is at the edge of the block. The other one is a wall of the opening. */
    private static void pillar(ExtendedModelTemplateBuilder model, float x0, float x1, Direction outside) {
        model.element(pillar -> pillar.from(x0, BOTTOM, 1).to(x1, 14, 16).allFacesExcept((side, face) -> {
            face.texture(side == Direction.NORTH ? FRONT : side == Direction.SOUTH ? TextureSlot.BACK
                    : side == outside ? WOOD : HEARTH);
            if (side == Direction.SOUTH || side == outside) {
                face.cullface(side);
            }
        }, Set.of(Direction.UP, Direction.DOWN)));
    }

    /** The logs, and three layers of flames between them, so that the fire looks deep from the side as well. */
    private static ModelTemplate withLogs(int power) {
        ExtendedModelTemplateBuilder model = mantel().requiredTextureSlot(LOGS);
        int glow = power == 0 ? 0 : 7 + Math.round(0.8F * power);
        log(model, 3, BOTTOM, 3, 13, 4, 5, 0, glow / 2);
        log(model, 3.5F, BOTTOM, 5.5F, 12.5F, 4.5F, 7.5F, 0, glow / 2);
        log(model, 4, 4, 4, 12, 5.5F, 5.5F, 22.5F, glow / 2);
        if (power > 0) {
            model.requiredTextureSlot(FLAMES);
            float height = 2.5F + 0.65F * power;
            flames(model, 3.5F, height * 0.75F, 0, glow);
            flames(model, 5.25F, height, 16, glow);
            flames(model, 7.25F, height * 0.9F, 0, glow);
        }
        return model.build();
    }

    /** The last 4 columns of the texture are the ends of the log. */
    private static void log(ExtendedModelTemplateBuilder model, float x0, float y0, float z0, float x1, float y1, float z1,
            float angle, int glow) {
        model.element(log -> {
            log.from(x0, y0, z0).to(x1, y1, z1).lightEmission(glow);
            if (angle != 0) {
                log.rotation(turn -> turn.origin(8, y0, (z0 + z1) / 2).singleAxis(Direction.Axis.Y, angle));
            }
            log.allFacesExcept((side, face) -> {
                if (side.getAxis() == Direction.Axis.X) {
                    face.texture(LOGS).uvs(12, 0, 16, 4);
                } else {
                    float row = side == Direction.UP ? 8 : 2 * z0 % 8;
                    face.texture(LOGS).uvs(0, row, x1 - x0, row + (side == Direction.UP ? z1 - z0 : y1 - y0));
                }
            }, Set.of(Direction.DOWN));
        });
    }

    /** @param u 16 to show the texture from right to left, or 0. So the layers do not look the same. */
    private static void flames(ExtendedModelTemplateBuilder model, float z, float height, float u, int glow) {
        model.element(layer -> layer.from(LEFT + 0.5F, 2.5F, z).to(RIGHT - 0.5F, 2.5F + height, z)
                .lightEmission(glow).shadeDirectionOverride(Direction.UP).ambientOcclusion(false)
                .face(Direction.NORTH, face -> face.texture(FLAMES).uvs(u, 0, 16 - u, 16)));
    }

    /** The glow does not change, because the textures already get darker with less power. */
    private static ModelTemplate withGrid(int power) {
        return mantel().requiredTextureSlot(ELEMENT).requiredTextureSlot(GRID)
                .element(element -> element.from(LEFT, BOTTOM, 6).to(RIGHT, TOP, 6).lightEmission(power == 0 ? 0 : FULL_GLOW)
                        .shadeDirectionOverride(Direction.UP).ambientOcclusion(false)
                        .face(Direction.NORTH, face -> face.texture(ELEMENT)))
                // The bars of the texture are 3 units apart. Like this, one is at the top and one at the bottom.
                .element(grid -> grid.from(LEFT, BOTTOM, 4.5F).to(RIGHT, TOP, 4.5F)
                        .face(Direction.NORTH, face -> face.texture(GRID).uvs(LEFT, 0, RIGHT, TOP - BOTTOM)))
                .build();
    }
}
