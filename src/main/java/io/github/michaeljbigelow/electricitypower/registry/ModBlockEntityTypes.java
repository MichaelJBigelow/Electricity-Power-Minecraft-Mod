package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MicrowaveBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonMovingBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VcrBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.WashingMachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entity types: the extra per-block data and logic behind blocks that need more than a block state. */
public final class ModBlockEntityTypes {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ElectricityPower.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerNodeBlockEntity>> POWER_NODE =
            BLOCK_ENTITY_TYPES.register("power_node",
                    () -> new BlockEntityType<>(PowerNodeBlockEntity::new, ModBlocks.withPowerNodeBlockEntity()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerMeterBlockEntity>> POWER_METER =
            BLOCK_ENTITY_TYPES.register("power_meter",
                    () -> new BlockEntityType<>(PowerMeterBlockEntity::new, Set.of(ModBlocks.POWER_METER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AutomaticTimerBlockEntity>> AUTOMATIC_TIMER =
            BLOCK_ENTITY_TYPES.register("automatic_timer",
                    () -> new BlockEntityType<>(AutomaticTimerBlockEntity::new, Set.of(ModBlocks.AUTOMATIC_TIMER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MotionSensorBlockEntity>> MOTION_SENSOR =
            BLOCK_ENTITY_TYPES.register("motion_sensor",
                    () -> new BlockEntityType<>(MotionSensorBlockEntity::new, Set.of(ModBlocks.MOTION_SENSOR.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CeilingFanBlockEntity>> CEILING_FAN =
            BLOCK_ENTITY_TYPES.register("ceiling_fan",
                    () -> new BlockEntityType<>(CeilingFanBlockEntity::new, Set.of(ModBlocks.CEILING_FAN.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoalGeneratorBlockEntity>> COAL_GENERATOR =
            BLOCK_ENTITY_TYPES.register("coal_generator",
                    () -> new BlockEntityType<>(CoalGeneratorBlockEntity::new, Set.of(ModBlocks.COAL_GENERATOR.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindTurbineBlockEntity>> SMALL_WIND_TURBINE =
            windTurbine("small_wind_turbine", ModBlocks.SMALL_WIND_TURBINE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindTurbineBlockEntity>> LARGE_WIND_TURBINE =
            windTurbine("large_wind_turbine", ModBlocks.LARGE_WIND_TURBINE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WashingMachineBlockEntity>> WASHING_MACHINE =
            BLOCK_ENTITY_TYPES.register("washing_machine", () -> new BlockEntityType<>(
                    WashingMachineBlockEntity::new, Set.of(ModBlocks.WASHING_MACHINE.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MicrowaveBlockEntity>> MICROWAVE =
            BLOCK_ENTITY_TYPES.register("microwave",
                    () -> new BlockEntityType<>(MicrowaveBlockEntity::new, Set.of(ModBlocks.MICROWAVE.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargingStationBlockEntity>> CHARGING_STATION =
            BLOCK_ENTITY_TYPES.register("charging_station", () -> new BlockEntityType<>(
                    ChargingStationBlockEntity::new, Set.of(ModBlocks.CHARGING_STATION.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerBankBlockEntity>> POWER_BANK =
            BLOCK_ENTITY_TYPES.register("power_bank",
                    () -> new BlockEntityType<>(PowerBankBlockEntity::new, Set.of(ModBlocks.POWER_BANK.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyConverterBlockEntity>> ENERGY_CONVERTER =
            BLOCK_ENTITY_TYPES.register("energy_converter", () -> new BlockEntityType<>(
                    EnergyConverterBlockEntity::new, Set.of(ModBlocks.ENERGY_CONVERTER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VintageTvBlockEntity>> VINTAGE_TV =
            BLOCK_ENTITY_TYPES.register("vintage_tv",
                    () -> new BlockEntityType<>(VintageTvBlockEntity::new, Set.of(ModBlocks.VINTAGE_TV.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VcrBlockEntity>> VCR =
            BLOCK_ENTITY_TYPES.register("vcr",
                    () -> new BlockEntityType<>(VcrBlockEntity::new, Set.of(ModBlocks.VCR.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VintageRadioBlockEntity>> VINTAGE_RADIO =
            BLOCK_ENTITY_TYPES.register("vintage_radio",
                    () -> new BlockEntityType<>(VintageRadioBlockEntity::new, Set.of(ModBlocks.VINTAGE_RADIO.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ComputerBlockEntity>> COMPUTER =
            BLOCK_ENTITY_TYPES.register("computer",
                    () -> new BlockEntityType<>(ComputerBlockEntity::new, Set.of(ModBlocks.COMPUTER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PrinterBlockEntity>> PRINTER =
            BLOCK_ENTITY_TYPES.register("printer",
                    () -> new BlockEntityType<>(PrinterBlockEntity::new, Set.of(ModBlocks.PRINTER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DoorbellBlockEntity>> DOORBELL =
            BLOCK_ENTITY_TYPES.register("doorbell", () -> new BlockEntityType<>(DoorbellBlockEntity::new, ModBlocks.doorbells()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeleporterBlockEntity>> TELEPORTER =
            BLOCK_ENTITY_TYPES.register("teleporter",
                    () -> new BlockEntityType<>(TeleporterBlockEntity::new, Set.of(ModBlocks.TELEPORTER.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VariablePistonBlockEntity>> VARIABLE_PISTON =
            BLOCK_ENTITY_TYPES.register("variable_piston",
                    () -> new BlockEntityType<>(VariablePistonBlockEntity::new, Set.of(ModBlocks.VARIABLE_PISTON.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VariablePistonMovingBlockEntity>> VARIABLE_PISTON_MOVING =
            BLOCK_ENTITY_TYPES.register("variable_piston_moving", () -> new BlockEntityType<>(
                    VariablePistonMovingBlockEntity::new, Set.of(ModBlocks.VARIABLE_PISTON_MOVING.get())));

    private ModBlockEntityTypes() {
    }

    private static DeferredHolder<BlockEntityType<?>, BlockEntityType<WindTurbineBlockEntity>> windTurbine(String name,
            DeferredBlock<? extends WindTurbineBlock> block) {
        return BLOCK_ENTITY_TYPES.register(name, () -> new BlockEntityType<>(
                (pos, state) -> new WindTurbineBlockEntity(block.get().blockEntityType(), pos, state), Set.of(block.get())));
    }
}
