package io.github.michaeljbigelow.electricitypower.robot;

import io.github.michaeljbigelow.electricitypower.menu.RoboticVacuumMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Drives through the whole house and collects the items that lie on the floor in its dust bin. The {@link HouseMap} says where it
 * can go. It never leaves the house and does not open doors. On a Charging Station, it empties the bin into the station.
 */
public class RoboticVacuum extends Robot {
    /** How far it goes from the place where it was put down, in blocks. */
    public static final int RANGE = HouseMap.RANGE;
    public static final String OUTDOORS_KEY = "entity.electricitypower.robotic_vacuum.outdoors";

    /** How close to the middle of a block is close enough. The vacuum must not drive farther than twice of that in a tick. */
    private static final double TOLERANCE = 0.07;

    // The rest is worked out again after loading.
    /** Where the vacuum has been in this round. After the last place, the next round starts. */
    private final Set<BlockPos> cleaned = new HashSet<>();
    /** Where it got stuck in this round. */
    private final Set<BlockPos> blocked = new HashSet<>();
    /** The places that it is driving to, one after the other. */
    private final Deque<BlockPos> route = new ArrayDeque<>();
    private Direction heading = Direction.NORTH;

    public RoboticVacuum(EntityType<? extends RoboticVacuum> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createRobotAttributes().add(Attributes.STEP_HEIGHT, HouseMap.STEP_HEIGHT);
    }

    @Override
    public Item item() {
        return ModItems.ROBOTIC_VACUUM.get();
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new RoboticVacuumMenu(containerId, inventory, bin(), this);
    }

    private boolean isIndoors() {
        return HouseMap.hasRoof(level(), HouseMap.placeOf(this));
    }

    @Override
    public @Nullable Component warning() {
        Component warning = super.warning();
        return warning == null && !isIndoors() ? Component.translatable(OUTDOORS_KEY) : warning;
    }

    @Override
    protected RobotStatus clean(ServerLevel level) {
        if (!isIndoors()) {
            return RobotStatus.OUTDOORS;
        }
        collectItems(level);
        if (!route.isEmpty() && followRoute() == Drive.ON_THE_WAY) {
            return RobotStatus.WORKING;
        }
        BlockPos place = HouseMap.placeOf(this);
        cleaned.add(place);
        if (findRoute(place, pos -> !cleaned.contains(pos) && !isStation(level, pos))) {
            followRoute();
            return RobotStatus.WORKING;
        }
        boolean isStuck = cleaned.size() == 1;
        cleaned.clear();
        blocked.clear();
        if (isStuck) {
            waitUntilUnblocked();
            return RobotStatus.BLOCKED;
        }
        return RobotStatus.WORKING;
    }

    /** It comes back in the same round, as soon as the bin has room. */
    @Override
    protected void leaveBehind(ItemEntity item) {
        cleaned.remove(item.blockPosition());
    }

    @Override
    protected void forgetWay() {
        route.clear();
    }

    @Override
    protected @Nullable BlockPos chooseStation(ServerLevel level, boolean onlyWithPower) {
        BlockPos place = HouseMap.placeOf(this);
        if (findRoute(place, pos -> isFree(level, pos) && hasPower(level, pos))
                || !onlyWithPower && findRoute(place, pos -> isFree(level, pos))) {
            return route.getLast();
        }
        // Maybe the way is free again when it looks the next time.
        blocked.clear();
        return null;
    }

    @Override
    protected Drive driveToStation(BlockPos station) {
        return followRoute();
    }

    private boolean findRoute(BlockPos place, Predicate<BlockPos> isGoal) {
        route.clear();
        List<BlockPos> way = home == null ? null : new HouseMap(this, home).findWay(place, heading, blocked, isGoal);
        if (way == null) {
            return false;
        }
        // From the middle of its own place, it does not get caught at a corner.
        route.add(place);
        route.addAll(way);
        startDriving();
        return true;
    }

    /** Drives on for a tick, from the middle of one block to the middle of the next one. */
    private Drive followRoute() {
        BlockPos next = route.peek();
        if (next != null && distanceTo(Vec3.atBottomCenterOf(next)) <= TOLERANCE) {
            if (!isBinFull()) {
                cleaned.add(next);
            }
            route.remove();
            BlockPos last = next;
            next = route.peek();
            if (next != null) {
                heading = Direction.getApproximateNearest(next.getX() - last.getX(), 0, next.getZ() - last.getZ());
            }
        }
        if (next == null) {
            return Drive.ARRIVED;
        }
        Vec3 middle = Vec3.atBottomCenterOf(next);
        if (isStuck() || distanceTo(middle) > 1.5) {
            blocked.add(next);
            route.clear();
            return Drive.LOST;
        }
        steerTo(middle);
        return Drive.ON_THE_WAY;
    }

    /** Otherwise, it would open doors with pressure plates. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
