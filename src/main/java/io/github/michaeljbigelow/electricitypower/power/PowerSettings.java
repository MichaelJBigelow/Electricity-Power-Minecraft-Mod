package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.ServerConfig;

/**
 * The settings that a network is worked out with.
 *
 * @param maxRange how many wires power can cross before it needs a booster, or 0 for any number
 */
public record PowerSettings(int maxRange) {
    /** The settings of somebody who has not changed anything. */
    public static PowerSettings defaults() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.getDefault());
    }

    /** The current settings of the server. */
    static PowerSettings configured() {
        return new PowerSettings(ServerConfig.MAX_WIRE_RANGE.get());
    }
}
