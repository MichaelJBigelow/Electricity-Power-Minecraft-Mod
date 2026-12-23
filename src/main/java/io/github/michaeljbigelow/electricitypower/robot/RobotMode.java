package io.github.michaeljbigelow.electricitypower.robot;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** When a robot works. */
public enum RobotMode implements StringRepresentable {
    CONTINUOUS("continuous"),
    DAYTIME("daytime"),
    SCHEDULE("schedule");

    public static final Codec<RobotMode> CODEC = StringRepresentable.fromEnum(RobotMode::values);
    public static final StreamCodec<ByteBuf, RobotMode> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(RobotMode::byId, RobotMode::ordinal);

    private final String name;

    RobotMode(String name) {
        this.name = name;
    }

    /** The mode with this number. If there is none, it is the closest one. */
    public static RobotMode byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
