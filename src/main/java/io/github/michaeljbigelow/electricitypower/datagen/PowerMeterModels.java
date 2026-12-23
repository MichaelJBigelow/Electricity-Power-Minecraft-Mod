package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.MeterConnections;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Power Meter: a grey box with a round meter under glass, like the ones at the wall of a house. Its display
 * faces north. PowerMeterBlock has the same shape, and PowerMeterRenderer writes on the display.
 *
 * <p>A pipe leads to every connected side. As long as another wire can be connected, the free sides have the marker for
 * power in both directions.
 */
final class PowerMeterModels {
    private static final TextureSlot BOX = TextureSlot.create("box");
    /** Plain colours. */
    private static final TextureSlot PARTS = TextureSlot.create("parts");
    private static final TextureSlot FACE = TextureSlot.create("face");
    private static final TextureSlot GLASS = TextureSlot.create("glass");
    private static final TextureSlot GLASS_FRONT = TextureSlot.create("glass_front");
    private static final TextureSlot MARKER = TextureSlot.create("marker");

    /** Round parts have this many corners. Every bar goes from one side of them to the opposite one. */
    private static final int CORNERS = 16;
    private static final int BARS = CORNERS / 2;
    private static final int MIDDLE = 8;

    /** The parts of the texture with the plain colours: white plastic and silver metal. */
    private static final float[] WHITE = {1, 1, 7, 7};
    private static final float[] SILVER = {9, 1, 15, 7};

    /** How far the sides of the box are from the sides of the block, except at the back. */
    private static final int BOX_INSET = 2;
    /** Keeps flat pictures from flickering in front of what is behind them. */
    private static final float GAP = 0.02F;

    private PowerMeterModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block meter = ModBlocks.POWER_METER.get();
        Material box = TextureMapping.getBlockTexture(meter, "_box");
        TextureMapping textures = new TextureMapping().put(TextureSlot.PARTICLE, box).put(BOX, box)
                .put(PARTS, TextureMapping.getBlockTexture(meter, "_parts"))
                .put(FACE, TextureMapping.getBlockTexture(meter, "_face"))
                .put(GLASS, TextureMapping.getBlockTexture(meter, "_glass"))
                .put(GLASS_FRONT, TextureMapping.getBlockTexture(meter, "_glass_front"))
                .put(MARKER, new Material(ElectricityPower.id("block/marker_copper")));

        Identifier body = body().create(meter, textures, blockModels.modelOutput);
        Identifier glass = glass().createWithSuffix(meter, "_part_glass", textures, blockModels.modelOutput);
        Identifier pipe = pipes(Direction.NORTH).createWithSuffix(meter, "_part_pipe", textures, blockModels.modelOutput);
        Identifier marker = marker(BOX_INSET).createWithSuffix(meter, "_part_marker", textures, blockModels.modelOutput);
        Identifier backMarker = marker(0).createWithSuffix(meter, "_part_marker_back", textures, blockModels.modelOutput);

        MultiPartGenerator parts = MultiPartGenerator.multiPart(meter);
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (Identifier model : List.of(body, glass)) {
                parts.with(BlockModelGenerators.condition().term(PowerMeterBlock.FACING, front), towards(model, front));
            }
            for (MeterConnections.Side side : MeterConnections.Side.values()) {
                boolean isBack = side == MeterConnections.Side.BACK;
                Direction direction = side.direction(front);
                // The box itself reaches the back.
                if (!isBack) {
                    parts.with(when(front, connections -> connections.contains(side)), towards(pipe, direction));
                }
                parts.with(when(front, connections -> !connections.isFull() && !connections.contains(side)),
                        towards(isBack ? backMarker : marker, direction));
            }
        }
        blockModels.blockStateOutput.accept(parts);

        // The icon has a pipe at the top and at the bottom.
        Identifier itemPipes = pipes(Direction.UP, Direction.DOWN).create(
                ElectricityPower.id("item/power_meter_pipes"), textures, blockModels.modelOutput);
        blockModels.itemModelOutput.accept(meter.asItem(), ItemModelUtils.composite(ItemModelUtils.plainModel(body),
                ItemModelUtils.plainModel(itemPipes), ItemModelUtils.plainModel(glass)));
    }

    private static MultiVariant towards(Identifier model, Direction side) {
        return WiringModels.onSide(BlockModelGenerators.plainVariant(model), side);
    }

    private static ConditionBuilder when(Direction front, Predicate<MeterConnections> rule) {
        MeterConnections[] values = Arrays.stream(MeterConnections.values()).filter(rule).toArray(MeterConnections[]::new);
        return BlockModelGenerators.condition().term(PowerMeterBlock.FACING, front)
                .term(PowerMeterBlock.CONNECTIONS, values[0], Arrays.copyOfRange(values, 1, values.length));
    }

    private static ExtendedModelTemplateBuilder builder(TextureSlot... textures) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE);
        for (TextureSlot texture : textures) {
            model.requiredTextureSlot(texture);
        }
        return model;
    }

    /** The box, the metal ring around the meter, and the meter with everything on its front. */
    private static ModelTemplate body() {
        ExtendedModelTemplateBuilder model = builder(BOX, PARTS, FACE);
        model.element(box -> box.from(2, 2, 5).to(14, 14, 16).allFaces((side, face) -> {
            face.texture(BOX).uvs(2, 2, 14, 14);
            if (side == Direction.SOUTH) {
                face.cullface(side);
            }
        }));
        addRoundPart(model, 6, 4, 5, SILVER);
        addRoundPart(model, 5, 2, 4, WHITE);
        addPicture(model, 5, 2 - GAP, FACE);
        return model.build();
    }

    /** The game draws translucent parts last, so the writing on the display can be seen through the glass. */
    private static ModelTemplate glass() {
        ExtendedModelTemplateBuilder model = builder(GLASS, GLASS_FRONT);
        float radius = 5.5F;
        float front = 0.75F;
        // The far side is seen through the front, so every pane has two sides.
        for (int i = 0; i < CORNERS; i++) {
            float angle = i * 360F / CORNERS;
            model.element(pane -> pane.from(MIDDLE - halfWidth(radius), MIDDLE + radius, front)
                    .to(MIDDLE + halfWidth(radius), MIDDLE + radius, 4)
                    .rotation(rotation -> rotation.origin(MIDDLE, MIDDLE, MIDDLE).singleAxis(Direction.Axis.Z, angle))
                    .face(Direction.UP, face -> face.texture(GLASS).uvs(0, 0, 16, 16))
                    .face(Direction.DOWN, face -> face.texture(GLASS).uvs(0, 16, 16, 0)));
        }
        addPicture(model, radius, front, GLASS_FRONT);
        return model.build();
    }

    /** Half as wide as one of the edges of a round part. */
    private static float halfWidth(float radius) {
        return radius * (float) Math.tan(Math.PI / CORNERS);
    }

    /** A round part in the middle of the front, in one plain colour. */
    private static void addRoundPart(ExtendedModelTemplateBuilder model, float radius, float front, float back, float[] color) {
        for (int i = 0; i < BARS; i++) {
            float angle = i * 180F / BARS;
            model.element(bar -> {
                bar.from(MIDDLE - halfWidth(radius), MIDDLE - radius, front).to(MIDDLE + halfWidth(radius), MIDDLE + radius, back)
                        .rotation(rotation -> rotation.origin(MIDDLE, MIDDLE, MIDDLE).singleAxis(Direction.Axis.Z, angle));
                for (Direction side : List.of(Direction.UP, Direction.DOWN, Direction.NORTH)) {
                    bar.face(side, face -> face.texture(PARTS).uvs(color[0], color[1], color[2], color[3]));
                }
            });
        }
    }

    /** A flat picture in front of a round part. The texture is a view of the whole block. */
    private static void addPicture(ExtendedModelTemplateBuilder model, float radius, float front, TextureSlot texture) {
        model.element(picture -> picture.from(MIDDLE - radius, MIDDLE - radius, front)
                .to(MIDDLE + radius, MIDDLE + radius, front)
                .face(Direction.NORTH, face -> face.texture(texture)));
    }

    /** Pipes that are as thick as a wire, with a collar where they meet the box. */
    private static ModelTemplate pipes(Direction... sides) {
        ExtendedModelTemplateBuilder model = builder(BOX);
        for (Direction side : Faces.directions(Faces.mask(sides))) {
            model.element(pipe -> WiringModels.box(pipe, side, 0, BOX_INSET, 6, 10, 6, 10)
                    .allFacesExcept((direction, face) -> {
                        face.texture(BOX).uvs(5, 5, 9, 9);
                        if (direction == side) {
                            face.cullface(side);
                        }
                    }, Set.of(side.getOpposite())));
            model.element(collar -> WiringModels.box(collar, side, BOX_INSET - 1, BOX_INSET, 5, 11, 5, 11)
                    .allFacesExcept((direction, face) -> face.texture(BOX).uvs(2, 2, 14, 4), Set.of(side.getOpposite())));
        }
        return model.build();
    }

    /** A marker that is as big as the end of a wire. It is made for the north side, at the given distance from it. */
    private static ModelTemplate marker(float distance) {
        return builder(MARKER).element(marker -> marker.from(6, 6, distance - GAP).to(10, 10, distance - GAP)
                .face(Direction.NORTH, face -> face.texture(MARKER).uvs(5, 5, 11, 11))).build();
    }
}
