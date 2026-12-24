package io.github.michaeljbigelow.electricitypower.datagen;

import com.google.common.collect.Iterables;
import com.mojang.math.Quadrant;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.FacadeBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.Face;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlockEntry;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.Arrays;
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
import org.jspecify.annotations.Nullable;

/**
 * Looks of the wiring blocks. A thin wire is a cable from the centre to every connected side, so a line of them looks like
 * one long cable. A copy of a vanilla block is the model of that block with a square marker on every connected side. Outlets,
 * switches and doorbells also have their cover plate at the front.
 */
final class WiringModels {
    /**
     * The marker scheme for sides of full blocks. The outline tells the direction: power goes in where it is black and out
     * where it is white. Without an outline, it goes both ways.
     */
    enum Marker {
        BOTH_WAYS("marker_copper"),
        INPUT("marker_copper_black"),
        OUTPUT("marker_copper_white");

        private final Material texture;

        Marker(String texture) {
            this.texture = new Material(ElectricityPower.id("block/" + texture));
        }
    }

    private static final TextureSlot CABLE = TextureSlot.create("cable");
    /** Where the cable is cut off. Only seen at the end of a line. */
    private static final TextureSlot CABLE_END = TextureSlot.create("cable_end");
    private static final TextureSlot MARKER = TextureSlot.create("marker");
    private static final TextureSlot OTHER_MARKER = TextureSlot.create("other_marker");

    // The textures of the front of an outlet, a switch and a doorbell, without the block around them.
    private static final String OUTLET_COVER = "outlet_cover";
    private static final String OUTLET_COVER_ON = "outlet_cover_on";
    private static final String OUTLET_COVER_OVERLOADED = "outlet_cover_overloaded";
    private static final String SWITCH_COVER = "switch_cover";
    private static final String SWITCH_COVER_ON = "switch_cover_on";
    private static final String DOORBELL_COVER = "doorbell_cover";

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
        int north = Faces.mask(Direction.NORTH);
        MultiVariant arm = part(blockModels, "arm", cable(north, 0));
        MultiVariant side = part(blockModels, "side", cable(0, north));
        for (WiringBlock block : blocks) {
            MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
            addToSides(parts, block, arm, true);
            addToSides(parts, block, side, false);
            blockModels.blockStateOutput.accept(parts);

            // The item is a single model.
            int ends = ends(block.describeNode(block.defaultBlockState()));
            cable(ends, Face.ALL & ~ends).create(block, cableTextures(), blockModels.modelOutput);
        }
    }

    /**
     * Makes the looks of the wired copies of vanilla blocks. All of them share the same few models with markers. The rest
     * comes from the game, so no copy needs a model of its own.
     */
    static void createWiredCopies(BlockModelGenerators blockModels, List<WiredBlocks.Copies> allCopies) {
        CopyParts normal = CopyParts.create(blockModels, false);
        // The game draws translucent faces last, so ice would cover a normal marker.
        CopyParts translucent = CopyParts.create(blockModels, true);
        for (WiredBlocks.Copies copies : allCopies) {
            CopyParts looks = copies.original() instanceof HalfTransparentBlock ? translucent : normal;
            for (WiredBlocks.Kind kind : WiredBlocks.Kind.values()) {
                WiredBlocks.Copy<?> copy = copies.get(kind);
                MultiPartGenerator parts = MultiPartGenerator.multiPart(copy.block().get()).with(baseModel(copies.entry()));
                switch (copy.block().get()) {
                    case WiringBlock wire -> addToSides(parts, wire, looks.marker, true);
                    case OutletBlock outlet -> addOutlet(parts, looks);
                    case SwitchBlock toggle -> addSwitch(parts, looks);
                    case DoorbellBlock doorbell -> addDoorbell(parts, looks);
                    default -> throw new IllegalStateException("No look for " + copy.block().getId());
                }
                blockModels.blockStateOutput.accept(parts);
                blockModels.itemModelOutput.accept(copy.item().get(), ItemModelUtils.composite(
                        ItemModelUtils.plainModel(itemBaseModel(copies.entry())), ItemModelUtils.plainModel(looks.items.get(kind))));
            }
        }
    }

    /**
     * What is drawn on top of the vanilla models. The models for blocks are made for the north side.
     *
     * @param marker for sides where power gets in and out
     * @param inputMarker for sides where it only gets in
     * @param covers the cover plates of outlets, switches and doorbells, by the names of their textures
     * @param items everything that an item has on its sides. All copies of one kind have the same default state
     */
    private record CopyParts(MultiVariant marker, MultiVariant inputMarker, Map<String, MultiVariant> covers,
            Map<WiredBlocks.Kind, Identifier> items) {
        static CopyParts create(BlockModelGenerators blockModels, boolean isTranslucent) {
            String suffix = isTranslucent ? "_translucent" : "";
            ModelTemplate north = markers(Faces.mask(Direction.NORTH), 0);
            MultiVariant marker = BlockModelGenerators.plainVariant(north.create(
                    ElectricityPower.id("block/wired_block_part_marker" + suffix),
                    copyTextures(Marker.BOTH_WAYS.texture, null, isTranslucent), blockModels.modelOutput));
            MultiVariant inputMarker = BlockModelGenerators.plainVariant(north.create(
                    ElectricityPower.id("block/wired_block_part_marker_input" + suffix),
                    copyTextures(Marker.INPUT.texture, null, isTranslucent), blockModels.modelOutput));
            Map<String, MultiVariant> covers = new HashMap<>();
            for (String cover : List.of(OUTLET_COVER, OUTLET_COVER_ON, OUTLET_COVER_OVERLOADED, SWITCH_COVER, SWITCH_COVER_ON,
                    doorbellCover(false, false), doorbellCover(false, true), doorbellCover(true, false),
                    doorbellCover(true, true))) {
                covers.put(cover, BlockModelGenerators.plainVariant(north.create(
                        ElectricityPower.id("block/wired_block_part_" + cover + suffix),
                        copyTextures(coverTexture(cover), null, isTranslucent), blockModels.modelOutput)));
            }
            Map<WiredBlocks.Kind, Identifier> items = new EnumMap<>(WiredBlocks.Kind.class);
            for (WiredBlocks.Kind kind : WiredBlocks.Kind.values()) {
                FacadeBlock block = WiredBlocks.ALL.getFirst().get(kind).block().get();
                int ends = ends(block.describeNode(block.defaultBlockState()));
                Material cover = switch (kind) {
                    case STRAIGHT, CORNER, JUNCTION -> null;
                    case OUTLET -> coverTexture(OUTLET_COVER);
                    case SWITCH -> coverTexture(SWITCH_COVER);
                    case DOORBELL -> coverTexture(DOORBELL_COVER);
                };
                Marker endMarker = kind == WiredBlocks.Kind.DOORBELL ? Marker.INPUT : Marker.BOTH_WAYS;
                int front = cover == null ? 0 : Faces.mask(Direction.NORTH);
                items.put(kind, markers(ends & ~front, front).create(
                        ElectricityPower.id("item/wired_block_markers_" + kind.name().toLowerCase(Locale.ROOT) + suffix),
                        copyTextures(endMarker.texture, cover, isTranslucent), blockModels.modelOutput));
            }
            return new CopyParts(marker, inputMarker, covers, items);
        }
    }

    private static Material coverTexture(String cover) {
        return new Material(ElectricityPower.id("block/" + cover));
    }

    private static void addOutlet(MultiPartGenerator parts, CopyParts looks) {
        addMarkersExceptFront(parts, OutletBlock.FACING, looks.marker);
        for (Direction front : Direction.values()) {
            parts.with(BlockModelGenerators.condition().term(OutletBlock.FACING, front)
                    .term(OutletBlock.OVERLOADED, false).term(OutletBlock.POWERED, false), onSide(looks.covers.get(OUTLET_COVER), front));
            parts.with(BlockModelGenerators.condition().term(OutletBlock.FACING, front)
                    .term(OutletBlock.OVERLOADED, false).term(OutletBlock.POWERED, true), onSide(looks.covers.get(OUTLET_COVER_ON), front));
            parts.with(BlockModelGenerators.condition().term(OutletBlock.FACING, front)
                    .term(OutletBlock.OVERLOADED, true), onSide(looks.covers.get(OUTLET_COVER_OVERLOADED), front));
        }
    }

    private static void addSwitch(MultiPartGenerator parts, CopyParts looks) {
        addMarkersExceptFront(parts, SwitchBlock.FACING, looks.marker);
        for (Direction front : Direction.values()) {
            parts.with(BlockModelGenerators.condition().term(SwitchBlock.FACING, front).term(SwitchBlock.ON, false),
                    onSide(looks.covers.get(SWITCH_COVER), front));
            parts.with(BlockModelGenerators.condition().term(SwitchBlock.FACING, front).term(SwitchBlock.ON, true),
                    onSide(looks.covers.get(SWITCH_COVER_ON), front));
        }
    }

    /** Power only gets in at the top and at the bottom, no matter where the front is. */
    private static void addDoorbell(MultiPartGenerator parts, CopyParts looks) {
        parts.with(onSide(looks.inputMarker, Direction.UP)).with(onSide(looks.inputMarker, Direction.DOWN));
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (boolean powered : List.of(false, true)) {
                for (boolean pressed : List.of(false, true)) {
                    parts.with(BlockModelGenerators.condition().term(DoorbellBlock.FACING, front)
                                    .term(DoorbellBlock.POWERED, powered).term(DoorbellBlock.PRESSED, pressed),
                            onSide(looks.covers.get(doorbellCover(powered, pressed)), front));
                }
            }
        }
    }

    private static String doorbellCover(boolean powered, boolean pressed) {
        return DOORBELL_COVER + (powered ? "_on" : "") + (pressed ? "_pressed" : "");
    }

    private static void addMarkersExceptFront(MultiPartGenerator parts, Property<Direction> facing, MultiVariant marker) {
        for (Direction side : Direction.values()) {
            Direction[] fronts = Arrays.stream(Direction.values()).filter(front -> front != side).toArray(Direction[]::new);
            parts.with(BlockModelGenerators.condition().term(facing, fronts[0], Arrays.copyOfRange(fronts, 1, fronts.length)),
                    onSide(marker, side));
        }
    }

    /**
     * The same metal on all sides, with a square marker for electricity and one for redstone. The outlines follow the
     * scheme of {@link Marker}. The one for redstone shines while there is a signal.
     */
    static void createRedstoneConverter(BlockModelGenerators blockModels, Block block) {
        Identifier metal = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(block), blockModels.modelOutput);
        MultiPartGenerator parts = MultiPartGenerator.multiPart(block).with(BlockModelGenerators.plainVariant(metal));
        for (boolean electricityInput : List.of(true, false)) {
            MultiVariant electricity = converterMarker(blockModels, block,
                    electricityInput ? "electricity_input" : "electricity_output",
                    electricityInput ? Marker.INPUT.texture : Marker.OUTPUT.texture);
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
                        .put(MARKER, Marker.INPUT.texture).put(OTHER_MARKER, redstoneMarker(false, false)), blockModels.modelOutput);
        blockModels.itemModelOutput.accept(block.asItem(),
                ItemModelUtils.composite(ItemModelUtils.plainModel(metal), ItemModelUtils.plainModel(markers)));
    }

    private static Material redstoneMarker(boolean input, boolean powered) {
        return new Material(ElectricityPower.id("block/marker_redstone_" + (input ? "black" : "white") + (powered ? "_on" : "")));
    }

    private static MultiVariant converterMarker(BlockModelGenerators blockModels, Block block, String name, Material marker) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block)).put(MARKER, marker);
        return BlockModelGenerators.plainVariant(markers(Faces.mask(Direction.NORTH), 0).create(
                ElectricityPower.id("block/redstone_converter_part_" + name), textures, blockModels.modelOutput));
    }

    /** Turns a model that is made for the north side. */
    static MultiVariant onSide(MultiVariant model, Direction side) {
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

    /** Only the markers of a full block, flat on its sides. There can be two different ones. */
    private static ModelTemplate markers(int sides, int otherSides) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE);
        addFlatMarkers(model, sides, MARKER);
        addFlatMarkers(model, otherSides, OTHER_MARKER);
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

    private static MultiVariant part(BlockModelGenerators blockModels, String name, ModelTemplate model) {
        return BlockModelGenerators.plainVariant(
                model.create(ElectricityPower.id("block/wire_part_" + name), cableTextures(), blockModels.modelOutput));
    }

    private static TextureMapping cableTextures() {
        Material cable = TextureMapping.getBlockTexture(Blocks.CONCRETE.gray());
        return new TextureMapping()
                .put(CABLE, cable)
                .put(TextureSlot.PARTICLE, cable)
                .put(CABLE_END, new Material(ElectricityPower.id("block/wire_end")));
    }

    private static TextureMapping copyTextures(Material marker, @Nullable Material otherMarker, boolean isTranslucent) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(Blocks.CONCRETE.gray()))
                .put(MARKER, marker);
        if (otherMarker != null) {
            textures.put(OTHER_MARKER, otherMarker);
        }
        return isTranslucent ? textures.forceAllTranslucent() : textures;
    }

    private static int ends(NodeDescriptor node) {
        return node.inputs() | node.outputs();
    }

    /** Adds a model, which is made for the north side, to all sides that are an end of the block, or to all that are not. */
    private static void addToSides(MultiPartGenerator parts, WiringBlock block, MultiVariant model, boolean areEnds) {
        // A wiring block has one property, which says where its ends are.
        Property<?> property = Iterables.getOnlyElement(block.getStateDefinition().getProperties());
        for (Direction side : Direction.values()) {
            ConditionBuilder condition = when(block, property, node -> Faces.directions(ends(node)).contains(side) == areEnds);
            if (condition != null) {
                parts.with(condition, onSide(model, side));
            }
        }
    }

    /** The condition for all states of a block whose node fulfills the rule, or null if there are none. */
    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> @Nullable ConditionBuilder when(
            WiringBlock block, Property<T> property, Predicate<NodeDescriptor> rule) {
        List<T> values = property.getPossibleValues().stream()
                .filter(value -> rule.test(block.describeNode(block.defaultBlockState().setValue(property, value))))
                .toList();
        return values.isEmpty() ? null : BlockModelGenerators.condition().term(property, values.getFirst(),
                values.subList(1, values.size()).toArray(count -> (T[]) new Comparable<?>[count]));
    }

    /**
     * A cable from the centre to the ends. The centre itself only has the given sides, so that no face is inside of the cable.
     * It would be seen in the preview of the Wire Tool, which is half transparent.
     */
    private static ModelTemplate cable(int ends, int centerSides) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(CABLE);
        for (Direction side : Faces.directions(centerSides)) {
            model.element(center -> center.from(6, 6, 6).to(10, 10, 10).face(side, face -> face.texture(CABLE)));
        }
        if (ends != 0) {
            model.requiredTextureSlot(CABLE_END);
        }
        for (Direction end : Faces.directions(ends)) {
            model.element(arm -> box(arm, end, 0, 6, 6, 10, 6, 10)
                    .allFacesExcept((side, face) -> {
                        face.texture(side == end ? CABLE_END : CABLE);
                        if (side == end) {
                            face.cullface(end);
                        }
                    }, Set.of(end.getOpposite())));
        }
        return model.build();
    }

    /** Sets the size of an element from its distance to one side of the block, and the size across and along that side. */
    static ElementBuilder box(ElementBuilder element, Direction side, int near, int far,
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
