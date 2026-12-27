package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.MachineBlock;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneRelayBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlock;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.Set;
import java.util.function.BiFunction;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/** Block states, block models and the definitions of how items look. */
public class ModModelProvider extends ModelProvider {
    private static final TextureSlot UV_GLOW = TextureSlot.create("glow");
    private static final TextureSlot CIRCLE = TextureSlot.create("circle");

    public ModModelProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        WiringModels.createWires(blockModels, ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(), ModBlocks.WIRE_JUNCTION.get());
        WiringModels.createWiredCopies(blockModels, WiredBlocks.ALL);
        blockModels.createFurnace(ModBlocks.COAL_GENERATOR.get(), TexturedModel.ORIENTABLE_ONLY_TOP);
        blockModels.createFurnace(ModBlocks.PORTABLE_REACTOR.get(), TexturedModel.ORIENTABLE_ONLY_TOP);
        blockModels.createTrivialCube(ModBlocks.CREATIVE_POWER_SOURCE.get());

        createWithFront(blockModels, ModBlocks.SWITCH.get(), SwitchBlock.ON);
        createDimmerSwitch(blockModels);
        createWithFront(blockModels, ModBlocks.AUTOMATIC_TIMER.get(), AutomaticTimerBlock.ON);
        DaylightSensorModels.create(blockModels);
        createMotionSensor(blockModels);
        Block booster = ModBlocks.BOOSTER.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(booster, BlockModelGenerators.plainVariant(
                ModelTemplates.COMMAND_BLOCK.create(booster, TextureMapping.commandBlock(booster), blockModels.modelOutput)))
                .with(BlockModelGenerators.ROTATION_FACING));
        createLogicGate(blockModels, ModBlocks.NOT_GATE.get());
        createLogicGate(blockModels, ModBlocks.AND_GATE.get());
        createLogicGate(blockModels, ModBlocks.OR_GATE.get());
        WiringModels.createRedstoneConverter(blockModels, ModBlocks.REDSTONE_CONVERTER.get());
        Block relay = ModBlocks.REDSTONE_RELAY.get();
        Material relayEnd = TextureMapping.getBlockTexture(relay, "_end");
        TextureMapping relayOff = TextureMapping.commandBlock(relay)
                .copyAndUpdate(TextureSlot.FRONT, relayEnd).copyAndUpdate(TextureSlot.BACK, relayEnd);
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

        createDoorbell(blockModels);
        createLamp(blockModels);
        FloorLampModels.create(blockModels);
        ExteriorWallLampModels.create(blockModels);
        CeilingModels.create(blockModels);
        createRecessedLight(blockModels);
        createUvLight(blockModels);
        createTeleporter(blockModels);
        VariablePistonModels.create(blockModels);
        WindTurbineModels.create(blockModels);
        PowerMeterModels.create(blockModels);
        createFacingMachine(blockModels, ModBlocks.WASHING_MACHINE.get(), "_side", "_back", "_top");
        createFacingMachine(blockModels, ModBlocks.MICROWAVE.get(), "_side", "_side", "_side");
        createChargingStation(blockModels);
        VintageTvModels.create(blockModels);
        VcrModels.create(blockModels);
        VintageRadioModels.create(blockModels);
        ComputerModels.create(blockModels);
        PrinterModels.create(blockModels);
        ElectricFireplaceModels.create(blockModels);
        createSolarPanel(blockModels);
        createPowerBank(blockModels);
        createEnergyConverter(blockModels);
        // Never seen. The particles are only a reserve.
        blockModels.createAirLikeBlock(ModBlocks.BEAM_LIGHT.get(), TextureMapping.getBlockTexture(ModBlocks.LAMP.get(), "_on"));

        itemModels.generateFlatItem(ModItems.WRENCH.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.CONFIG_TOOL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.WIRE_TOOL.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.PAINTBRUSH.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(ModItems.HANDBOOK.get(), ModelTemplates.FLAT_ITEM);
        ModItems.HAZMAT_SUIT.values().forEach(part -> itemModels.createFlatItemModel(part.get(), ModelTemplates.FLAT_ITEM));
        itemModels.generateDynamicTrimmableArmorSet(ModItems.HAZMAT_HOOD.get(), ModItems.HAZMAT_JACKET.get(),
                ModItems.HAZMAT_PANTS.get(), ModItems.HAZMAT_BOOTS.get(), null);
        itemModels.generateFlatItem(ModItems.WASHING_DETERGENT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.ZOMBIE_JERKY.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.NAVIGATION_TABLET.get(), ModelTemplates.FLAT_ITEM);
        ModItems.VHS_TAPES.values().forEach(tape -> itemModels.generateFlatItem(tape.get(), ModelTemplates.FLAT_ITEM));
        Item flashlight = ModItems.FLASHLIGHT.get();
        itemModels.generateBooleanDispatch(flashlight, ItemModelUtils.hasComponent(ModDataComponents.SWITCHED_ON.get()),
                ItemModelUtils.plainModel(itemModels.createFlatItemModel(flashlight, "_on", ModelTemplates.FLAT_HANDHELD_ITEM)),
                ItemModelUtils.plainModel(itemModels.createFlatItemModel(flashlight, ModelTemplates.FLAT_HANDHELD_ITEM)));
        RobotLawnmowerModels.create(itemModels);
        RoboticVacuumModels.create(itemModels);
    }

    /** A table lamp: a foot, a neck and a shade of small panes in a frame. LampBlock has the same shape. */
    private static void createLamp(BlockModelGenerators blockModels) {
        Block lamp = ModBlocks.LAMP.get();
        TextureMapping lit = lampTextures(lamp, "_on");
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp).with(dimmableModels(lamp,
                BlockModelGenerators.plainVariant(lampShape(0).create(lamp, lampTextures(lamp, ""), blockModels.modelOutput)),
                (glow, suffix) -> lampShape(glow).createWithSuffix(lamp, suffix, lit, blockModels.modelOutput))));
    }

    /**
     * One model for a light that is off, and one for every step of its power. They only differ in how much the glass glows, so
     * that a dimmed light also looks darker itself.
     */
    static PropertyDispatch<MultiVariant> dimmableModels(Block light, MultiVariant off,
            BiFunction<Integer, String, Identifier> litModel) {
        MultiVariant[] lit = new MultiVariant[PowerLevel.STEPS + 1];
        for (int power = 1; power <= PowerLevel.STEPS; power++) {
            lit[power] = BlockModelGenerators.plainVariant(litModel.apply(glow(power), litSuffix(power)));
        }
        return PropertyDispatch.initial(BlockStateProperties.LIT, DimmableLight.POWER)
                .generate((isLit, power) -> isLit ? lit[power] : off);
    }

    /** How much the glass of a light glows at a step of its power. */
    static int glow(int power) {
        // From 3 to 15. The game brightens low light levels, so a smaller range would hardly be visible.
        return Math.round(2 + 1.3F * power);
    }

    static String litSuffix(int power) {
        return power == PowerLevel.STEPS ? "_on" : "_on_" + power;
    }

    private static TextureMapping lampTextures(Block lamp, String suffix) {
        Material side = TextureMapping.getBlockTexture(lamp, suffix);
        return new TextureMapping().put(TextureSlot.PARTICLE, side).put(TextureSlot.SIDE, side)
                .put(TextureSlot.END, TextureMapping.getBlockTexture(lamp, "_base"));
    }

    /** For the Lamp and the Floor Lamp. */
    static ExtendedModelTemplateBuilder lampBuilder() {
        return ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TextureSlot.SIDE).requiredTextureSlot(TextureSlot.END);
    }

    private static ModelTemplate lampShape(int glassLight) {
        ExtendedModelTemplateBuilder shape = lampBuilder();
        lampPart(shape, 3, 0, 3, 13, 2, 13, 0); // Foot
        lampPart(shape, 5, 2, 5, 11, 3, 11, 0);
        lampPart(shape, 7, 3, 7, 9, 5, 9, 0); // Neck
        lampPart(shape, 4, 5, 4, 12, 6, 12, 0); // Lower edge of the shade
        for (int x : new int[] {4, 11}) {
            for (int z : new int[] {4, 11}) {
                lampPart(shape, x, 6, z, x + 1, 14, z + 1, 0);
            }
        }
        lampPart(shape, 4.5F, 6, 4.5F, 11.5F, 14, 11.5F, glassLight);
        lampPart(shape, 3, 14, 3, 13, 15, 13, 0); // Lid
        lampPart(shape, 7, 15, 7, 9, 16, 9, 0); // Knob
        return shape.build();
    }

    /** The textures are a view of the whole lamp, so no part needs coordinates of its own. */
    static void lampPart(ExtendedModelTemplateBuilder shape, float x0, float y0, float z0, float x1, float y1, float z1,
            int light) {
        shape.element(part -> part.from(x0, y0, z0).to(x1, y1, z1).lightEmission(light).allFaces((side, face) ->
                face.texture(side.getAxis().isVertical() ? TextureSlot.END : TextureSlot.SIDE)));
    }

    /** A full block with a round lens at the bottom, which is a little higher than the trim around it. */
    private static void createRecessedLight(BlockModelGenerators blockModels) {
        Block light = ModBlocks.RECESSED_LIGHT.get();
        Material side = TextureMapping.getBlockTexture(light, "_side");
        TextureMapping off = new TextureMapping().put(TextureSlot.PARTICLE, side).put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(light, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(light, "_bottom"));
        TextureMapping on = off.copyAndUpdate(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(light, "_bottom_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(light).with(dimmableModels(light,
                BlockModelGenerators.plainVariant(recessedLightShape(0).create(light, off, blockModels.modelOutput)),
                (glow, suffix) -> recessedLightShape(glow).createWithSuffix(light, suffix, on, blockModels.modelOutput))));
    }

    /** @param light how much the lens glows, or 0 if it is off */
    private static ModelTemplate recessedLightShape(int light) {
        ExtendedModelTemplateBuilder shape = housing();
        lightRim(shape, 0, 0, 16, 2, 1, Direction.SOUTH);
        lightRim(shape, 0, 14, 16, 16, 1, Direction.NORTH);
        lightRim(shape, 0, 2, 2, 14, 1, Direction.EAST);
        lightRim(shape, 14, 2, 16, 14, 1, Direction.WEST);
        shape.element(lens -> lens.from(2, 1, 2).to(14, 1, 14).lightEmission(light)
                .face(Direction.DOWN, face -> face.texture(TextureSlot.BOTTOM)));
        return shape.build();
    }

    /** The top and the four sides of a light or a Teleporter, which are full blocks. */
    private static ExtendedModelTemplateBuilder housing() {
        ExtendedModelTemplateBuilder shape = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TextureSlot.SIDE).requiredTextureSlot(TextureSlot.TOP)
                .requiredTextureSlot(TextureSlot.BOTTOM);
        return shape.element(housing -> {
            housing.from(0, 0, 0).to(16, 16, 16);
            housing.face(Direction.UP, face -> face.texture(TextureSlot.TOP).cullface(Direction.UP));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                housing.face(side, face -> face.texture(TextureSlot.SIDE).cullface(side));
            }
        });
    }

    /**
     * A metal housing that is open at the bottom, with three tubes in it. While it is on, there is a faint blue shaft of
     * light in the block below, because the light of the game itself has no color.
     */
    private static void createUvLight(BlockModelGenerators blockModels) {
        Block light = ModBlocks.UV_LIGHT.get();
        Material side = TextureMapping.getBlockTexture(light, "_side");
        TextureMapping off = new TextureMapping().put(TextureSlot.PARTICLE, side).put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(light, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(light, "_bottom"));
        TextureMapping on = off.copyAndUpdate(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(light, "_bottom_on"))
                .put(UV_GLOW, TextureMapping.getBlockTexture(light, "_glow"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(light).with(dimmableModels(light,
                BlockModelGenerators.plainVariant(uvLightShape(0).create(light, off, blockModels.modelOutput)),
                (glow, suffix) -> uvLightShape(glow).createWithSuffix(light, suffix, on, blockModels.modelOutput))));
    }

    /** @param light how much the tubes glow, or 0 if they are off */
    private static ModelTemplate uvLightShape(int light) {
        ExtendedModelTemplateBuilder shape = housing();
        lightRim(shape, 0, 0, 16, 1, 2, Direction.SOUTH);
        lightRim(shape, 0, 15, 16, 16, 2, Direction.NORTH);
        lightRim(shape, 0, 1, 1, 15, 2, Direction.EAST);
        lightRim(shape, 15, 1, 16, 15, 2, Direction.WEST);
        // The reflector behind the tubes
        shape.element(panel -> panel.from(1, 2, 1).to(15, 2, 15).lightEmission(light)
                .face(Direction.DOWN, face -> face.texture(TextureSlot.BOTTOM)));
        for (int x : new int[] {3, 7, 11}) {
            shape.element(tube -> tube.from(x, 0.5F, 2).to(x + 2, 1.5F, 14).lightEmission(light)
                    .allFacesExcept((side, face) -> face.texture(TextureSlot.BOTTOM).uvs(x, 2, x + 2, 14), Set.of(Direction.UP)));
        }
        if (light > 0) {
            shape.requiredTextureSlot(UV_GLOW).element(shaft -> {
                shaft.from(1, -16, 1).to(15, 0, 15).lightEmission(light)
                        .shadeDirectionOverride(Direction.UP).ambientOcclusion(false);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    shaft.face(side, face -> face.texture(UV_GLOW).uvs(0, 0, 16, 16));
                }
            });
        }
        return shape.build();
    }

    /** The circle at the top is blue if there is enough power, and otherwise red. Both glow in the dark. */
    private static void createTeleporter(BlockModelGenerators blockModels) {
        Block teleporter = ModBlocks.TELEPORTER.get();
        Material side = TextureMapping.getBlockTexture(teleporter, "_side");
        TextureMapping unpowered = new TextureMapping().put(TextureSlot.PARTICLE, side).put(TextureSlot.SIDE, side)
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(teleporter, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(teleporter, "_bottom"))
                .put(CIRCLE, TextureMapping.getBlockTexture(teleporter, "_circle"));
        TextureMapping powered = unpowered.copyAndUpdate(CIRCLE, TextureMapping.getBlockTexture(teleporter, "_circle_on"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(teleporter)
                .with(BlockModelGenerators.createBooleanModelDispatch(TeleporterBlock.POWERED,
                        BlockModelGenerators.plainVariant(
                                teleporterShape(15).createWithSuffix(teleporter, "_on", powered, blockModels.modelOutput)),
                        BlockModelGenerators.plainVariant(
                                teleporterShape(8).create(teleporter, unpowered, blockModels.modelOutput)))));
        blockModels.registerSimpleItemModel(teleporter, ModelLocationUtils.getModelLocation(teleporter, "_on"));
    }

    /**
     * A cube with the circle on top of its upper side, in the same way as the game puts the green on the sides of a grass block.
     *
     * @param light how much the circle glows
     */
    private static ModelTemplate teleporterShape(int light) {
        ExtendedModelTemplateBuilder shape = housing().requiredTextureSlot(CIRCLE);
        shape.element(bottom -> bottom.from(0, 0, 0).to(16, 16, 16)
                .face(Direction.DOWN, face -> face.texture(TextureSlot.BOTTOM).cullface(Direction.DOWN)));
        shape.element(circle -> circle.from(0, 0, 0).to(16, 16, 16).lightEmission(light)
                .face(Direction.UP, face -> face.texture(CIRCLE).cullface(Direction.UP)));
        return shape.build();
    }

    /** One side of the lower edge of a housing. Only its bottom and the side towards the light can be seen. */
    private static void lightRim(ExtendedModelTemplateBuilder shape, int x0, int z0, int x1, int z1, int height, Direction inside) {
        shape.element(rim -> rim.from(x0, 0, z0).to(x1, height, z1)
                .face(Direction.DOWN, face -> face.texture(TextureSlot.BOTTOM).cullface(Direction.DOWN))
                .face(inside, face -> face.texture(TextureSlot.BOTTOM).uvs(0, 0, 16, 1)));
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

    /** Looks the same all the time. SolarPanelBlock has the same shape: a slab. */
    private static void createSolarPanel(BlockModelGenerators blockModels) {
        Block panel = ModBlocks.SOLAR_PANEL.get();
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(panel, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(panel, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(panel, "_bottom"));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(panel, BlockModelGenerators.plainVariant(
                ModelTemplates.SLAB_BOTTOM.create(panel, textures, blockModels.modelOutput))));
    }

    /** The front has a bar for every tenth of the charge, and PowerBankRenderer writes above them. The icon shows all bars. */
    private static void createPowerBank(BlockModelGenerators blockModels) {
        Block bank = ModBlocks.POWER_BANK.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(bank)
                .with(PropertyDispatch.initial(PowerBankBlock.BARS)
                        .generate(bars -> withFront(blockModels, bank, "_" + bars)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(bank, ModelLocationUtils.getModelLocation(bank, "_" + PowerBankBlock.FULL));
    }

    /** The marker for FE at the front has the outline of an input or of an output. */
    private static void createEnergyConverter(BlockModelGenerators blockModels) {
        Block converter = ModBlocks.ENERGY_CONVERTER.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(converter)
                .with(BlockModelGenerators.createBooleanModelDispatch(EnergyConverterBlock.MAKES_FE,
                        withFront(blockModels, converter, "_output"), withFront(blockModels, converter, "_input")))
                .with(BlockModelGenerators.ROTATION_FACING));
        blockModels.registerSimpleItemModel(converter, ModelLocationUtils.getModelLocation(converter, "_output"));
    }

    static PropertyDispatch<MultiVariant> whileRunning(MultiVariant running, MultiVariant idle) {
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

    /** Unlike a switch, it has another marker at the back, which is always an input. */
    private static void createMotionSensor(BlockModelGenerators blockModels) {
        Block sensor = ModBlocks.MOTION_SENSOR.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(sensor)
                .with(BlockModelGenerators.createBooleanModelDispatch(MotionSensorBlock.ON,
                        motionSensor(blockModels, sensor, "_on"), motionSensor(blockModels, sensor, "")))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    private static MultiVariant motionSensor(BlockModelGenerators blockModels, Block sensor, String suffix) {
        Material side = TextureMapping.getBlockTexture(sensor, "_side");
        TextureMapping textures = new TextureMapping().put(TextureSlot.PARTICLE, side)
                .put(TextureSlot.NORTH, TextureMapping.getBlockTexture(sensor, "_front" + suffix))
                .put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(sensor, "_back"))
                .put(TextureSlot.EAST, side).put(TextureSlot.WEST, side).put(TextureSlot.UP, side).put(TextureSlot.DOWN, side);
        return BlockModelGenerators.plainVariant(
                ModelTemplates.CUBE.createWithSuffix(sensor, suffix, textures, blockModels.modelOutput));
    }

    /** The knob at the front points at the tick mark that was chosen. The icon shows it turned all the way up. */
    private static void createDimmerSwitch(BlockModelGenerators blockModels) {
        Block dimmer = ModBlocks.DIMMER_SWITCH.get();
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(dimmer)
                .with(PropertyDispatch.initial(DimmerSwitchBlock.DIAL)
                        .generate(dial -> withFront(blockModels, dimmer, "_" + dial)))
                .with(BlockModelGenerators.ROTATION_FACING));
        blockModels.registerSimpleItemModel(dimmer, ModelLocationUtils.getModelLocation(dimmer, "_" + PowerLevel.STEPS));
    }

    /** Unlike a switch, it only has markers at the top and at the bottom. */
    private static void createDoorbell(BlockModelGenerators blockModels) {
        Block doorbell = ModBlocks.DOORBELL.get();
        Material end = TextureMapping.getBlockTexture(doorbell, "_end");
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(doorbell)
                .with(PropertyDispatch.initial(DoorbellBlock.POWERED, DoorbellBlock.PRESSED).generate((powered, pressed) -> {
                    String suffix = (powered ? "_on" : "") + (pressed ? "_pressed" : "");
                    TextureMapping textures = new TextureMapping()
                            .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(doorbell, "_front" + suffix))
                            .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(doorbell, "_side"))
                            .put(TextureSlot.TOP, end)
                            .put(TextureSlot.BOTTOM, end);
                    return BlockModelGenerators.plainVariant(ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM
                            .createWithSuffix(doorbell, suffix, textures, blockModels.modelOutput));
                }))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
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
