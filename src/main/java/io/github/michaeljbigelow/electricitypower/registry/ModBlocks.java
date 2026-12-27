package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.block.BeamLightBlock;
import io.github.michaeljbigelow.electricitypower.block.BoosterBlock;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlock;
import io.github.michaeljbigelow.electricitypower.block.ChandelierBlock;
import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlock;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.CreativePowerSourceBlock;
import io.github.michaeljbigelow.electricitypower.block.DaylightSensorBlock;
import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.ElectricFireplaceBlock;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.ExteriorWallLampBlock;
import io.github.michaeljbigelow.electricitypower.block.FloorLampBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LargeWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.MicrowaveBlock;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PortableReactorBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlock;
import io.github.michaeljbigelow.electricitypower.block.RecessedLightBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneRelayBlock;
import io.github.michaeljbigelow.electricitypower.block.SmallWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.SolarPanelBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlock;
import io.github.michaeljbigelow.electricitypower.block.UvLightBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonArmBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonMovingBlock;
import io.github.michaeljbigelow.electricitypower.block.VcrBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.block.WashingMachineBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every block the mod adds, except the wired copies of vanilla blocks. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);

    public static final DeferredBlock<StraightWiringBlock> WIRE = BLOCKS.registerBlock("wire",
            properties -> new StraightWiringBlock(WiringBlock.Form.WIRE, properties), ModBlocks::wire);

    public static final DeferredBlock<CornerWiringBlock> WIRE_CORNER = BLOCKS.registerBlock("wire_corner",
            properties -> new CornerWiringBlock(WiringBlock.Form.WIRE, properties), ModBlocks::wire);

    public static final DeferredBlock<JunctionWiringBlock> WIRE_JUNCTION = BLOCKS.registerBlock("wire_junction",
            properties -> new JunctionWiringBlock(WiringBlock.Form.WIRE, properties), ModBlocks::wire);

    public static final DeferredBlock<SwitchBlock> SWITCH = BLOCKS.registerBlock("switch", SwitchBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<DimmerSwitchBlock> DIMMER_SWITCH = BLOCKS.registerBlock("dimmer_switch", DimmerSwitchBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<AutomaticTimerBlock> AUTOMATIC_TIMER = BLOCKS.registerBlock(
            "automatic_timer", AutomaticTimerBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<DaylightSensorBlock> DAYLIGHT_SENSOR = BLOCKS.registerBlock(
            "daylight_sensor", DaylightSensorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE).noOcclusion());

    public static final DeferredBlock<MotionSensorBlock> MOTION_SENSOR = BLOCKS.registerBlock("motion_sensor", MotionSensorBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<BoosterBlock> BOOSTER = BLOCKS.registerBlock("booster", BoosterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL));

    public static final DeferredBlock<PowerMeterBlock> POWER_METER = BLOCKS.registerBlock("power_meter", PowerMeterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL)
                    .noOcclusion());

    public static final DeferredBlock<LogicGateBlock> NOT_GATE = logicGate("not_gate", (left, right) -> !left && !right);
    public static final DeferredBlock<LogicGateBlock> AND_GATE = logicGate("and_gate", (left, right) -> left && right);
    public static final DeferredBlock<LogicGateBlock> OR_GATE = logicGate("or_gate", (left, right) -> left || right);

    public static final DeferredBlock<RedstoneConverterBlock> REDSTONE_CONVERTER = BLOCKS.registerBlock(
            "redstone_converter", RedstoneConverterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)
                    // Like an observer. Otherwise redstone at any side would get through to all others.
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final DeferredBlock<RedstoneRelayBlock> REDSTONE_RELAY = BLOCKS.registerBlock(
            "redstone_relay", RedstoneRelayBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)
                    // The signal that switches the relay does not get through to the blocks behind it.
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final DeferredBlock<CoalGeneratorBlock> COAL_GENERATOR = BLOCKS.registerBlock(
            "coal_generator", CoalGeneratorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)
                    .lightLevel(state -> state.getValue(CoalGeneratorBlock.LIT) ? 13 : 0));

    public static final DeferredBlock<PortableReactorBlock> PORTABLE_REACTOR = BLOCKS.registerBlock(
            "portable_reactor", PortableReactorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)
                    .lightLevel(state -> state.getValue(PortableReactorBlock.LIT) ? 10 : 0));

    public static final DeferredBlock<OutletBlock> OUTLET = BLOCKS.registerBlock("outlet", OutletBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<DoorbellBlock> DOORBELL = BLOCKS.registerBlock("doorbell", DoorbellBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.STONE));

    public static final DeferredBlock<LampBlock> LAMP = BLOCKS.registerBlock("lamp", LampBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).sound(BlockSoundSets.GLASS)
                    .lightLevel(state -> DimmableLight.lightLevel(state, LampBlock.LIGHT)).noOcclusion());

    public static final DeferredBlock<FloorLampBlock> FLOOR_LAMP = BLOCKS.registerBlock("floor_lamp", FloorLampBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).sound(BlockSoundSets.GLASS)
                    .lightLevel(FloorLampBlock::lightLevel).noOcclusion().pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<ExteriorWallLampBlock> EXTERIOR_WALL_LAMP = BLOCKS.registerBlock(
            "exterior_wall_lamp", ExteriorWallLampBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).strength(1.5F).sound(BlockSoundSets.METAL).noOcclusion()
                    .lightLevel(state -> DimmableLight.lightLevel(state, ExteriorWallLampBlock.LIGHT)));

    public static final DeferredBlock<ChandelierBlock> CHANDELIER = BLOCKS.registerBlock("chandelier", ChandelierBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.5F).sound(BlockSoundSets.METAL)
                    .noOcclusion().lightLevel(state -> DimmableLight.lightLevel(state, ChandelierBlock.LIGHT)));

    public static final DeferredBlock<CeilingFanBlock> CEILING_FAN = BLOCKS.registerBlock("ceiling_fan", CeilingFanBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(BlockSoundSets.METAL)
                    .noOcclusion());

    public static final DeferredBlock<RecessedLightBlock> RECESSED_LIGHT = BLOCKS.registerBlock("recessed_light",
            RecessedLightBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL)
                    .lightLevel(state -> DimmableLight.lightLevel(state, RecessedLightBlock.LIGHT)));

    public static final DeferredBlock<UvLightBlock> UV_LIGHT = BLOCKS.registerBlock("uv_light", UvLightBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL)
                    .lightLevel(state -> DimmableLight.lightLevel(state, UvLightBlock.LIGHT)));

    public static final DeferredBlock<SmallWindTurbineBlock> SMALL_WIND_TURBINE = BLOCKS.registerBlock(
            "small_wind_turbine", SmallWindTurbineBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(2.0F).sound(BlockSoundSets.METAL).noOcclusion());

    public static final DeferredBlock<LargeWindTurbineBlock> LARGE_WIND_TURBINE = BLOCKS.registerBlock(
            "large_wind_turbine", LargeWindTurbineBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(2.0F).sound(BlockSoundSets.METAL).noOcclusion()
                    .pushReaction(PushReaction.POPPED));

    public static final DeferredBlock<SolarPanelBlock> SOLAR_PANEL = BLOCKS.registerBlock("solar_panel", SolarPanelBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(1.5F).sound(BlockSoundSets.METAL));

    public static final DeferredBlock<PowerBankBlock> POWER_BANK = BLOCKS.registerBlock("power_bank", PowerBankBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops()
                    .sound(BlockSoundSets.METAL));

    public static final DeferredBlock<WashingMachineBlock> WASHING_MACHINE = BLOCKS.registerBlock(
            "washing_machine", WashingMachineBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(2.0F).sound(BlockSoundSets.METAL));

    public static final DeferredBlock<MicrowaveBlock> MICROWAVE = BLOCKS.registerBlock("microwave", MicrowaveBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F).sound(BlockSoundSets.METAL)
                    .lightLevel(state -> MicrowaveBlock.isRunning(state) ? 7 : 0));

    public static final DeferredBlock<ChargingStationBlock> CHARGING_STATION = BLOCKS.registerBlock(
            "charging_station", ChargingStationBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL));

    public static final DeferredBlock<VintageTvBlock> VINTAGE_TV = BLOCKS.registerBlock("vintage_tv", VintageTvBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(BlockSoundSets.WOOD).noOcclusion()
                    .lightLevel(state -> VintageTvBlock.isRunning(state) ? VintageTvBlock.LIGHT : 0));

    public static final DeferredBlock<VcrBlock> VCR = BLOCKS.registerBlock("vcr", VcrBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F).sound(BlockSoundSets.METAL)
                    .noOcclusion());

    public static final DeferredBlock<VintageRadioBlock> VINTAGE_RADIO = BLOCKS.registerBlock(
            "vintage_radio", VintageRadioBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(BlockSoundSets.WOOD).noOcclusion()
                    .lightLevel(state -> VintageRadioBlock.isRunning(state) ? VintageRadioBlock.LIGHT : 0));

    public static final DeferredBlock<ComputerBlock> COMPUTER = BLOCKS.registerBlock("computer", ComputerBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(BlockSoundSets.METAL).noOcclusion()
                    .lightLevel(state -> ComputerBlock.isRunning(state) ? ComputerBlock.LIGHT : 0));

    public static final DeferredBlock<PrinterBlock> PRINTER = BLOCKS.registerBlock("printer", PrinterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.5F).sound(BlockSoundSets.METAL)
                    .noOcclusion());

    public static final DeferredBlock<ElectricFireplaceBlock> ELECTRIC_FIREPLACE = BLOCKS.registerBlock(
            "electric_fireplace", ElectricFireplaceBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ).strength(2.0F).sound(BlockSoundSets.WOOD).noOcclusion()
                    .lightLevel(state -> DimmableLight.lightLevel(state, ElectricFireplaceBlock.LIGHT)));

    public static final DeferredBlock<TeleporterBlock> TELEPORTER = BLOCKS.registerBlock("teleporter", TeleporterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F).sound(BlockSoundSets.METAL)
                    .lightLevel(TeleporterBlock::lightLevel));

    public static final DeferredBlock<VariablePistonBlock> VARIABLE_PISTON = BLOCKS.registerBlock("variable_piston",
            VariablePistonBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F)
                    .sound(BlockSoundSets.METAL).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> !state.getValue(VariablePistonBlock.EXTENDED)));

    public static final DeferredBlock<EnergyConverterBlock> ENERGY_CONVERTER = BLOCKS.registerBlock("energy_converter",
            EnergyConverterBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5F)
                    .requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));

    /** Endless power for testing. It has no recipe. */
    public static final DeferredBlock<CreativePowerSourceBlock> CREATIVE_POWER_SOURCE = BLOCKS.registerBlock(
            "creative_power_source", CreativePowerSourceBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));

    /** Blocks that players cannot get. They have no item, no recipe and no loot. */
    public static final DeferredRegister.Blocks TECHNICAL_BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);

    /** The light of a flashlight. */
    public static final DeferredBlock<BeamLightBlock> BEAM_LIGHT = TECHNICAL_BLOCKS.registerBlock("beam_light",
            BeamLightBlock::new, () -> BlockBehaviour.Properties.of().replaceable().instabreak().noCollision().noOcclusion()
                    .noLootTable().randomTicks().pushReaction(PushReaction.POPPED)
                    .lightLevel(state -> state.getValue(BeamLightBlock.LEVEL)));

    /** The rod and the plate of a Variable Piston that has extended. */
    public static final DeferredBlock<VariablePistonArmBlock> VARIABLE_PISTON_ARM = TECHNICAL_BLOCKS.registerBlock(
            "variable_piston_arm", VariablePistonArmBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.5F).sound(BlockSoundSets.METAL).noLootTable().pushReaction(PushReaction.IMMOVEABLE));

    /** What a Variable Piston moves at the moment. */
    public static final DeferredBlock<VariablePistonMovingBlock> VARIABLE_PISTON_MOVING = TECHNICAL_BLOCKS.registerBlock(
            "variable_piston_moving", VariablePistonMovingBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(-1.0F, 3_600_000.0F).dynamicShape().noLootTable().noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).pushReaction(PushReaction.IMMOVEABLE));

    /**
     * Every block that makes power or reacts to it has to be listed here, unless it has a block entity type of its own.
     * See {@link PowerNodeBlockEntity}.
     */
    static Set<Block> withPowerNodeBlockEntity() {
        Set<Block> blocks = new HashSet<>(Set.of(NOT_GATE.get(), AND_GATE.get(), OR_GATE.get(), REDSTONE_CONVERTER.get(),
                OUTLET.get(), EXTERIOR_WALL_LAMP.get(), UV_LIGHT.get(), SOLAR_PANEL.get(), CREATIVE_POWER_SOURCE.get(),
                DAYLIGHT_SENSOR.get(), ELECTRIC_FIREPLACE.get(), CHANDELIER.get(), RECESSED_LIGHT.get(),
                PORTABLE_REACTOR.get()));
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            blocks.add(copies.outlet().block().get());
        }
        return blocks;
    }

    /** The doorbell with every look. */
    static Set<Block> doorbells() {
        Set<Block> blocks = new HashSet<>(Set.of(DOORBELL.get()));
        for (WiredBlocks.Copies copies : WiredBlocks.ALL) {
            blocks.add(copies.doorbell().block().get());
        }
        return blocks;
    }

    private static DeferredBlock<LogicGateBlock> logicGate(String name, LogicGateBlock.Rule rule) {
        return BLOCKS.registerBlock(name, properties -> new LogicGateBlock(rule, properties),
                () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(BlockSoundSets.METAL));
    }

    private static BlockBehaviour.Properties wire() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.2F).sound(BlockSoundSets.WOOL)
                .noOcclusion();
    }

    private ModBlocks() {
    }
}
