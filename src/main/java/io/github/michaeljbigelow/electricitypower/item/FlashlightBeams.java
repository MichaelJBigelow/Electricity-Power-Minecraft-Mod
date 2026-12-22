package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.BeamLightBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Makes the flashlights shine. Light in the game always comes from a block, so there are invisible {@link BeamLightBlock}s
 * along the beam of every flashlight. They move with it, and everybody sees them.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class FlashlightBeams {
    /** How many blocks the beam reaches. */
    public static final int RANGE = 24;
    private static final int TICKS_PER_SECOND = 20;
    /** The light where the beam ends, which is as bright as possible, and on the way there. */
    private static final int SPOT_LIGHT = 15;
    private static final int PATH_LIGHT = 11;
    private static final double PATH_STEP = 6;
    /** How far the spot moves back towards the player if there is no room for it, for example in tall grass. */
    private static final double SPOT_STEP = 0.5;
    private static final int SPOT_TRIES = 8;

    /** Where the lights of each dimension are, and how bright. */
    private static final Map<ServerLevel, Long2IntMap> LIGHTS = new IdentityHashMap<>();

    private FlashlightBeams() {
    }

    @SubscribeEvent
    static void afterLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Long2IntMap lights = new Long2IntOpenHashMap();
            for (Player player : level.players()) {
                if (player.isAlive() && !player.isSpectator() && FlashlightItem.isShining(player.getMainHandItem())) {
                    addBeam(level, player, lights);
                    if (level.getGameTime() % TICKS_PER_SECOND == 0) {
                        FlashlightItem.drain(player.getMainHandItem());
                    }
                }
            }
            replaceLights(level, lights);
        }
    }

    @SubscribeEvent
    static void levelUnloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LIGHTS.remove(level);
        }
    }

    /** Whether a flashlight shines on this position. A light where none does is left over and can go. */
    public static boolean isLit(ServerLevel level, BlockPos pos) {
        return LIGHTS.getOrDefault(level, Long2IntMaps.EMPTY_MAP).containsKey(pos.asLong());
    }

    private static void addBeam(ServerLevel level, Player player, Long2IntMap lights) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        Vec3 end = level.clip(new ClipContext(eye, eye.add(look.scale(RANGE)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        double length = eye.distanceTo(end);
        for (double distance = 0; distance < length; distance += PATH_STEP) {
            addLight(level, eye.add(look.scale(distance)), PATH_LIGHT, lights);
        }
        for (int i = 1; i <= SPOT_TRIES && i * SPOT_STEP <= length; i++) {
            if (addLight(level, eye.add(look.scale(length - i * SPOT_STEP)), SPOT_LIGHT, lights)) {
                return;
            }
        }
        // The player stands right in front of a wall.
        addLight(level, eye, SPOT_LIGHT, lights);
    }

    private static boolean addLight(ServerLevel level, Vec3 where, int light, Long2IntMap lights) {
        BlockPos pos = BlockPos.containing(where);
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || !BeamLightBlock.canReplace(level.getBlockState(pos))) {
            return false;
        }
        lights.merge(pos.asLong(), light, Math::max);
        return true;
    }

    private static void replaceLights(ServerLevel level, Long2IntMap lights) {
        Long2IntMap old = LIGHTS.getOrDefault(level, Long2IntMaps.EMPTY_MAP);
        if (lights.isEmpty() && old.isEmpty()) {
            return;
        }
        LIGHTS.put(level, lights);
        lights.forEach((packedPos, light) -> {
            BlockPos pos = BlockPos.of(packedPos);
            BlockState present = level.getBlockState(pos);
            BlockState wanted = ModBlocks.BEAM_LIGHT.get().replacing(present, light);
            if (present != wanted) {
                level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        for (long packedPos : old.keySet()) {
            BlockPos pos = BlockPos.of(packedPos);
            // In a chunk that is not loaded any more, the light notices by itself when the chunk is loaded again.
            if (!lights.containsKey(packedPos) && level.isLoaded(pos)) {
                BeamLightBlock.remove(level, pos);
            }
        }
    }
}
