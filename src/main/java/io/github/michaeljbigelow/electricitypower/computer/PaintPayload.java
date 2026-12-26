package io.github.michaeljbigelow.electricitypower.computer;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells the server what a player has painted on a Computer. The server sends it on to the other players who look at the same
 * Computer.
 *
 * @param containerId the dialog, so that a late message does not change a different Computer
 * @param stroke empty if the player has cleared the whole canvas
 */
public record PaintPayload(int containerId, Optional<PaintStroke> stroke) implements CustomPacketPayload {
    public static final Type<PaintPayload> TYPE = new Type<>(ElectricityPower.id("paint"));
    private static final StreamCodec<ByteBuf, PaintPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.CONTAINER_ID, PaintPayload::containerId,
            ByteBufCodecs.optional(PaintStroke.STREAM_CODEC), PaintPayload::stroke, PaintPayload::new);
    /** Has to change together with the content of the message. */
    private static final String VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playBidirectional(TYPE, STREAM_CODEC, PaintPayload::handle, PaintPayload::handle);
    }

    private void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof ComputerMenu menu && menu.containerId == containerId
                && menu.stillValid(context.player())) {
            menu.paint(context.player(), stroke);
        }
    }

    @Override
    public Type<PaintPayload> type() {
        return TYPE;
    }
}
