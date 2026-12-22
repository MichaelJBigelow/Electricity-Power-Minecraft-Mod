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

    static final ModConfigSpec SPEC = BUILDER.build();

    private ServerConfig() {
    }
}
