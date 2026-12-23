package io.github.michaeljbigelow.electricitypower.robot;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Where a {@link RoboticVacuum} can drive: on every floor with a roof above it, up to {@value #RANGE} blocks from the place where
 * it was put down. It gets up and down slabs and stairs, but not onto the furniture, and through every door that a hand can open.
 *
 * <p>A place is the block that has the bottom of the robot in it. That is the one above a full block, or the carpet, slab or
 * Charging Station itself.
 */
final class HouseMap {
    /** How far the robot goes from the place where it was put down, in every direction. */
    static final int RANGE = 20;

    /** A carpet is a floor, and so is everything else that is not higher than this and covers the whole block. */
    private static final double THIN = 0.2;
    /** Soul sand, for example, is a little lower than a full block. */
    private static final double NEARLY_FULL = 0.87;
    /** The robot gets up a slab, but not up a whole block. */
    static final double STEP_HEIGHT = 0.6;
    private static final double TINY = 1.0E-3;

    private final Robot robot;
    private final Level level;
    private final BlockPos home;

    HouseMap(Robot robot, BlockPos home) {
        this.robot = robot;
        this.level = robot.level();
        this.home = home;
    }

    /** The place where the robot is. On its way up or down some stairs, it is the one below or above it. */
    static BlockPos placeOf(Robot robot) {
        BlockPos pos = BlockPos.containing(robot.getX(), robot.getY() + 0.01, robot.getZ());
        for (BlockPos place : new BlockPos[] {pos, pos.above(), pos.below()}) {
            if (!Double.isNaN(floor(robot.level(), place))) {
                return place;
            }
        }
        return pos;
    }

    /** Whether there is something solid above, no matter how high. Glass counts, but a tree does not. */
    static boolean hasRoof(Level level, BlockPos place) {
        // The height maps of the game do not know the blocks of mods, so this one only says where to stop.
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, place.getX(), place.getZ());
        BlockPos.MutableBlockPos pos = place.mutable();
        for (int y = place.getY() + 1; y < top; y++) {
            BlockState state = level.getBlockState(pos.setY(y));
            // The upper half of a door is no roof.
            if (!(state.getBlock() instanceof DoorBlock) && !state.is(BlockTags.LEAVES)
                    && !state.getCollisionShape(level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static boolean isClosedDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock door && !door.isOpen(state);
    }

    /**
     * Finds the way to the closest place that is a goal.
     *
     * @param ahead the direction to try first, so that the robot drives in straight lines
     * @param blocked places where the robot got stuck
     * @return the places on the way without the start and with the goal, or null if there is no way
     */
    @Nullable List<BlockPos> findWay(BlockPos start, Direction ahead, Set<BlockPos> blocked, Predicate<BlockPos> isGoal) {
        List<Direction> directions = List.of(ahead, ahead.getClockWise(), ahead.getCounterClockWise(), ahead.getOpposite());
        Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
        cameFrom.put(start, start);
        Queue<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        while (!open.isEmpty()) {
            BlockPos place = open.remove();
            for (Direction direction : directions) {
                BlockPos next = neighbor(place, direction);
                if (next == null || cameFrom.containsKey(next) || blocked.contains(next)) {
                    continue;
                }
                // A closed door is only on the way to somewhere. So the robot does not open the one that leads out of the house.
                boolean reached = !isClosedDoor(level.getBlockState(next)) && isGoal.test(next);
                if (!reached && Robot.isStation(level, next)) {
                    continue;
                }
                cameFrom.put(next, place);
                if (reached) {
                    return wayTo(next, start, cameFrom);
                }
                open.add(next);
            }
        }
        return null;
    }

    private static List<BlockPos> wayTo(BlockPos goal, BlockPos start, Map<BlockPos, BlockPos> cameFrom) {
        LinkedList<BlockPos> way = new LinkedList<>();
        for (BlockPos place = goal; !place.equals(start); place = cameFrom.get(place)) {
            way.addFirst(place);
        }
        return way;
    }

    /** The place next to this one that the robot can drive to, on the same floor or on a step up or down. */
    private @Nullable BlockPos neighbor(BlockPos place, Direction direction) {
        for (int up : new int[] {0, 1, -1}) {
            BlockPos next = place.relative(direction).above(up);
            if (isInRange(next) && level.isLoaded(next) && hasRoof(level, next) && canDrive(place, next, direction)) {
                return next;
            }
        }
        return null;
    }

    private boolean isInRange(BlockPos place) {
        return Math.abs(place.getX() - home.getX()) <= RANGE && Math.abs(place.getY() - home.getY()) <= RANGE
                && Math.abs(place.getZ() - home.getZ()) <= RANGE;
    }

    private boolean canDrive(BlockPos from, BlockPos to, Direction direction) {
        double toFloor = floor(level, to);
        if (Double.isNaN(toFloor)) {
            return false;
        }
        double fromFloor = floor(level, from);
        if (Double.isNaN(fromFloor)) {
            fromFloor = robot.getY();
        }
        double height = toFloor - fromFloor;
        if (Math.abs(height) > STEP_HEIGHT + TINY && !(Math.abs(height) <= 1 + TINY
                && (height > 0 ? isStairs(to, direction) : isStairs(from, direction.getOpposite())))) {
            return false;
        }
        // A closed door will be open when the robot gets there.
        return isClosedDoor(level.getBlockState(from)) || isClosedDoor(level.getBlockState(to))
                || isFree(from, to, Math.max(fromFloor, toFloor));
    }

    /** Whether there are stairs below a place that lead up to it in this direction. */
    private boolean isStairs(BlockPos place, Direction up) {
        BlockState state = level.getBlockState(place.below());
        return state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM
                && state.getValue(StairBlock.FACING) == up;
    }

    /** Whether nothing is in the way from the middle of one place to the middle of the next one. */
    private boolean isFree(BlockPos from, BlockPos to, double floor) {
        AABB way = robot.getDimensions(robot.getPose()).makeBoundingBox(middle(from, floor))
                .minmax(robot.getDimensions(robot.getPose()).makeBoundingBox(middle(to, floor)));
        return !level.getBlockCollisions(robot, way.deflate(TINY)).iterator().hasNext();
    }

    private static Vec3 middle(BlockPos place, double floor) {
        return new Vec3(place.getX() + 0.5, floor, place.getZ() + 0.5);
    }

    /** How high the floor of a place is, or NaN if the robot cannot stand there. */
    private static double floor(Level level, BlockPos place) {
        BlockState state = level.getBlockState(place);
        BlockState below = level.getBlockState(place.below());
        if (!state.getFluidState().isEmpty() || WalkNodeEvaluator.isBurningBlock(state) || WalkNodeEvaluator.isBurningBlock(below)) {
            return Double.NaN;
        }
        if (state.getBlock() instanceof DoorBlock door) {
            boolean canPass = door.isOpen(state) || door.type().canOpenByHand();
            return canPass && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? floorOn(level, place, below) : Double.NaN;
        }
        VoxelShape shape = state.getCollisionShape(level, place);
        if (shape.isEmpty()) {
            return floorOn(level, place, below);
        }
        double top = shape.max(Direction.Axis.Y);
        boolean isFloor = top <= THIN || top >= NEARLY_FULL && top < 1 || state.getBlock() instanceof SlabBlock && top < 1
                || Robot.isStation(level, place);
        return isFloor && coversBlock(shape) ? place.getY() + top : Double.NaN;
    }

    /** A floor out of full blocks. */
    private static double floorOn(Level level, BlockPos place, BlockState below) {
        VoxelShape shape = below.getCollisionShape(level, place.below());
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) == 1 ? place.getY() : Double.NaN;
    }

    private static boolean coversBlock(VoxelShape shape) {
        return shape.min(Direction.Axis.X) <= 0 && shape.max(Direction.Axis.X) >= 1
                && shape.min(Direction.Axis.Z) <= 0 && shape.max(Direction.Axis.Z) >= 1;
    }
}
