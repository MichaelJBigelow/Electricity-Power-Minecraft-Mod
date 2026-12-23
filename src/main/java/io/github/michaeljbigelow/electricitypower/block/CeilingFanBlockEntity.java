package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Turns the blades of a ceiling fan. That only happens on the client. */
public class CeilingFanBlockEntity extends PowerNodeBlockEntity {
    /** For each step of the power. At full power, the blades turn twice a second. */
    private static final float DEGREES_PER_TICK = 3.6F;
    /** How much of the difference to the new speed is left after a tick. The blades are heavy, so that takes a few seconds. */
    private static final float INERTIA = 0.93F;
    /** Below this speed, blades without power stand still. */
    private static final float SLOWEST = 0.05F;

    private float speed;
    private float angle;
    private float previousAngle;

    public CeilingFanBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CEILING_FAN.get(), pos, state);
    }

    /** The speed that the blades get to with the power of the given state, in degrees per tick. */
    public static float fullSpeed(BlockState state) {
        return state.getValue(CeilingFanBlock.LIT) ? DEGREES_PER_TICK * state.getValue(CeilingFanBlock.POWER) : 0;
    }

    /** Has to be called once per tick. */
    public void turn() {
        float target = fullSpeed(getBlockState());
        speed = target + (speed - target) * INERTIA;
        if (target == 0 && speed < SLOWEST) {
            speed = 0;
        }
        previousAngle = angle % 360;
        angle = previousAngle + speed;
    }

    /** How fast the blades turn right now, in degrees per tick. */
    public float speed() {
        return speed;
    }

    /** Where the blades are between the last tick and the next one, in degrees. */
    public float angle(float partialTick) {
        return Mth.lerp(partialTick, previousAngle, angle);
    }
}
