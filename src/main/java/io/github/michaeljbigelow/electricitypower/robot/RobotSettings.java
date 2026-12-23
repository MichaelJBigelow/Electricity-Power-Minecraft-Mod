package io.github.michaeljbigelow.electricitypower.robot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player chose in the dialog of a robot.
 *
 * @param schedule the two times for {@link RobotMode#SCHEDULE}. The other modes keep them for later
 */
public record RobotSettings(RobotMode mode, TimerSchedule schedule) {
    /** From 6 AM to 6 PM, the same as the light of the sun. */
    private static final TimerSchedule DAY = new TimerSchedule(TimerSchedule.STEPS / 4, TimerSchedule.STEPS * 3 / 4);
    /** Works all the time. Somebody who wants a schedule starts with 8 AM to 4 PM. */
    public static final RobotSettings DEFAULT =
            new RobotSettings(RobotMode.CONTINUOUS, new TimerSchedule(TimerSchedule.STEPS / 3, TimerSchedule.STEPS * 2 / 3));

    public static final Codec<RobotSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RobotMode.CODEC.fieldOf("mode").forGetter(RobotSettings::mode),
            Codec.INT.fieldOf("starts").forGetter(settings -> settings.schedule.on()),
            Codec.INT.fieldOf("stops").forGetter(settings -> settings.schedule.off())).apply(instance, RobotSettings::of));
    public static final StreamCodec<ByteBuf, RobotSettings> STREAM_CODEC = StreamCodec.composite(
            RobotMode.STREAM_CODEC, RobotSettings::mode,
            ByteBufCodecs.VAR_INT, settings -> settings.schedule.on(),
            ByteBufCodecs.VAR_INT, settings -> settings.schedule.off(), RobotSettings::of);

    private static RobotSettings of(RobotMode mode, int starts, int stops) {
        return new RobotSettings(mode, new TimerSchedule(starts, stops));
    }

    public RobotSettings withMode(RobotMode mode) {
        return new RobotSettings(mode, schedule);
    }

    public RobotSettings withSchedule(TimerSchedule schedule) {
        return new RobotSettings(mode, schedule);
    }

    /** Whether the robot works at a time of the day, in minutes since midnight. */
    public boolean isActiveAt(int minuteOfDay) {
        return switch (mode) {
            case CONTINUOUS -> true;
            case DAYTIME -> DAY.isOnAt(minuteOfDay);
            case SCHEDULE -> schedule.isOnAt(minuteOfDay);
        };
    }
}
