package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the two times of an Automatic Timer, and turns it on and off. */
public class AutomaticTimerBlockEntity extends PowerNodeBlockEntity {
    /** How many game ticks pass until the timer looks at the clock again. */
    private static final int TICKS_BETWEEN_CHECKS = 20;

    private TimerSchedule schedule = TimerSchedule.DEFAULT;

    public AutomaticTimerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.AUTOMATIC_TIMER.get(), pos, state);
    }

    public TimerSchedule schedule() {
        return schedule;
    }

    /** Takes effect right away. */
    public void setSchedule(TimerSchedule schedule) {
        this.schedule = schedule;
        setChanged();
        lookAtTheClock();
    }

    void tick() {
        if (level != null && level.getGameTime() % TICKS_BETWEEN_CHECKS == 0) {
            lookAtTheClock();
        }
    }

    private void lookAtTheClock() {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean on = schedule.isOnAt(AutomaticTimerBlock.minuteOfDay(level));
        BlockState state = getBlockState();
        if (state.getValue(AutomaticTimerBlock.ON) != on) {
            level.setBlockAndUpdate(worldPosition, state.setValue(AutomaticTimerBlock.ON, on));
            // The same as a Switch, but quieter, because it happens every day.
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.15F, on ? 0.6F : 0.5F);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("turns_on", schedule.on());
        output.putInt("turns_off", schedule.off());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        schedule = new TimerSchedule(input.getIntOr("turns_on", TimerSchedule.DEFAULT.on()),
                input.getIntOr("turns_off", TimerSchedule.DEFAULT.off()));
    }
}
