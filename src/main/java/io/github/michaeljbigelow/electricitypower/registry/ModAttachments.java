package io.github.michaeljbigelow.electricitypower.registry;

import com.mojang.serialization.MapCodec;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What the mod remembers about players and chunks. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ElectricityPower.MOD_ID);

    /** Present on a player who already got a handbook in this world, also after dying. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Unit>> GOT_HANDBOOK =
            ATTACHMENT_TYPES.register("got_handbook", () -> AttachmentType.builder(() -> Unit.INSTANCE)
                    .serialize(MapCodec.unit(Unit.INSTANCE)).copyOnDeath().build());

    /** What players have changed about the blocks of a chunk with the Config Tool. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FaceWirings>> FACE_WIRINGS =
            ATTACHMENT_TYPES.register("face_wirings", () -> AttachmentType.builder(() -> FaceWirings.NONE)
                    .serialize(FaceWirings.CODEC, wirings -> !wirings.blocks().isEmpty()).sync(new FaceWirings.Sync()).build());

    /** Whether a player has sneaked at the end of the last tick. Not saved, because it only tells when the key goes down. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SNEAKED =
            ATTACHMENT_TYPES.register("sneaked", () -> AttachmentType.builder(() -> false).build());

    /** The game time when a reactor last wore out the hazmat suit of a player. Not saved, because it only matters for one tick. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LAST_IRRADIATED =
            ATTACHMENT_TYPES.register("last_irradiated", () -> AttachmentType.builder(() -> -1L).build());

    private ModAttachments() {
    }
}
