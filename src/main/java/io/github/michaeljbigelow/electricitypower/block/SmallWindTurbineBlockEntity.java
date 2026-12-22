package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Watches the weather and turns the blades. */
public class SmallWindTurbineBlockEntity extends PowerNodeBlockEntity {
    private static final float DEGREES_PER_TICK = 9;
    private static final float DEGREES_PER_TICK_IN_A_STORM = 18;

    /** How far the blades have turned, in degrees. Only used on the client. */
    private float angle;
    private float turnedPerTick;

    public SmallWindTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.SMALL_WIND_TURBINE.get(), pos, state);
    }

    public void tick(Level level) {
        BlockState state = getBlockState();
        boolean storm = state.getValue(SmallWindTurbineBlock.STORM);
        if (level.isClientSide()) {
            turnedPerTick = !state.getValue(SmallWindTurbineBlock.CONNECTED) ? 0
                    : storm ? DEGREES_PER_TICK_IN_A_STORM : DEGREES_PER_TICK;
            angle = (angle + turnedPerTick) % 360;
        } else if (level.isThundering() != storm) {
            level.setBlockAndUpdate(getBlockPos(), state.setValue(SmallWindTurbineBlock.STORM, !storm));
        }
    }

    /** Where the blades are between the last tick and the next one. */
    public float angle(float partialTick) {
        return angle + turnedPerTick * partialTick;
    }
}
