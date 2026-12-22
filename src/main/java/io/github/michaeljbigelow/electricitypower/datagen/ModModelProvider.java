package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.MachineBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneRelayBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/** Block states, block models and the definitions of how items look. */
public class ModModelProvider extends ModelProvider {
    public ModModelProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        WiringModels.createWires(blockModels, ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(), ModBlocks.WIRE_JUNCTION.get());
        WiringModels.createWiredCopies(blockModels, WiredBlocks.ALL);
        blockModels.createFurnace(ModBlocks.COAL_GENERATOR.get(), TexturedModel.ORIENTABLE_ONLY_TOP);
        blockModels.createTrivialCube(ModBlocks.CREATIVE_POWER_SOURCE.get());

        createWithFront(blockModels, ModBlocks.SWITCH.get(), SwitchBlock.ON);
        Block booster = ModBlocks.BOOSTER.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(booster, BlockModelGenerators.plainVariant(
                ModelTemplates.COMMAND_BLOCK.create(booster, TextureMapping.commandBlock(booster), blockModels.modelOutput)))
                .with(BlockModelGenerators.ROTATION_FACING));
        createLogicGate(blockModels, ModBlocks.NOT_GATE.get());
        createLogicGate(blockModels, ModBlocks.AND_GATE.get());
        createLogicGate(blockModels, ModBlocks.OR_GATE.get());
        WiringModels.createRedstoneConverter(blockModels, ModBlocks.REDSTONE_CONVERTER.get());
        Block relay = ModBlocks.REDSTONE_RELAY.get();
        TextureMapping relayOff = TextureMapping.commandBlock(relay);
        TextureMapping relayOn = relayOff.copyAndUpdate(TextureSlot.SIDE, TextureMapping.getBlockTexture(relay, "_side_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(relay)
                .with(BlockModelGenerators.createBooleanModelDispatch(RedstoneRelayBlock.POWERED,
                        BlockModelGenerators.plainVariant(
                                ModelTemplates.COMMAND_BLOCK.createWithSuffix(relay, "_on", relayOn, blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(
                                ModelTemplates.COMMAND_BLOCK.create(relay, relayOff, blockModels.modelOutput))))
                .with(BlockModelGenerators.ROTATION_FACING));

        Block outlet = ModBlocks.OUTLET.get();
        MultiVariant outletOff = withFront(blockModels, outlet, "");
        MultiVariant outletOn = withFront(blockModels, outlet, "_on");
        MultiVariant outletOverloaded = withFront(blockModels, outlet, "_overloaded");
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(outlet)
                .with(PropertyDispatch.initial(OutletBlock.POWERED, OutletBlock.OVERLOADED).generate((powered, overloaded) ->
                        overloaded ? outletOverloaded : powered ? outletOn : outletOff))
                .with(BlockModelGenerators.ROTATION_FACING));

        Block lamp = ModBlocks.LAMP.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp)
                .with(BlockModelGenerators.createBooleanModelDispatch(LampBlock.LIT,
                        BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ALL.createWithSuffix(lamp, "_on",
                                TextureMapping.cube(TextureMapping.getBlockTexture(lamp, "_on")), blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(
                                ModelTemplates.CUBE_ALL.create(lamp, TextureMapping.cube(lamp), blockModels.modelOutput)))));

        createSmallWindTurbine(blockModels);
        createFacingMachine(blockModels, ModBlocks.WASHING_MACHINE.get(), "_side", "_back", "_top");
        createFacingMachine(blockModels, ModBlocks.MICROWAVE.get(), "_side", "_side", "_side");
        createChargingStation(blockModels);
        // Never seen. The particles are only a reserve.
        blockModels.createAirLikeBlock(ModBlocks.BEAM_LIGHT.get(), TextureMapping.getBlockTexture(ModBlocks.LAMP.get(), "_on"));

        itemModels.generateFlatItem(ModItems.WRENCH.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.WASHING_DETERGENT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.ZOMBIE_JERKY.get(), ModelTemplates.FLAT_ITEM);
        Item flashlight = ModItems.FLASHLIGHT.get();
        itemModels.generateBooleanDispatch(flashlight, ItemModelUtils.hasComponent(ModDataComponents.SWITCHED_ON.get()),
                ItemModelUtils.plainModel(itemModels.createFlatItemModel(flashlight, "_on", ModelTemplates.FLAT_HANDHELD_ITEM)),
                ItemModelUtils.plainModel(itemModels.createFlatItemModel(flashlight, ModelTemplates.FLAT_HANDHELD_ITEM)));
    }

    /** The foot, the pole and the housing. The blades move, so SmallWindTurbineRenderer draws them. */
    private static void createSmallWindTurbine(BlockModelGenerators blockModels) {
        TextureSlot metal = TextureSlot.create("metal");
        TextureSlot housing = TextureSlot.create("housing");
        ModelTemplate shape = ExtendedModelTemplateBuilder.builder().parent(Identifier.withDefaultNamespace("block/block"))
                .requiredTextureSlot(TextureSlot.PARTICLE).requiredTextureSlot(metal).requiredTextureSlot(housing)
                .element(foot -> foot.from(4, 0, 4).to(12, 2, 12).allFaces((side, face) -> face.texture(metal)))
                .element(pole -> pole.from(7, 2, 7).to(9, 10, 9).allFaces((side, face) -> face.texture(metal)))
                .element(box -> box.from(6, 10, 4.5F).to(10, 14, 13).allFaces((side, face) -> face.texture(housing)))
                .build();
        Block turbine = ModBlocks.SMALL_WIND_TURBINE.get();
        Material iron = TextureMapping.getBlockTexture(Blocks.IRON_BLOCK);
        TextureMapping textures = new TextureMapping().put(TextureSlot.PARTICLE, iron).put(metal, iron)
                .put(housing, new Material(Identifier.withDefaultNamespace("block/cut_copper")));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(turbine,
                        BlockModelGenerators.plainVariant(shape.create(turbine, textures, blockModels.modelOutput)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleFlatItemModel(turbine.asItem());
    }

    /** A machine whose front changes while it is running. The suffixes are those of the textures. */
    private static void createFacingMachine(BlockModelGenerators blockModels, Block machine, String side, String back, String top) {
        TextureMapping idle = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(machine, side))
                .put(TextureSlot.NORTH, TextureMapping.getBlockTexture(machine, "_front"))
                .put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(machine, back))
                .put(TextureSlot.EAST, TextureMapping.getBlockTexture(machine, side))
                .put(TextureSlot.WEST, TextureMapping.getBlockTexture(machine, side))
                .put(TextureSlot.UP, TextureMapping.getBlockTexture(machine, top))
                .put(TextureSlot.DOWN, TextureMapping.getBlockTexture(machine, top));
        TextureMapping running = idle.copyAndUpdate(TextureSlot.NORTH, TextureMapping.getBlockTexture(machine, "_front_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(machine)
                .with(whileRunning(
                        BlockModelGenerators.plainVariant(
                                ModelTemplates.CUBE.createWithSuffix(machine, "_on", running, blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(ModelTemplates.CUBE.create(machine, idle, blockModels.modelOutput))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    private static void createChargingStation(BlockModelGenerators blockModels) {
        Block station = ModBlocks.CHARGING_STATION.get();
        TextureMapping idle = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(station, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(station, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(station, "_bottom"));
        TextureMapping charging = idle.copyAndUpdate(TextureSlot.TOP, TextureMapping.getBlockTexture(station, "_top_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(station).with(whileRunning(
                BlockModelGenerators.plainVariant(
                        ModelTemplates.SLAB_BOTTOM.createWithSuffix(station, "_on", charging, blockModels.modelOutput)),
                BlockModelGenerators.plainVariant(ModelTemplates.SLAB_BOTTOM.create(station, idle, blockModels.modelOutput)))));
    }

    private static PropertyDispatch<MultiVariant> whileRunning(MultiVariant running, MultiVariant idle) {
        return PropertyDispatch.initial(MachineBlock.POWERED, MachineBlock.ON)
                .generate((powered, on) -> powered && on ? running : idle);
    }

    /** All gates look the same from the sides. The top shows which one it is, and whether it has an output. */
    private static void createLogicGate(BlockModelGenerators blockModels, Block gate) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(gate)
                .with(BlockModelGenerators.createBooleanModelDispatch(LogicGateBlock.OUTPUT,
                        logicGate(blockModels, gate, "_on"), logicGate(blockModels, gate, "")))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    private static MultiVariant logicGate(BlockModelGenerators blockModels, Block gate, String suffix) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(gate, "_top" + suffix))
                .put(TextureSlot.FRONT, new Material(ElectricityPower.id("block/gate_front")))
                .put(TextureSlot.SIDE, new Material(ElectricityPower.id("block/gate_side")))
                .put(TextureSlot.BOTTOM, new Material(ElectricityPower.id("block/gate_bottom")));
        return BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.createWithSuffix(gate, suffix, textures, blockModels.modelOutput));
    }

    /** A block that faces in any direction and whose front looks different while the property is true. */
    private static void createWithFront(BlockModelGenerators blockModels, Block block, BooleanProperty on) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(BlockModelGenerators.createBooleanModelDispatch(on,
                        withFront(blockModels, block, "_on"), withFront(blockModels, block, "")))
                .with(BlockModelGenerators.ROTATION_FACING));
    }

    /** A cube with the texture {@code _front} on the north side and {@code _side} on all others. */
    private static MultiVariant withFront(BlockModelGenerators blockModels, Block block, String suffix) {
        Material side = TextureMapping.getBlockTexture(block, "_side");
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(block, "_front" + suffix))
                .put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, side);
        return BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(block, suffix, textures, blockModels.modelOutput));
    }
}
