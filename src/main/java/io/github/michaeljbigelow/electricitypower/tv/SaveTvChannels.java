package io.github.michaeljbigelow.electricitypower.tv;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.VintageTvMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent to the server when a player saves the channels in the dialog of a TV. It does not say which TV that is: the server only
 * changes the one whose dialog the player has open.
 */
public record SaveTvChannels(int containerId, TvChannels channels) implements CustomPacketPayload {
    /** Has to change whenever the message looks different, so that old and new versions of the mod do not misunderstand it. */
    private static final String VERSION = "1";

    public static final Type<SaveTvChannels> TYPE = new Type<>(ElectricityPower.id("save_tv_channels"));
    public static final StreamCodec<ByteBuf, SaveTvChannels> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SaveTvChannels::containerId,
            TvChannels.STREAM_CODEC, SaveTvChannels::channels,
            SaveTvChannels::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(TYPE, STREAM_CODEC, SaveTvChannels::handle);
    }

    private void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof VintageTvMenu menu && menu.containerId == containerId
                && menu.stillValid(context.player()) && !context.player().isSpectator()) {
            menu.save(context.player(), channels);
        }
    }

    @Override
    public Type<SaveTvChannels> type() {
        return TYPE;
    }
}
