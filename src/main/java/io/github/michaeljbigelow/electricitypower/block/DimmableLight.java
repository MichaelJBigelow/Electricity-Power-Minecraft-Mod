package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Implemented by every block that shines weaker behind a Dimmer Switch, and then uses less power in the same proportion. Its
 * states have the properties {@link #POWER} and {@link BlockStateProperties#LIT}.
 */
public interface DimmableLight {
    /**
     * How much of the full power the light gets, in steps of 10 percent. It is always {@link PowerLevel#STEPS} while the light is
     * off. Worlds from before there were dimmers do not have it, so that has to be the default too.
     */
    IntegerProperty POWER = IntegerProperty.create("power", 1, PowerLevel.STEPS);

    /**
     * The light level of a block with the given state. While it is on, it is 1 at least.
     *
     * @param brightest the light level at full power
     */
    static int lightLevel(BlockState state, int brightest) {
        return state.getValue(BlockStateProperties.LIT)
                ? Math.max(1, Math.round((float) brightest * state.getValue(POWER) / PowerLevel.STEPS)) : 0;
    }
}
