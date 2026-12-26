package io.github.michaeljbigelow.electricitypower.sensor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a player has chosen for a Motion Sensor. Numbers that are too small or too big are corrected.
 *
 * @param time how long power gets through after a movement, as the number on the dial
 * @param forward how many blocks the sensor sees in front of it
 * @param up how many blocks it sees above its own height
 * @param down how many blocks it sees below its own height
 */
public record SensorSettings(int time, int forward, int up, int down) {
    /** One of the numbers. */
    public enum Setting {
        TIME(1, 10), FORWARD(1, 16), UP(0, 8), DOWN(0, 8);

        private final int first;
        private final int last;

        Setting(int first, int last) {
            this.first = first;
            this.last = last;
        }

        public int first() {
            return first;
        }

        public int last() {
            return last;
        }

        public boolean allows(int value) {
            return value >= first && value <= last;
        }

        private int closest(int value) {
            return Math.clamp(value, first, last);
        }
    }

    /** For a sensor on a wall, a block or two above the floor. */
    public static final SensorSettings DEFAULT = new SensorSettings(3, 7, 1, 2);

    public static final int MIN_REACH = Setting.FORWARD.first() + Setting.UP.first() + Setting.DOWN.first();
    public static final int MAX_REACH = Setting.FORWARD.last() + Setting.UP.last() + Setting.DOWN.last();

    /** The seconds for each number on the dial, beginning with 1. */
    private static final int[] SECONDS = {2, 5, 10, 15, 20, 30, 45, 60, 120, 300};
    private static final int TICKS_PER_SECOND = 20;

    public SensorSettings {
        time = Setting.TIME.closest(time);
        forward = Setting.FORWARD.closest(forward);
        up = Setting.UP.closest(up);
        down = Setting.DOWN.closest(down);
    }

    public int get(Setting setting) {
        return switch (setting) {
            case TIME -> time;
            case FORWARD -> forward;
            case UP -> up;
            case DOWN -> down;
        };
    }

    /** The same, but with another value for one of the numbers. */
    public SensorSettings with(Setting setting, int value) {
        return new SensorSettings(setting == Setting.TIME ? value : time, setting == Setting.FORWARD ? value : forward,
                setting == Setting.UP ? value : up, setting == Setting.DOWN ? value : down);
    }

    /** The blocks in all three directions together. The sensor needs power for each of them. */
    public int reach() {
        return forward + up + down;
    }

    /** How long power gets through after the last movement. */
    public int seconds() {
        return secondsAt(time);
    }

    /** The same for any number on the dial. */
    public static int secondsAt(int time) {
        return SECONDS[time - Setting.TIME.first()];
    }

    public int ticks() {
        return seconds() * TICKS_PER_SECOND;
    }

    /**
     * The space that the sensor watches. It begins at the front of the block, so nothing beside the block or behind it is in it.
     * To the left and to the right, it is as wide as {@link #isInView} allows at its far end.
     *
     * @param front a horizontal direction
     */
    public AABB space(BlockPos pos, Direction front) {
        Direction side = front.getClockWise();
        Vec3 middle = Vec3.atCenterOf(pos).relative(front, 0.5);
        double width = forward + 0.5;
        return new AABB(middle.relative(side, -width), middle.relative(side, width).relative(front, forward))
                .expandTowards(0, up + 0.5, 0).expandTowards(0, -down - 0.5, 0);
    }

    /** Whether a point in the space is within 45 degrees to the left or to the right of the front. */
    public static boolean isInView(BlockPos pos, Direction front, Vec3 point) {
        Vec3 offset = point.subtract(Vec3.atCenterOf(pos).relative(front, 0.5));
        double ahead = offset.dot(front.getUnitVec3());
        double aside = Math.abs(offset.dot(front.getClockWise().getUnitVec3()));
        return ahead >= 0 && aside <= ahead + 0.5;
    }
}
