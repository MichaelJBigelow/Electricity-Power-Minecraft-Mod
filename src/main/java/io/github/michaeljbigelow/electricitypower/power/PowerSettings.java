package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.ServerConfig;

/**
 * The settings that a network is worked out with.
 *
 * @param maxRange how many wires power can cross before it needs a booster, or 0 for any number
 * @param limits whether outlets turn off when their circuit is overloaded
 * @param coalGeneratorSupply the watts that a burning coal generator supplies
 * @param lampLoad the watts that a lamp uses
 */
public record PowerSettings(int maxRange, boolean limits, int coalGeneratorSupply, int lampLoad) {
    /** The settings of somebody who has not changed anything. */
    public static PowerSettings defaults() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.getDefault(), ServerConfig.ENABLE_POWER_LIMITS.getDefault(),
                ServerConfig.COAL_GENERATOR_SUPPLY.getDefault(), ServerConfig.LAMP_LOAD.getDefault());
    }

    /** The current settings of the server. */
    static PowerSettings configured() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.get(), ServerConfig.ENABLE_POWER_LIMITS.get(),
                ServerConfig.COAL_GENERATOR_SUPPLY.get(), ServerConfig.LAMP_LOAD.get());
    }

    public PowerSettings withMaxRange(int maxRange) {
        return new PowerSettings(maxRange, limits, coalGeneratorSupply, lampLoad);
    }

    public PowerSettings withoutLimits() {
        return new PowerSettings(maxRange, false, coalGeneratorSupply, lampLoad);
    }
}
