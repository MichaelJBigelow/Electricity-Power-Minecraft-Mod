package io.github.michaeljbigelow.electricitypower.teleporter;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModAttachments;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Takes players from one Teleporter to another. A trip starts when a player who stands on a Teleporter presses the key to sneak.
 * Holding it does nothing more, so nobody goes back right after arriving.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class TeleporterTrips {
    private static final String KEY = "block.electricitypower.teleporter.";
    public static final String NO_DESTINATION_KEY = KEY + "no_destination";
    /** %s is the place of the destination. */
    public static final String MISSING_KEY = KEY + "missing";
    public static final String BLOCKED_KEY = KEY + "blocked";

    private TeleporterTrips() {
    }

    @SubscribeEvent
    static void playerTicked(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** Starts a trip if the player has pressed the key since the last call. */
    public static void tick(ServerPlayer player) {
        // Not isShiftKeyDown: the game does not update that while the player waits for a different dimension to load.
        boolean sneaks = player.getLastClientInput().shift();
        if (sneaks == player.getData(ModAttachments.SNEAKED)) {
            return;
        }
        player.setData(ModAttachments.SNEAKED, sneaks);
        if (sneaks && player.onGround() && !player.isPassenger() && !player.isSpectator()) {
            BlockPos pos = blockBelow(player);
            if (player.level().getBlockEntity(pos) instanceof TeleporterBlockEntity teleporter) {
                start(player, teleporter);
            }
        }
    }

    /** The block that the player stands on. A carpet in between does not count. */
    @SuppressWarnings("deprecation")
    private static BlockPos blockBelow(ServerPlayer player) {
        return player.getOnPosLegacy();
    }

    private static void start(ServerPlayer player, TeleporterBlockEntity teleporter) {
        GlobalPos destination = teleporter.destination();
        if (destination == null) {
            player.sendOverlayMessage(Component.translatable(NO_DESTINATION_KEY));
            return;
        }
        ServerLevel level = player.level();
        if (!teleporter.getBlockState().getValue(TeleporterBlock.POWERED)) {
            player.sendOverlayMessage(OutletBlock.describeCircuit(PowerNetwork.get(level), teleporter.getBlockPos()));
            return;
        }
        ServerLevel target = level.getServer().getLevel(destination.dimension());
        // This loads the chunk if necessary.
        if (target == null || !(target.getBlockState(destination.pos()).getBlock() instanceof TeleporterBlock)) {
            // The directory does not find out about commands in strict mode.
            TeleporterDirectory.get(level.getServer()).remove(destination);
            player.sendOverlayMessage(Component.translatable(MISSING_KEY, TeleporterTexts.place(destination, level.dimension())));
            return;
        }
        Vec3 arrival = findRoom(player, target, destination.pos());
        if (arrival == null) {
            player.sendOverlayMessage(Component.translatable(BLOCKED_KEY));
            return;
        }
        Vec3 departure = player.position();
        // The player keeps looking in the same direction.
        if (player.teleportTo(target, arrival.x, arrival.y, arrival.z, Set.of(), player.getYRot(), player.getXRot(), true)) {
            level.gameEvent(GameEvent.TELEPORT, departure, GameEvent.Context.of(player));
            showTrip(level, departure);
            showTrip(target, arrival);
        }
    }

    /** Where the player would stand on a Teleporter, or null if there is something in the way. */
    private static @Nullable Vec3 findRoom(ServerPlayer player, ServerLevel level, BlockPos teleporter) {
        BlockPos above = teleporter.above();
        // Not 0 if there is a carpet, for example.
        double floor = level.getBlockFloorHeight(above);
        if (floor < 0 || floor >= 1) {
            return null;
        }
        Vec3 place = Vec3.atBottomCenterOf(above).add(0, floor, 0);
        AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(place).deflate(1.0E-7);
        return level.noBlockCollision(player, body) ? place : null;
    }

    private static void showTrip(ServerLevel level, Vec3 place) {
        level.playSound(null, place.x, place.y, place.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.PORTAL, place.x, place.y + 1, place.z, 40, 0.3, 0.6, 0.3, 0.3);
    }
}
