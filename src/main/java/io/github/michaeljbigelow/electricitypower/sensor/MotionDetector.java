package io.github.michaeljbigelow.electricitypower.sensor;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Finds out for one Motion Sensor whether something moves in front of it: a player, a mob, or an object such as an item, a
 * minecart or an arrow.
 *
 * <p>Looking for walls in between is the only part that takes some time, so it comes last, and only for what has moved.
 */
public final class MotionDetector {
    /** Something has moved when it is this far from where it was. Slow movements add up until then. */
    private static final double MIN_DISTANCE = 0.05;
    /** Keeps the line of sight out of the blocks at both of its ends. */
    private static final double GAP = 0.001;
    /**
     * The points of an entity that the sensor looks for, as fractions of its width, height and depth. The middle comes first,
     * because it is visible most of the time. The others are for something that is half hidden.
     */
    private static final double[][] POINTS = {{0.5, 0.5, 0.5}, {0.5, 0.9, 0.5}, {0.5, 0.1, 0.5},
            {0.1, 0.5, 0.1}, {0.9, 0.5, 0.9}, {0.1, 0.5, 0.9}, {0.9, 0.5, 0.1}};

    /** Everything that is in the space, visible or not, and where it was when it last moved. */
    private Int2ObjectMap<Vec3> positions = new Int2ObjectOpenHashMap<>();

    /**
     * Whether something that the sensor can see has moved since the last call.
     *
     * @param front a horizontal direction
     */
    public boolean detect(Level level, BlockPos pos, Direction front, SensorSettings settings) {
        AABB space = settings.space(pos, front);
        List<Entity> entities = level.getEntities((Entity) null, space, EntitySelector.NO_SPECTATORS);
        Int2ObjectMap<Vec3> newPositions = new Int2ObjectOpenHashMap<>(entities.size());
        boolean detected = false;
        for (Entity entity : entities) {
            Vec3 last = positions.get(entity.getId());
            boolean moved = last == null ? isMoving(entity) : last.distanceToSqr(entity.position()) >= MIN_DISTANCE * MIN_DISTANCE;
            // This also has to be up to date for what is behind a wall. Otherwise, it would count as soon as the wall is gone.
            newPositions.put(entity.getId(), last == null || moved ? entity.position() : last);
            detected = detected || moved && canSee(level, pos, front, space, entity);
        }
        positions = newPositions;
        return detected;
    }

    /** Forgets where everything was, because nobody has looked for a while. */
    public void reset() {
        positions = new Int2ObjectOpenHashMap<>();
    }

    /** For something that was not there before. It may be too fast to still be there next time, like an arrow. */
    private static boolean isMoving(Entity entity) {
        // The game moves players between two ticks, so their old position is of no use.
        Vec3 movement = entity instanceof Player ? entity.getKnownMovement() : entity.position().subtract(entity.oldPosition());
        return movement.lengthSqr() >= MIN_DISTANCE * MIN_DISTANCE;
    }

    /** Whether there is a straight line from the middle of the front to a part of the entity without a wall in between. */
    private static boolean canSee(Level level, BlockPos pos, Direction front, AABB space, Entity entity) {
        Vec3 eye = Vec3.atCenterOf(pos).relative(front, 0.5 + GAP);
        // Without the parts that stick out of the space, for example behind the front.
        AABB visible = entity.getBoundingBox().intersect(space);
        for (double[] point : POINTS) {
            Vec3 target = new Vec3(visible.minX + point[0] * visible.getXsize(), visible.minY + point[1] * visible.getYsize(),
                    visible.minZ + point[2] * visible.getZsize());
            if (SensorSettings.isInView(pos, front, target) && isClear(level, eye, target)) {
                return true;
            }
        }
        return false;
    }

    /** Glass, plants and water do not get in the way, but every other block does, as far as its shape goes. */
    private static boolean isClear(Level level, Vec3 eye, Vec3 target) {
        return level.clip(new ClipContext(eye, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()))
                .getType() == HitResult.Type.MISS;
    }
}
