package io.github.michaeljbigelow.electricitypower.datagen;

import com.google.common.collect.Iterables;
import com.mojang.math.Quadrant;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlockEntry;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.client.model.generators.template.ElementBuilder;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * Looks of the wiring blocks. A thin wire is a cable from the centre to every connected side, with a round marker at the
 * end. A copy of a vanilla block is the model of that block with a round marker on every connected side.
 */
final class WiringModels {
    /**
     * The marker scheme. The outline tells the direction: power goes in where it is black and out where it is white.
     * The outputs of a junction are copper, the output of the other wiring blocks is gray.
     */
    enum Marker {
        INPUT("marker_copper_black"),
        OUTPUT("marker_gray_white"),
        JUNCTION_OUTPUT("marker_copper_white");

        private final Material texture;

        Marker(String texture) {
            this.texture = new Material(ElectricityPower.id("block/" + texture));
        }

        static Marker ofOutputs(WiringBlock block) {
            return block instanceof JunctionWiringBlock ? JUNCTION_OUTPUT : OUTPUT;
        }
    }

    private static final TextureSlot CABLE = TextureSlot.create("cable");
    private static final TextureSlot INPUT = TextureSlot.create("input");
    private static final TextureSlot OUTPUT = TextureSlot.create("output");

    /** The rows of pixels that make up the round cap: start and end of the row across, then along. */
    private static final int[][] CAP_ROWS = {{4, 5, 6, 10}, {5, 6, 5, 11}, {6, 10, 4, 12}, {10, 11, 5, 11}, {11, 12, 6, 10}};
    private static final int CAP_THICKNESS = 2;

    private static final Map<Direction, VariantMutator> FROM_NORTH = Map.of(
            Direction.DOWN, BlockModelGenerators.X_ROT_90,
            Direction.UP, BlockModelGenerators.X_ROT_270,
            Direction.SOUTH, BlockModelGenerators.Y_ROT_180,
            Direction.WEST, BlockModelGenerators.Y_ROT_270,
            Direction.EAST, BlockModelGenerators.Y_ROT_90);

    private WiringModels() {
    }

    /** Makes the looks of the given thin wires. In the world they are put together from parts that all of them share. */
    static void createWires(BlockModelGenerators blockModels, WiringBlock... blocks) {
        MultiVariant center = part(blockModels, "center", cable(0, 0, true), Marker.OUTPUT);
        MultiVariant input = part(blockModels, "input", cable(Faces.mask(Direction.NORTH), 0, false), Marker.OUTPUT);
        Map<Marker, MultiVariant> outputs = new EnumMap<>(Marker.class);
        for (Marker marker : List.of(Marker.OUTPUT, Marker.JUNCTION_OUTPUT)) {
            outputs.put(marker, part(blockModels, marker.name().toLowerCase(Locale.ROOT),
                    cable(0, Faces.mask(Direction.NORTH), false), marker));
        }
        for (WiringBlock block : blocks) {
            MultiPartGenerator parts = MultiPartGenerator.multiPart(block).with(center);
            addSides(parts, block, input, outputs.get(Marker.ofOutputs(block)));
            blockModels.blockStateOutput.accept(parts);

            // The item is a single model.
            NodeDescriptor node = block.describeNode(block.defaultBlockState());
            cable(node.inputs(), node.outputs(), true)
                    .create(block, textures(Marker.ofOutputs(block)), blockModels.modelOutput);
        }
    }

    /**
     * Makes the looks of the wired copies of vanilla blocks. All of them share the same few models with markers. The rest
     * comes from the game, so no copy needs a model of its own.
     */
    static void createWiredCopies(BlockModelGenerators blockModels, List<WiredBlocks.Copies> allCopies) {
        ModelTemplate oneMarker = markers(0, Faces.mask(Direction.NORTH));
        Map<Marker, MultiVariant> normalSides = new EnumMap<>(Marker.class);
        Map<Marker, MultiVariant> translucentSides = new EnumMap<>(Marker.class);
        for (Marker marker : Marker.values()) {
            Identifier id = ElectricityPower.id("block/wired_block_part_" + marker.name().toLowerCase(Locale.ROOT));
            normalSides.put(marker, BlockModelGenerators.plainVariant(
                    oneMarker.create(id, textures(marker), blockModels.modelOutput)));
            translucentSides.put(marker, BlockModelGenerators.plainVariant(oneMarker.create(
                    id.withSuffix("_translucent"), textures(marker).forceAllTranslucent(), blockModels.modelOutput)));
        }
        // All copies of one shape have the same default state, so their items have the markers on the same sides.
        Map<String, Identifier> itemMarkers = new HashMap<>();
        for (WiredBlocks.Copies copies : allCopies) {
            for (WiredBlocks.Copy<?> copy : copies.all()) {
                WiringBlock block = copy.block().get();
                // The game draws translucent faces last, so ice would cover a normal marker.
                boolean isTranslucent = block.form().original().getBlock() instanceof HalfTransparentBlock;
                Map<Marker, MultiVariant> sides = isTranslucent ? translucentSides : normalSides;
                MultiPartGenerator parts = MultiPartGenerator.multiPart(block).with(baseModel(copies.entry()));
                addSides(parts, block, sides.get(Marker.INPUT), sides.get(Marker.ofOutputs(block)));
                blockModels.blockStateOutput.accept(parts);

                String shape = block.getClass().getSimpleName().replace("WiringBlock", "").toLowerCase(Locale.ROOT);
                Identifier markers = itemMarkers.computeIfAbsent(shape + (isTranslucent ? "_translucent" : ""), name -> {
                    NodeDescriptor node = block.describeNode(block.defaultBlockState());
                    TextureMapping textures = textures(Marker.ofOutputs(block));
                    return markers(node.inputs(), node.outputs()).create(ElectricityPower.id("item/wired_block_markers_" + name),
                            isTranslucent ? textures.forceAllTranslucent() : textures, blockModels.modelOutput);
                });
                blockModels.itemModelOutput.accept(copy.item().get(), ItemModelUtils.composite(
                        ItemModelUtils.plainModel(itemBaseModel(copies.entry())), ItemModelUtils.plainModel(markers)));
            }
        }
    }

    /**
     * The same metal on all sides, with a round marker for electricity and one for redstone. The outlines follow the
     * scheme of {@link Marker}. The one for redstone shines while there is a signal.
     */
    static void createRedstoneConverter(BlockModelGenerators blockModels, Block block) {
        Identifier metal = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(block), blockModels.modelOutput);
        MultiPartGenerator parts = MultiPartGenerator.multiPart(block).with(BlockModelGenerators.plainVariant(metal));
        for (boolean electricityInput : List.of(true, false)) {
            MultiVariant electricity = converterMarker(blockModels, block,
                    electricityInput ? "electricity_input" : "electricity_output",
                    electricityInput ? Marker.INPUT.texture : Marker.JUNCTION_OUTPUT.texture);
            for (Direction side : Direction.values()) {
                parts.with(BlockModelGenerators.condition().term(RedstoneConverterBlock.ELECTRICITY_INPUT, electricityInput)
                        .term(RedstoneConverterBlock.ELECTRICITY, side), onSide(electricity, side));
            }
            for (boolean powered : List.of(false, true)) {
                MultiVariant redstone = converterMarker(blockModels, block,
                        (electricityInput ? "redstone_output" : "redstone_input") + (powered ? "_on" : ""),
                        redstoneMarker(!electricityInput, powered));
                for (Direction side : Direction.values()) {
                    parts.with(BlockModelGenerators.condition().term(RedstoneConverterBlock.ELECTRICITY_INPUT, electricityInput)
                            .term(RedstoneConverterBlock.POWERED, powered)
                            .term(RedstoneConverterBlock.REDSTONE, side), onSide(redstone, side));
                }
            }
        }
        blockModels.blockStateOutput.accept(parts);

        // The icon has the markers on the two sides that can be seen.
        Identifier markers = markers(Faces.mask(Direction.NORTH), Faces.mask(Direction.EAST)).create(
                ElectricityPower.id("item/redstone_converter_markers"),
                new TextureMapping().put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block))
                        .put(INPUT, Marker.INPUT.texture).put(OUTPUT, redstoneMarker(false, false)), blockModels.modelOutput);
        blockModels.itemModelOutput.accept(block.asItem(),
                ItemModelUtils.composite(ItemModelUtils.plainModel(metal), ItemModelUtils.plainModel(markers)));
    }

    private static Material redstoneMarker(boolean input, boolean powered) {
        return new Material(ElectricityPower.id("block/marker_redstone_" + (input ? "black" : "white") + (powered ? "_on" : "")));
    }

    private static MultiVariant converterMarker(BlockModelGenerators blockModels, Block block, String name, Material marker) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block)).put(OUTPUT, marker);
        return BlockModelGenerators.plainVariant(markers(0, Faces.mask(Direction.NORTH)).create(
                ElectricityPower.id("block/redstone_converter_part_" + name), textures, blockModels.modelOutput));
    }

    /** Turns a model that is made for the north side. */
    private static MultiVariant onSide(MultiVariant model, Direction side) {
        VariantMutator rotation = FROM_NORTH.get(side);
        return rotation == null ? model : model.with(rotation);
    }

    private static MultiVariant baseModel(WiredBlockEntry entry) {
        return new MultiVariant(WeightedList.of(entry.baseModel().stream()
                .map(model -> new Weighted<>(new Variant(model.model(), new Variant.SimpleModelState(
                        model.x(), model.y(), model.z(), model.uvLock())), model.weight()))
                .toList()));
    }

    /**
     * Items cannot pick a model at random, so take the first one without a rotation. If there is none, as for glazed
     * terracotta, the item is not rotated like the block. The items of vanilla do the same.
     */
    private static Identifier itemBaseModel(WiredBlockEntry entry) {
        return entry.baseModel().stream()
                .filter(model -> model.x() == Quadrant.R0 && model.y() == Quadrant.R0 && model.z() == Quadrant.R0).findFirst()
                .orElse(entry.baseModel().getFirst()).model();
    }

    /** Only the markers of a full block, flat on its sides. */
    private static ModelTemplate markers(int inputs, int outputs) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE);
        addFlatMarkers(model, inputs, INPUT);
        addFlatMarkers(model, outputs, OUTPUT);
        return model.build();
    }

    private static void addFlatMarkers(ExtendedModelTemplateBuilder model, int sides, TextureSlot marker) {
        if (sides != 0) {
            model.requiredTextureSlot(marker);
        }
        for (Direction side : Faces.directions(sides)) {
            model.element(face -> box(face, side, 0, 0, 0, 16, 0, 16)
                    .face(side, builder -> builder.texture(marker).cullface(side)));
        }
    }

    private static MultiVariant part(BlockModelGenerators blockModels, String name, ModelTemplate model, Marker output) {
        return BlockModelGenerators.plainVariant(
                model.create(ElectricityPower.id("block/wire_part_" + name), textures(output), blockModels.modelOutput));
    }

    private static TextureMapping textures(Marker output) {
        Material cable = TextureMapping.getBlockTexture(Blocks.CONCRETE.gray());
        return new TextureMapping()
                .put(CABLE, cable)
                .put(TextureSlot.PARTICLE, cable)
                .put(INPUT, Marker.INPUT.texture)
                .put(OUTPUT, output.texture);
    }

    /** Adds the models for the inputs and outputs, which are made for the north side, on the sides where they belong. */
    private static void addSides(MultiPartGenerator parts, WiringBlock block, MultiVariant input, MultiVariant output) {
        // A wiring block has one property, which says where its inputs and outputs are.
        Property<?> property = Iterables.getOnlyElement(block.getStateDefinition().getProperties());
        for (Direction side : Direction.values()) {
            parts.with(when(block, property, node -> Faces.directions(node.inputs()).contains(side)), onSide(input, side));
            parts.with(when(block, property, node -> Faces.directions(node.outputs()).contains(side)), onSide(output, side));
        }
    }

    /** The condition for all states of a block whose node fulfills the rule. */
    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> ConditionBuilder when(
            WiringBlock block, Property<T> property, Predicate<NodeDescriptor> rule) {
        List<T> values = property.getPossibleValues().stream()
                .filter(value -> rule.test(block.describeNode(block.defaultBlockState().setValue(property, value))))
                .toList();
        return BlockModelGenerators.condition().term(property, values.getFirst(),
                values.subList(1, values.size()).toArray(count -> (T[]) new Comparable<?>[count]));
    }

    private static ModelTemplate cable(int inputs, int outputs, boolean withCenter) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(CABLE);
        if (withCenter) {
            model.element(center -> center.from(6, 6, 6).to(10, 10, 10).allFaces((side, face) -> face.texture(CABLE)));
        }
        if (inputs != 0) {
            model.requiredTextureSlot(INPUT);
            Faces.directions(inputs).forEach(side -> addArm(model, side, INPUT));
        }
        if (outputs != 0) {
            model.requiredTextureSlot(OUTPUT);
            Faces.directions(outputs).forEach(side -> addArm(model, side, OUTPUT));
        }
        return model.build();
    }

    /** Adds the cable from the centre to one side and the cap at the end of it. */
    private static void addArm(ExtendedModelTemplateBuilder model, Direction side, TextureSlot marker) {
        model.element(arm -> box(arm, side, CAP_THICKNESS, 6, 6, 10, 6, 10)
                .allFacesExcept((faceSide, face) -> face.texture(CABLE), Set.of(side, side.getOpposite())));
        for (int[] row : CAP_ROWS) {
            model.element(cap -> box(cap, side, 0, CAP_THICKNESS, row[0], row[1], row[2], row[3])
                    .allFaces((faceSide, face) -> {
                        face.texture(marker);
                        if (faceSide == side) {
                            face.cullface(side);
                        } else if (faceSide != side.getOpposite()) {
                            // The rim has the colour of the outline, so that the direction can be seen from the side.
                            face.uvs(7, 4, 9, 5);
                        }
                    }));
        }
    }

    /** Sets the size of an element from its distance to one side of the block, and the size across and along that side. */
    private static ElementBuilder box(ElementBuilder element, Direction side, int near, int far,
            int across0, int across1, int along0, int along1) {
        boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        int depth0 = positive ? 16 - far : near;
        int depth1 = positive ? 16 - near : far;
        return switch (side.getAxis()) {
            case X -> element.from(depth0, across0, along0).to(depth1, across1, along1);
            case Y -> element.from(along0, depth0, across0).to(along1, depth1, across1);
            case Z -> element.from(along0, across0, depth0).to(along1, across1, depth1);
        };
    }
}
