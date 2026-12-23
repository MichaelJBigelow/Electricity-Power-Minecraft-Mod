package io.github.michaeljbigelow.electricitypower.robot;

import java.util.Locale;

/** What a robot is doing. */
public enum RobotStatus {
    /** A player turned it off. */
    OFF(Light.NONE),
    /** It mows or vacuums. */
    WORKING(Light.GREEN),
    /** On the way to a Charging Station. */
    RETURNING(Light.GREEN),
    CHARGING(Light.ORANGE),
    /** It is on a Charging Station that has no power. */
    NO_POWER(Light.RED),
    /** It waits until it is time to work. */
    WAITING(Light.ORANGE),
    /** The battery is low, but there is no Charging Station that it can drive to. */
    NO_STATION(Light.RED),
    /** The battery is empty, so it cannot even drive to a Charging Station. */
    EMPTY(Light.RED),
    /** There is no way to any part of the place where it works. */
    BLOCKED(Light.RED),
    /** A Robotic Vacuum has no roof above it. */
    OUTDOORS(Light.RED),
    /** A Robotic Vacuum has no room for more items. */
    BIN_FULL(Light.RED);

    /** The color of the light at the top. */
    public enum Light {
        NONE, GREEN, ORANGE, RED
    }

    private final Light light;

    RobotStatus(Light light) {
        this.light = light;
    }

    /** The status with this number. If there is none, it is the closest one. */
    public static RobotStatus byId(int id) {
        return values()[Math.clamp(id, 0, values().length - 1)];
    }

    public Light light() {
        return light;
    }

    public boolean isDriving() {
        return this == WORKING || this == RETURNING;
    }

    /** Whether it needs the help of a player. */
    public boolean isProblem() {
        return light == Light.RED;
    }

    /**
     * The key of the text in the dialog.
     *
     * @param robot the name of the robot in the registry
     */
    public String key(String robot) {
        return "container.electricitypower." + robot + ".status." + name().toLowerCase(Locale.ROOT);
    }
}
