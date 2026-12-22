package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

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

        itemModels.generateFlatItem(ModItems.WRENCH.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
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
