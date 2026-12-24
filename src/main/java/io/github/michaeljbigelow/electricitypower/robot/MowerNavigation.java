package io.github.michaeljbigelow.electricitypower.robot;

import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Finds the way like an animal, but drives exactly over the middle of every block. The mower is nearly as wide as a block, so it
 * would get caught at a corner if it turned earlier.
 */
class MowerNavigation extends GroundPathNavigation {
    /** How close to the middle of a block is close enough. The mower must not drive farther than twice of that in a tick. */
    static final double TOLERANCE = 0.07;

    private final RobotLawnmower mower;

    MowerNavigation(RobotLawnmower mower, Level level) {
        super(mower, level);
        this.mower = mower;
        // It would drive into the house otherwise.
        nodeEvaluator.setCanPassDoors(false);
    }

    @Override
    protected void followThePath() {
        Vec3 next = path.getNextEntityPos(mob);
        if (Math.abs(mob.getX() - next.x) <= TOLERANCE && Math.abs(mob.getZ() - next.z) <= TOLERANCE) {
            if (Math.abs(mob.getY() - next.y) < getMaxVerticalDistanceToWaypoint()) {
                path.advance();
            } else if (mob.getY() > next.y) {
                // It hangs on the edge of a higher block next to it. Only from the exact middle, it is sure to sink down.
                mob.setPos(next.x, mob.getY(), next.z);
                mower.stopRolling();
            }
        }
        doStuckDetection(getTempMobPos());
    }
}
