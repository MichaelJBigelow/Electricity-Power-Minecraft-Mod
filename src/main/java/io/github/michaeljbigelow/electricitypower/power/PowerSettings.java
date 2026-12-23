package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.ServerConfig;

/**
 * The settings that a network is worked out with.
 *
 * @param maxRange how many wires power can cross before it needs a booster, or 0 for any number
 * @param limits whether outlets turn off when their circuit is overloaded
 * @param coalGeneratorSupply the watts that a burning coal generator supplies
 * @param lampLoad the watts that a lamp uses
 * @param smallWindTurbineSupply the watts that a small wind turbine supplies in normal weather
 * @param washingMachineLoad the watts that a washing machine uses while it is on
 * @param microwaveLoad the watts that a microwave oven uses while it is on
 * @param chargingStationLoad the watts that a charging station uses while it is on
 * @param uvLightLoad the watts that a UV light uses
 * @param exteriorWallLampLoad the watts that an exterior wall lamp uses
 */
public record PowerSettings(int maxRange, boolean limits, int coalGeneratorSupply, int lampLoad,
        int smallWindTurbineSupply, int washingMachineLoad, int microwaveLoad, int chargingStationLoad, int uvLightLoad,
        int exteriorWallLampLoad) {
    /** The settings of somebody who has not changed anything. */
    public static PowerSettings defaults() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.getDefault(), ServerConfig.ENABLE_POWER_LIMITS.getDefault(),
                ServerConfig.COAL_GENERATOR_SUPPLY.getDefault(), ServerConfig.LAMP_LOAD.getDefault(),
                ServerConfig.SMALL_WIND_TURBINE_SUPPLY.getDefault(), ServerConfig.WASHING_MACHINE_LOAD.getDefault(),
                ServerConfig.MICROWAVE_LOAD.getDefault(), ServerConfig.CHARGING_STATION_LOAD.getDefault(),
                ServerConfig.UV_LIGHT_LOAD.getDefault(), ServerConfig.EXTERIOR_WALL_LAMP_LOAD.getDefault());
    }

    /** The current settings of the server. */
    static PowerSettings configured() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.get(), ServerConfig.ENABLE_POWER_LIMITS.get(),
                ServerConfig.COAL_GENERATOR_SUPPLY.get(), ServerConfig.LAMP_LOAD.get(),
                ServerConfig.SMALL_WIND_TURBINE_SUPPLY.get(), ServerConfig.WASHING_MACHINE_LOAD.get(),
                ServerConfig.MICROWAVE_LOAD.get(), ServerConfig.CHARGING_STATION_LOAD.get(),
                ServerConfig.UV_LIGHT_LOAD.get(), ServerConfig.EXTERIOR_WALL_LAMP_LOAD.get());
    }

    public PowerSettings withMaxRange(int maxRange) {
        return new PowerSettings(maxRange, limits, coalGeneratorSupply, lampLoad, smallWindTurbineSupply, washingMachineLoad,
                microwaveLoad, chargingStationLoad, uvLightLoad, exteriorWallLampLoad);
    }

    public PowerSettings withoutLimits() {
        return new PowerSettings(maxRange, false, coalGeneratorSupply, lampLoad, smallWindTurbineSupply, washingMachineLoad,
                microwaveLoad, chargingStationLoad, uvLightLoad, exteriorWallLampLoad);
    }
}
