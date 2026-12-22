package io.github.michaeljbigelow.electricitypower.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * The battery in a tool. Every item with this component can be charged in the charging station.
 *
 * @param charge what is left, from 0 to the capacity
 * @param capacity the charge of a full battery
 */
public record Battery(int charge, int capacity) {
    public static final Codec<Battery> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("charge").forGetter(Battery::charge),
            ExtraCodecs.POSITIVE_INT.fieldOf("capacity").forGetter(Battery::capacity)).apply(instance, Battery::new));
    public static final StreamCodec<ByteBuf, Battery> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Battery::charge, ByteBufCodecs.VAR_INT, Battery::capacity, Battery::new);

    public static Battery full(int capacity) {
        return new Battery(capacity, capacity);
    }

    /** The same battery with a different charge, which is limited to what is possible. */
    public Battery withCharge(int charge) {
        return new Battery(Math.clamp(charge, 0, capacity), capacity);
    }

    public boolean isEmpty() {
        return charge <= 0;
    }

    public boolean isFull() {
        return charge >= capacity;
    }

    /** The charge as a part of the capacity, from 0 to 1. */
    public float level() {
        return Math.clamp((float) charge / capacity, 0, 1);
    }
}
