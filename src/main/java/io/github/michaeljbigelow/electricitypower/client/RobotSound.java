package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** The hum of a robot while it drives. It goes on in silence while the robot stands still, like that of a minecart. */
public final class RobotSound extends AbstractTickableSoundInstance {
    public static final Identifier LAWNMOWER = ElectricityPower.id("robot_lawnmower.drive");
    public static final Identifier VACUUM = ElectricityPower.id("robotic_vacuum.drive");

    /** How much of the difference in volume is made up in a tick. */
    private static final float FADE = 0.2F;

    private final Robot robot;
    private final float drivingVolume;

    private RobotSound(Robot robot, Identifier name, float drivingVolume, float pitch) {
        super(SoundEvent.createVariableRangeEvent(name), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.robot = robot;
        this.drivingVolume = drivingVolume;
        looping = true;
        volume = 0;
        this.pitch = pitch;
        follow();
    }

    /** The motors are electric, so they are quiet. */
    private static RobotSound of(Robot robot) {
        return robot instanceof RoboticVacuum ? new RobotSound(robot, VACUUM, 0.12F, 1.4F)
                : new RobotSound(robot, LAWNMOWER, 0.35F, 0.6F);
    }

    /** Every robot gets its sound when it appears on the client. */
    public static void register(IEventBus gameEventBus) {
        gameEventBus.addListener((EntityJoinLevelEvent event) -> {
            if (event.getLevel().isClientSide() && event.getEntity() instanceof Robot robot) {
                Minecraft.getInstance().getSoundManager().queueTickingSound(of(robot));
            }
        });
    }

    private void follow() {
        x = robot.getX();
        y = robot.getY();
        z = robot.getZ();
    }

    @Override
    public boolean canPlaySound() {
        return !robot.isSilent();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (robot.isRemoved()) {
            stop();
            return;
        }
        follow();
        volume = Mth.lerp(FADE, volume, robot.status().isDriving() ? drivingVolume : 0);
    }
}
