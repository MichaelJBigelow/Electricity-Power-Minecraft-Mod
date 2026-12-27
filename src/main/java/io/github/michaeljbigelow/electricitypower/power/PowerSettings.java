package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.ServerConfig;

/**
 * The settings that a network is worked out with.
 *
 * @param maxRange how many wires power can cross before it needs a booster, or 0 for any number
 * @param limits whether outlets turn off when their circuit is overloaded
 * @param coalGeneratorSupply the watts that a burning coal generator supplies
 * @param lampLoad the watts that a lamp or a floor lamp uses
 * @param smallWindTurbineSupply the watts that a small wind turbine supplies in normal weather
 * @param largeWindTurbineSupply the watts that a large wind turbine supplies in normal weather
 * @param portableReactorSupply the watts that a running portable reactor supplies
 * @param washingMachineLoad the watts that a washing machine uses while it is on
 * @param microwaveLoad the watts that a microwave oven uses while it is on
 * @param chargingStationLoad the watts that a charging station uses while it is on
 * @param uvLightLoad the watts that a UV light uses
 * @param recessedLightLoad the watts that a recessed light uses
 * @param exteriorWallLampLoad the watts that an exterior wall lamp uses
 * @param solarPanelSupply the watts that a solar panel supplies while the sun shines on it
 * @param powerBankSupply the most watts that a power bank supplies, and also the most that it charges with
 * @param powerBankCapacity how much a power bank stores, in watt-minutes
 * @param vintageTvLoad the watts that a vintage TV uses while it is on
 * @param vcrLoad the watts that a VCR uses while there is a tape in it
 * @param vintageRadioLoad the watts that a vintage radio uses while it is on
 * @param computerLoad the watts that a computer uses while it is on
 * @param printerLoad the watts that a printer uses while it prints
 * @param electricFireplaceLoad the watts that an electric fireplace uses at full power
 * @param ceilingFanLoad the watts that a ceiling fan uses at full power
 * @param chandelierLoad the watts that a chandelier uses
 * @param doorbellLoad the watts that a doorbell uses, whether it rings or not
 * @param teleporterLoad the watts that a teleporter uses, whether somebody travels or not
 * @param motionSensorLoadPerBlock the watts that a motion sensor uses for each block of its range
 * @param variablePistonLoad the watts that a variable piston uses, whether it moves or not
 * @param energyConverterLimit the most watts that an energy converter converts
 * @param fePerWatt the FE that one watt is worth in each tick
 */
public record PowerSettings(int maxRange, boolean limits, int coalGeneratorSupply, int lampLoad,
        int smallWindTurbineSupply, int largeWindTurbineSupply, int portableReactorSupply, int washingMachineLoad,
        int microwaveLoad, int chargingStationLoad, int uvLightLoad, int recessedLightLoad,
        int exteriorWallLampLoad, int solarPanelSupply, int powerBankSupply, int powerBankCapacity, int vintageTvLoad,
        int vcrLoad, int vintageRadioLoad, int computerLoad, int printerLoad, int electricFireplaceLoad,
        int ceilingFanLoad, int chandelierLoad, int doorbellLoad, int teleporterLoad, int motionSensorLoadPerBlock,
        int variablePistonLoad, int energyConverterLimit, int fePerWatt) {
    /** The settings of somebody who has not changed anything. */
    public static PowerSettings defaults() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.getDefault(), ServerConfig.ENABLE_POWER_LIMITS.getDefault(),
                ServerConfig.COAL_GENERATOR_SUPPLY.getDefault(), ServerConfig.LAMP_LOAD.getDefault(),
                ServerConfig.SMALL_WIND_TURBINE_SUPPLY.getDefault(), ServerConfig.LARGE_WIND_TURBINE_SUPPLY.getDefault(),
                ServerConfig.PORTABLE_REACTOR_SUPPLY.getDefault(), ServerConfig.WASHING_MACHINE_LOAD.getDefault(),
                ServerConfig.MICROWAVE_LOAD.getDefault(), ServerConfig.CHARGING_STATION_LOAD.getDefault(),
                ServerConfig.UV_LIGHT_LOAD.getDefault(), ServerConfig.RECESSED_LIGHT_LOAD.getDefault(),
                ServerConfig.EXTERIOR_WALL_LAMP_LOAD.getDefault(),
                ServerConfig.SOLAR_PANEL_SUPPLY.getDefault(), ServerConfig.POWER_BANK_SUPPLY.getDefault(),
                ServerConfig.POWER_BANK_CAPACITY.getDefault(), ServerConfig.VINTAGE_TV_LOAD.getDefault(),
                ServerConfig.VCR_LOAD.getDefault(), ServerConfig.VINTAGE_RADIO_LOAD.getDefault(),
                ServerConfig.COMPUTER_LOAD.getDefault(), ServerConfig.PRINTER_LOAD.getDefault(),
                ServerConfig.ELECTRIC_FIREPLACE_LOAD.getDefault(),
                ServerConfig.CEILING_FAN_LOAD.getDefault(), ServerConfig.CHANDELIER_LOAD.getDefault(),
                ServerConfig.DOORBELL_LOAD.getDefault(), ServerConfig.TELEPORTER_LOAD.getDefault(),
                ServerConfig.MOTION_SENSOR_LOAD_PER_BLOCK.getDefault(), ServerConfig.VARIABLE_PISTON_LOAD.getDefault(),
                ServerConfig.ENERGY_CONVERTER_LIMIT.getDefault(), ServerConfig.FE_PER_WATT.getDefault());
    }

    /** The current settings of the server. A client knows them too while it is in a world. */
    public static PowerSettings configured() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.get(), ServerConfig.ENABLE_POWER_LIMITS.get(),
                ServerConfig.COAL_GENERATOR_SUPPLY.get(), ServerConfig.LAMP_LOAD.get(),
                ServerConfig.SMALL_WIND_TURBINE_SUPPLY.get(), ServerConfig.LARGE_WIND_TURBINE_SUPPLY.get(),
                ServerConfig.PORTABLE_REACTOR_SUPPLY.get(), ServerConfig.WASHING_MACHINE_LOAD.get(),
                ServerConfig.MICROWAVE_LOAD.get(), ServerConfig.CHARGING_STATION_LOAD.get(),
                ServerConfig.UV_LIGHT_LOAD.get(), ServerConfig.RECESSED_LIGHT_LOAD.get(),
                ServerConfig.EXTERIOR_WALL_LAMP_LOAD.get(),
                ServerConfig.SOLAR_PANEL_SUPPLY.get(), ServerConfig.POWER_BANK_SUPPLY.get(),
                ServerConfig.POWER_BANK_CAPACITY.get(), ServerConfig.VINTAGE_TV_LOAD.get(),
                ServerConfig.VCR_LOAD.get(), ServerConfig.VINTAGE_RADIO_LOAD.get(),
                ServerConfig.COMPUTER_LOAD.get(), ServerConfig.PRINTER_LOAD.get(),
                ServerConfig.ELECTRIC_FIREPLACE_LOAD.get(),
                ServerConfig.CEILING_FAN_LOAD.get(), ServerConfig.CHANDELIER_LOAD.get(),
                ServerConfig.DOORBELL_LOAD.get(), ServerConfig.TELEPORTER_LOAD.get(),
                ServerConfig.MOTION_SENSOR_LOAD_PER_BLOCK.get(), ServerConfig.VARIABLE_PISTON_LOAD.get(),
                ServerConfig.ENERGY_CONVERTER_LIMIT.get(), ServerConfig.FE_PER_WATT.get());
    }

    public PowerSettings withMaxRange(int maxRange) {
        return new PowerSettings(maxRange, limits, coalGeneratorSupply, lampLoad, smallWindTurbineSupply,
                largeWindTurbineSupply, portableReactorSupply, washingMachineLoad, microwaveLoad,
                chargingStationLoad, uvLightLoad, recessedLightLoad, exteriorWallLampLoad,
                solarPanelSupply, powerBankSupply, powerBankCapacity, vintageTvLoad, vcrLoad, vintageRadioLoad,
                computerLoad, printerLoad, electricFireplaceLoad, ceilingFanLoad, chandelierLoad, doorbellLoad,
                teleporterLoad, motionSensorLoadPerBlock, variablePistonLoad, energyConverterLimit, fePerWatt);
    }

    public PowerSettings withoutLimits() {
        return new PowerSettings(maxRange, false, coalGeneratorSupply, lampLoad, smallWindTurbineSupply,
                largeWindTurbineSupply, portableReactorSupply, washingMachineLoad, microwaveLoad,
                chargingStationLoad, uvLightLoad, recessedLightLoad, exteriorWallLampLoad,
                solarPanelSupply, powerBankSupply, powerBankCapacity, vintageTvLoad, vcrLoad, vintageRadioLoad,
                computerLoad, printerLoad, electricFireplaceLoad, ceilingFanLoad, chandelierLoad, doorbellLoad,
                teleporterLoad, motionSensorLoadPerBlock, variablePistonLoad, energyConverterLimit, fePerWatt);
    }
}
