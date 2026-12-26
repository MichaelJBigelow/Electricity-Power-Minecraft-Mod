package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.sensor.MotionDetector;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the settings of a Motion Sensor, looks for movements, and turns the sensor on and off. */
public class MotionSensorBlockEntity extends PowerNodeBlockEntity {
    /** How many game ticks pass until the sensor looks again. */
    public static final int TICKS_BETWEEN_LOOKS = 4;

    /** What the sensor is doing. */
    public enum Status {
        /** There is no power at the back. */
        NO_POWER,
        /** The circuit at the back has too little power. */
        OVERLOADED,
        /** It looks for movements, but there was none for a while. */
        WATCHING,
        /** It has noticed something, and power gets through. */
        ON
    }

    private SensorSettings settings = SensorSettings.DEFAULT;
    /** The game time when the sensor turns off again. */
    private long onUntil;
    private final MotionDetector detector = new MotionDetector();

    public MotionSensorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.MOTION_SENSOR.get(), pos, state);
    }

    public SensorSettings settings() {
        return settings;
    }

    /** Takes effect right away. If the sensor is on, it stays on for the new time from now on. */
    public void setSettings(SensorSettings settings) {
        boolean newTime = settings.time() != this.settings.time();
        this.settings = settings;
        if (level != null && newTime && getBlockState().getValue(MotionSensorBlock.ON)) {
            onUntil = level.getGameTime() + settings.ticks();
        }
        setChanged();
        updateBlock(getBlockState().getValue(MotionSensorBlock.ON));
    }

    public Status status(ServerLevel level) {
        PowerNetwork network = PowerNetwork.get(level);
        if (!network.isInputPowered(worldPosition, MotionSensorBlock.back(getBlockState()))) {
            return Status.NO_POWER;
        }
        if (!network.canSupplyAppliances(worldPosition)) {
            return Status.OVERLOADED;
        }
        return getBlockState().getValue(MotionSensorBlock.ON) ? Status.ON : Status.WATCHING;
    }

    void tick(ServerLevel level) {
        long time = level.getGameTime();
        // Sensors at different places look at different times. Just after loading, nobody knows yet if there is power.
        if (Math.floorMod(time + worldPosition.hashCode(), TICKS_BETWEEN_LOOKS) != 0
                || !PowerNetwork.get(level).wasTold(worldPosition)) {
            return;
        }
        Status status = status(level);
        if (status == Status.NO_POWER || status == Status.OVERLOADED) {
            detector.reset();
        } else if (detector.detect(level, worldPosition, getBlockState().getValue(MotionSensorBlock.FACING), settings)) {
            onUntil = time + settings.ticks();
            setChanged();
        }
        updateBlock(time < onUntil);
    }

    void turnOff() {
        onUntil = 0;
        setChanged();
        updateBlock(false);
    }

    /** Also corrects the reach, for example after a command has placed the block with other settings. */
    private void updateBlock(boolean on) {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        BlockState correct = state.setValue(MotionSensorBlock.ON, on).setValue(MotionSensorBlock.REACH, settings.reach());
        if (state == correct) {
            return;
        }
        level.setBlockAndUpdate(worldPosition, correct);
        if (state.getValue(MotionSensorBlock.ON) != on) {
            // As quiet as an Automatic Timer.
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.15F, on ? 0.6F : 0.5F);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("time", settings.time());
        output.putInt("forward", settings.forward());
        output.putInt("up", settings.up());
        output.putInt("down", settings.down());
        output.putLong("on_until", onUntil);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        SensorSettings standard = SensorSettings.DEFAULT;
        settings = new SensorSettings(input.getIntOr("time", standard.time()), input.getIntOr("forward", standard.forward()),
                input.getIntOr("up", standard.up()), input.getIntOr("down", standard.down()));
        onUntil = input.getLongOr("on_until", 0);
    }
}
