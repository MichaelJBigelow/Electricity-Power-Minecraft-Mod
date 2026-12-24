package io.github.michaeljbigelow.electricitypower.robot;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;

/** Turns on the spot before it drives on, like a real robot with a motor in every wheel. */
class RobotMoveControl extends MoveControl<Robot> {
    /** In degrees per tick. A turn to the next lane takes a third of a second. */
    private static final float TURN_SPEED = 15;
    /** The robot corrects a small angle while it drives. */
    private static final float DRIVING_ANGLE = 20;

    RobotMoveControl(Robot mower) {
        super(mower);
    }

    @Override
    public void tick() {
        if (operation == Operation.MOVE_TO) {
            float wanted = (float) (Mth.atan2(wantedZ - mob.getZ(), wantedX - mob.getX()) * Mth.RAD_TO_DEG) - 90;
            if (Math.abs(Mth.wrapDegrees(wanted - mob.getYRot())) > DRIVING_ANGLE) {
                mob.setYRot(rotlerp(mob.getYRot(), wanted, TURN_SPEED));
                mob.setSpeed(0);
                mob.stopRolling();
                operation = Operation.WAIT;
                return;
            }
        }
        super.tick();
    }
}
