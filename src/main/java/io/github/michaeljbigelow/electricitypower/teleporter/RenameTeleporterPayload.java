package io.github.michaeljbigelow.electricitypower.teleporter;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.menu.TeleporterMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells the server the name that a player has typed in the dialog of a Teleporter. The buttons of a dialog can only send a number.
 *
 * @param containerId the dialog, so that a late message does not change a different Teleporter
 */
public record RenameTeleporterPayload(int containerId, String name) implements CustomPacketPayload {
    public static final Type<RenameTeleporterPayload> TYPE = new Type<>(ElectricityPower.id("rename_teleporter"));
    private static final StreamCodec<ByteBuf, RenameTeleporterPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.CONTAINER_ID, RenameTeleporterPayload::containerId,
            ByteBufCodecs.stringUtf8(TeleporterBlockEntity.MAX_NAME_LENGTH), RenameTeleporterPayload::name,
            RenameTeleporterPayload::new);
    /** Has to change together with the content of the message. */
    private static final String VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(TYPE, STREAM_CODEC, RenameTeleporterPayload::handle);
    }

    private void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof TeleporterMenu menu && menu.containerId == containerId
                && menu.stillValid(context.player())) {
            menu.rename(name);
        }
    }

    @Override
    public Type<RenameTeleporterPayload> type() {
        return TYPE;
    }
}
