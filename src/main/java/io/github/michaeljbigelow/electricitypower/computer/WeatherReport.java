package io.github.michaeljbigelow.electricitypower.computer;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** What the Weather program of a Computer shows. */
public enum WeatherReport {
    CLEAR,
    /** It rains, but not in this biome, because that is too dry. */
    CLOUDY,
    RAIN,
    SNOW,
    THUNDERSTORM,
    /** There is no weather in this dimension, such as in the Nether. */
    NONE;

    /** The weather at a place. The client knows it as well as the server. */
    public static WeatherReport at(Level level, BlockPos pos) {
        if (!level.canHaveWeather()) {
            return NONE;
        }
        if (!level.isRaining()) {
            return CLEAR;
        }
        Biome.Precipitation precipitation = level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel());
        return of(level.isThundering(), precipitation);
    }

    /** The weather while it rains somewhere. Lightning only strikes where rain falls. */
    static WeatherReport of(boolean thundering, Biome.Precipitation precipitation) {
        return switch (precipitation) {
            case NONE -> CLOUDY;
            case SNOW -> SNOW;
            case RAIN -> thundering ? THUNDERSTORM : RAIN;
        };
    }

    public String nameKey() {
        return "container.electricitypower.computer.weather." + name().toLowerCase(Locale.ROOT);
    }
}
