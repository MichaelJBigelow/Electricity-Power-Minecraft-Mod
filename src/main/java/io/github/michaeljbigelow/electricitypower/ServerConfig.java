package io.github.michaeljbigelow.electricitypower;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings that change how power works. The server decides them for everybody who plays on it. They are in the file
 * {@code electricitypower-synced.toml} and take effect as soon as the file changes.
 */
public final class ServerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue MAX_WIRE_RANGE = BUILDER
            .comment("How many wires power can cross before it needs a booster. 0 means any number.")
            .defineInRange("maxWireRange", 64, 0, 4096);

    public static final ModConfigSpec.BooleanValue ENABLE_POWER_LIMITS = BUILDER
            .comment("Whether outlets turn off when the appliances of a circuit use more power than its generators supply.")
            .define("enablePowerLimits", true);

    public static final ModConfigSpec.IntValue COAL_GENERATOR_SUPPLY = BUILDER
            .comment("How many watts a burning coal generator supplies.")
            .defineInRange("coalGeneratorSupply", 100, 0, 1_000_000);

    public static final ModConfigSpec.IntValue LAMP_LOAD = BUILDER
            .comment("How many watts a lamp or a floor lamp uses.")
            .defineInRange("lampLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue SMALL_WIND_TURBINE_SUPPLY = BUILDER
            .comment("How many watts a small wind turbine supplies. It is twice as much during a thunderstorm.")
            .defineInRange("smallWindTurbineSupply", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue LARGE_WIND_TURBINE_SUPPLY = BUILDER
            .comment("How many watts a large wind turbine supplies. It is twice as much during a thunderstorm.")
            .defineInRange("largeWindTurbineSupply", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue PORTABLE_REACTOR_SUPPLY = BUILDER
            .comment("How many watts a running portable reactor supplies.")
            .defineInRange("portableReactorSupply", 1000, 0, 1_000_000);

    public static final ModConfigSpec.IntValue WASHING_MACHINE_LOAD = BUILDER
            .comment("How many watts a washing machine uses while it is turned on.")
            .defineInRange("washingMachineLoad", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue MICROWAVE_LOAD = BUILDER
            .comment("How many watts a microwave oven uses while there is something to cook in it.")
            .defineInRange("microwaveLoad", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CHARGING_STATION_LOAD = BUILDER
            .comment("How many watts a charging station uses while it charges something.")
            .defineInRange("chargingStationLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue UV_LIGHT_LOAD = BUILDER
            .comment("How many watts a UV light uses.")
            .defineInRange("uvLightLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue RECESSED_LIGHT_LOAD = BUILDER
            .comment("How many watts a recessed light uses.")
            .defineInRange("recessedLightLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue EXTERIOR_WALL_LAMP_LOAD = BUILDER
            .comment("How many watts an exterior wall lamp uses.")
            .defineInRange("exteriorWallLampLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue SOLAR_PANEL_SUPPLY = BUILDER
            .comment("How many watts a solar panel supplies while the sun shines on it.")
            .defineInRange("solarPanelSupply", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue POWER_BANK_SUPPLY = BUILDER
            .comment("How many watts a power bank supplies at most. It also charges with this many watts at most.")
            .defineInRange("powerBankSupply", 100, 1, 1_000_000);

    public static final ModConfigSpec.IntValue POWER_BANK_CAPACITY = BUILDER
            .comment("How much a power bank stores, in watt-minutes. With 1000, it supplies 100 watts for 10 minutes.")
            .defineInRange("powerBankCapacity", 1000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue VINTAGE_TV_LOAD = BUILDER
            .comment("How many watts a vintage TV uses while it is turned on.")
            .defineInRange("vintageTvLoad", 30, 0, 1_000_000);

    public static final ModConfigSpec.IntValue VCR_LOAD = BUILDER
            .comment("How many watts a VCR uses while there is a tape in it.")
            .defineInRange("vcrLoad", 15, 0, 1_000_000);

    public static final ModConfigSpec.IntValue VINTAGE_RADIO_LOAD = BUILDER
            .comment("How many watts a vintage radio uses while it is turned on.")
            .defineInRange("vintageRadioLoad", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue COMPUTER_LOAD = BUILDER
            .comment("How many watts a computer uses while it is turned on.")
            .defineInRange("computerLoad", 40, 0, 1_000_000);

    public static final ModConfigSpec.IntValue PRINTER_LOAD = BUILDER
            .comment("How many watts a printer uses while it prints.")
            .defineInRange("printerLoad", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue ELECTRIC_FIREPLACE_LOAD = BUILDER
            .comment("How many watts an electric fireplace uses at full power.")
            .defineInRange("electricFireplaceLoad", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CEILING_FAN_LOAD = BUILDER
            .comment("How many watts a ceiling fan uses at full power.")
            .defineInRange("ceilingFanLoad", 20, 0, 1_000_000);

    public static final ModConfigSpec.IntValue CHANDELIER_LOAD = BUILDER
            .comment("How many watts a chandelier uses.")
            .defineInRange("chandelierLoad", 10, 0, 1_000_000);

    public static final ModConfigSpec.IntValue DOORBELL_LOAD = BUILDER
            .comment("How many watts a doorbell uses, whether it rings or not.")
            .defineInRange("doorbellLoad", 5, 0, 1_000_000);

    public static final ModConfigSpec.IntValue TELEPORTER_LOAD = BUILDER
            .comment("How many watts a teleporter uses, whether somebody travels or not.")
            .defineInRange("teleporterLoad", 200, 0, 1_000_000);

    public static final ModConfigSpec.IntValue MOTION_SENSOR_LOAD_PER_BLOCK = BUILDER
            .comment("How many watts a motion sensor uses for each block of its range: forward, up and down together.")
            .defineInRange("motionSensorLoadPerBlock", 1, 0, 1_000_000);

    public static final ModConfigSpec.IntValue VARIABLE_PISTON_LOAD = BUILDER
            .comment("How many watts a variable piston uses, whether it moves or not.")
            .defineInRange("variablePistonLoad", 50, 0, 1_000_000);

    public static final ModConfigSpec.IntValue ENERGY_CONVERTER_LIMIT = BUILDER
            .comment("How many watts an energy converter converts at most, in either direction.")
            .defineInRange("energyConverterLimit", 1000, 1, 1_000_000);

    public static final ModConfigSpec.IntValue FE_PER_WATT = BUILDER
            .comment("How much FE, the energy of other mods, one watt is worth in each game tick.")
            .defineInRange("fePerWatt", 1, 1, 1000);

    public static final ModConfigSpec.IntValue WASH_TICKS_PER_DURABILITY = BUILDER
            .comment("How many game ticks a washing machine needs to repair one point of durability. 20 ticks are a second.")
            .defineInRange("washTicksPerDurability", 2, 1, 1200);

    static final ModConfigSpec SPEC = BUILDER.build();

    private ServerConfig() {
    }
}
