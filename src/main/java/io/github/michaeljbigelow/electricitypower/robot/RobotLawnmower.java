package io.github.michaeljbigelow.electricitypower.robot;

import io.github.michaeljbigelow.electricitypower.menu.RobotLawnmowerMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Mows the lawn around the place where it was put down. A player chooses the plants that it cuts. What they drop goes into its
 * collector, together with the items on its way.
 */
public class RobotLawnmower extends Robot {
    /** How far away a Charging Station can be, in blocks. */
    public static final int STATION_RANGE = 32;

    /** How much higher or lower than the starting point the lawn can be. */
    private static final int LAWN_HEIGHT = 8;
    /** The mower tries this many Charging Stations. Looking for a way to one that has none takes long. */
    private static final int MAX_CANDIDATES = 5;

    /** Where the mower is in the {@link MowingPattern}. */
    private int step;
    private MowerPlants plants = MowerPlants.DEFAULT;

    // The rest is worked out again after loading.
    /** The part of the lawn that the mower is driving to. */
    private @Nullable BlockPos goal;
    /** How many parts of the lawn in a row could not be reached. */
    private int unreachable;

    public RobotLawnmower(EntityType<? extends RobotLawnmower> type, Level level) {
        super(type, level);
        getNavigation().setMaxVisitedNodesMultiplier(2);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createRobotAttributes()
                // Lawns in this game go up and down by a whole block.
                .add(Attributes.STEP_HEIGHT, 1)
                .add(Attributes.FOLLOW_RANGE, STATION_RANGE + 16);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new MowerNavigation(this, level);
    }

    @Override
    public Item item() {
        return ModItems.ROBOT_LAWNMOWER.get();
    }

    public MowerPlants plants() {
        return plants;
    }

    /** Takes effect right away. */
    public void setPlants(MowerPlants plants) {
        this.plants = plants;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new RobotLawnmowerMenu(containerId, inventory, bin(), this);
    }

    @Override
    protected RobotStatus clean(ServerLevel level) {
        cutPlants(level);
        collectItems(level);
        if (goal != null) {
            Drive drive = driveTo(goal);
            if (drive == Drive.ON_THE_WAY) {
                return RobotStatus.WORKING;
            }
            step = MowingPattern.next(step);
            goal = null;
        }
        if (!onGround() && !isInLiquid()) {
            // There is no way to anywhere while it falls down a step, so it would skip parts of the lawn.
            return RobotStatus.WORKING;
        }
        goal = nextGoal(level);
        if (goal != null) {
            driveTo(goal);
        } else {
            stopRolling();
            if (unreachable >= MowingPattern.CELLS) {
                unreachable = 0;
                waitUntilUnblocked();
            }
        }
        return RobotStatus.WORKING;
    }

    private boolean isPartOfLawn(BlockPos pos) {
        return MowingPattern.contains(pos.getX() - home.getX(), pos.getZ() - home.getZ())
                && Math.abs(pos.getY() - home.getY()) <= LAWN_HEIGHT;
    }

    /** Cuts the chosen plants below the mower. */
    private void cutPlants(ServerLevel level) {
        AABB blades = getBoundingBox().deflate(0.05, 0, 0.05);
        int y = feet().getY();
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(blades.minX), y, Mth.floor(blades.minZ),
                Mth.floor(blades.maxX), y, Mth.floor(blades.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (isPartOfLawn(pos) && plants.cuts(state)) {
                cut(level, pos, state);
            }
        }
    }

    /**
     * What the plant drops goes straight into the collector. As an item, nobody could pick it up for half a second, and the mower
     * would be gone by then.
     */
    private void cut(ServerLevel level, BlockPos pos, BlockState state) {
        // Before the plant is gone, because what tall grass drops depends on both of its halves.
        List<ItemStack> drops = level.getGameRules().get(GameRules.BLOCK_DROPS)
                ? Block.getDrops(state, level, pos, null, this, ItemStack.EMPTY) : List.of();
        level.destroyBlock(pos, false, this);
        for (ItemStack drop : drops) {
            Block.popResource(level, pos, putIntoBin(drop));
        }
    }

    /**
     * Finds the next part of the lawn that the mower can get to, and the way there. It looks for only one way in a tick, because
     * that takes long if there is none, for example into a house.
     */
    private @Nullable BlockPos nextGoal(ServerLevel level) {
        while (unreachable < MowingPattern.CELLS) {
            BlockPos ground = findGround(level, home.getX() + MowingPattern.x(step), home.getZ() + MowingPattern.z(step));
            if (ground != null) {
                if (findWay(ground)) {
                    unreachable = 0;
                    return ground;
                }
                skipStep();
                return null;
            }
            skipStep();
        }
        return null;
    }

    private void skipStep() {
        unreachable++;
        step = MowingPattern.next(step);
    }

    /** The place in a column where the mower can stand, as close as possible to its own height. */
    private @Nullable BlockPos findGround(ServerLevel level, int x, int z) {
        int y = feet().getY();
        for (int distance = 0; distance <= 2 * LAWN_HEIGHT; distance++) {
            for (int side = distance == 0 ? 1 : -1; side <= 1; side += 2) {
                BlockPos pos = new BlockPos(x, y + side * distance, z);
                if (isPartOfLawn(pos) && level.isLoaded(pos) && canStandAt(level, pos)) {
                    return pos;
                }
            }
        }
        return null;
    }

    private boolean canStandAt(ServerLevel level, BlockPos pos) {
        PathType type = WalkNodeEvaluator.getPathTypeStatic(this, pos);
        return type != PathType.OPEN && getPathfindingMalus(type) >= 0 && !isStation(level, pos.below());
    }

    @Override
    protected void forgetWay() {
        goal = null;
    }

    @Override
    protected @Nullable BlockPos chooseStation(ServerLevel level, boolean onlyWithPower) {
        Comparator<BlockPos> withPowerFirst = Comparator.comparing(pos -> !hasPower(level, pos));
        return stationsNearby(level).stream()
                .filter(pos -> !onlyWithPower || hasPower(level, pos))
                .filter(pos -> isFree(level, pos))
                .sorted(withPowerFirst.thenComparingDouble(pos -> pos.distToCenterSqr(position())))
                .limit(MAX_CANDIDATES)
                .filter(pos -> findWay(pos.above()))
                .findFirst().orElse(null);
    }

    @Override
    protected Drive driveToStation(BlockPos station) {
        if (level() instanceof ServerLevel level) {
            collectItems(level);
        }
        return driveTo(station.above());
    }

    private List<BlockPos> stationsNearby(ServerLevel level) {
        List<BlockPos> stations = new ArrayList<>();
        BlockPos center = blockPosition();
        for (int x = SectionPos.blockToSectionCoord(center.getX() - STATION_RANGE);
                x <= SectionPos.blockToSectionCoord(center.getX() + STATION_RANGE); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.getZ() - STATION_RANGE);
                    z <= SectionPos.blockToSectionCoord(center.getZ() + STATION_RANGE); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().keySet().stream()
                            .filter(pos -> pos.closerThan(center, STATION_RANGE) && isStation(level, pos)).forEach(stations::add);
                }
            }
        }
        return stations;
    }

    /** @return whether there is a way. The mower follows it with {@link #driveTo} */
    private boolean findWay(BlockPos target) {
        PathNavigation navigation = getNavigation();
        navigation.stop();
        Path path = navigation.createPath(target, 0);
        if (path == null || !path.canReach()) {
            return false;
        }
        // The mower is already at the start. It would turn around to get to the exact middle of it.
        if (path.notStarted() && path.getNodeCount() > 1) {
            path.advance();
        }
        navigation.moveTo(path, 1);
        startDriving();
        return true;
    }

    /** Drives on for a tick, on the way that {@link #findWay} found. */
    private Drive driveTo(BlockPos target) {
        Vec3 end = Vec3.atBottomCenterOf(target);
        double distance = distanceTo(end);
        // In a hole, it first has to sink down to the grass.
        if (distance <= MowerNavigation.TOLERANCE && getY() - end.y < 1) {
            return Drive.ARRIVED;
        }
        Path path = getNavigation().getPath();
        boolean isLastPart = path == null || path.isDone();
        if (isStuck() || isLastPart && distance > 1) {
            return Drive.LOST;
        }
        steerTo(isLastPart ? end : path.getNextEntityPos(this));
        return Drive.ON_THE_WAY;
    }

    /** The item keeps the plants as well. */
    @Override
    protected ItemStack asItem() {
        ItemStack stack = super.asItem();
        if (!plants.equals(MowerPlants.DEFAULT)) {
            stack.set(ModDataComponents.MOWER_PLANTS.get(), plants);
        }
        return stack;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        applyImplicitComponentIfPresent(components, ModDataComponents.MOWER_PLANTS.get());
    }

    @Override
    protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
        if (type == ModDataComponents.MOWER_PLANTS.get()) {
            plants = castComponentValue(ModDataComponents.MOWER_PLANTS.get(), value);
            return true;
        }
        return super.applyImplicitComponent(type, value);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("step", step);
        output.store("plants", MowerPlants.CODEC, plants);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        step = input.getIntOr("step", 0);
        plants = input.read("plants", MowerPlants.CODEC).orElse(MowerPlants.DEFAULT);
    }
}
