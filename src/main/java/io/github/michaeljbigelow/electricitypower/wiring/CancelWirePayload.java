package io.github.michaeljbigelow.electricitypower.wiring;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells the server that a player has pressed Esc to cancel the line of the Wire Tool. Only the client knows about keys. */
public record CancelWirePayload() implements CustomPacketPayload {
    public static final Type<CancelWirePayload> TYPE = new Type<>(ElectricityPower.id("cancel_wire"));
    private static final StreamCodec<ByteBuf, CancelWirePayload> STREAM_CODEC = StreamCodec.unit(new CancelWirePayload());
    /** Has to change together with the content of the message. */
    private static final String VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(TYPE, STREAM_CODEC, (payload, context) -> WireToolItem.cancel(context.player()));
    }

    @Override
    public Type<CancelWirePayload> type() {
        return TYPE;
    }
}
