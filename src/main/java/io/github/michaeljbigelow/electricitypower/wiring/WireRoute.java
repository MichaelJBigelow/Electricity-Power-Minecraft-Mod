package io.github.michaeljbigelow.electricitypower.wiring;

import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Finds the way for a line of wires: the shortest one, and among those the one with the fewest corners that stays close to
 * walls and floors.
 *
 * <p>The same blocks always give the same way, so the preview on the client is what the server builds.
 */
final class WireRoute {
    /** The most wires that a line can have. */
    static final int MAX_LENGTH = 64;
    /** Keeps a search through a maze from slowing down the game. */
    private static final int MAX_STEPS = 20_000;

    // A longer way costs more than any number of corners, and a corner more than a few wires in mid-air.
    private static final int WIRE_COST = 1024;
    private static final int CORNER_COST = 8;
    private static final int MID_AIR_COST = 1;

    private static final Direction[] DIRECTIONS = Direction.values();

    /** A wire of a possible way, and the direction in which the line gets there. */
    private record Step(BlockPos pos, @Nullable Direction direction, int length, int cost, int estimate, int order,
            @Nullable Step previous) {
    }

    /**
     * Spreads out from the end of the line at the same time as the search from the start, and notices if it cannot get there.
     * If the end is walled in, that only takes a few steps, while the search would look everywhere around the wall.
     */
    private final class Flood {
        private record Place(BlockPos pos, int length) {
        }

        /** The closest places come first, so each one is found with its shortest length. */
        private final Queue<Place> open = new ArrayDeque<>();
        private final IntOpenHashSet found = new IntOpenHashSet();
        private boolean hasArrived;

        Flood() {
            open.add(new Place(to, 1));
            found.add(key(to, null));
        }

        /** Goes on from one more place. Returns false if there is no way to the start. */
        boolean spread() {
            if (hasArrived) {
                return true;
            }
            Place place = open.poll();
            if (place == null) {
                return false;
            }
            int length = place.length + 1;
            for (Direction direction : DIRECTIONS) {
                BlockPos next = place.pos.relative(direction);
                if (next.equals(from)) {
                    hasArrived = true;
                    return true;
                }
                if (length + next.distManhattan(from) <= maxLength && found.add(key(next, null)) && hasRoom(level, next)) {
                    open.add(new Place(next, length));
                }
            }
            return true;
        }
    }

    private final Level level;
    private final BlockPos from;
    private final BlockPos to;
    private final @Nullable Direction arrival;
    private final int maxLength;
    private final Int2BooleanOpenHashMap midAir = new Int2BooleanOpenHashMap();

    private WireRoute(Level level, BlockPos from, BlockPos to, @Nullable Direction arrival, int maxLength) {
        this.level = level;
        this.from = from;
        this.to = to;
        this.arrival = arrival;
        this.maxLength = maxLength;
    }

    /**
     * Returns the positions of all wires, or null if there is no way.
     *
     * @param departure the direction in which the line gets into the first wire, or null if it does not matter
     * @param arrival the direction in which the line leaves the last wire, or null if it does not matter
     * @param maxLength the most wires, up to {@link #MAX_LENGTH}
     */
    static @Nullable List<BlockPos> find(Level level, BlockPos from, @Nullable Direction departure, BlockPos to,
            @Nullable Direction arrival, int maxLength) {
        return new WireRoute(level, from, to, arrival, maxLength).search(departure);
    }

    /** Whether a wire can be placed there. Never loads a chunk. */
    static boolean hasRoom(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos).canBeReplaced();
    }

    private @Nullable List<BlockPos> search(@Nullable Direction departure) {
        PriorityQueue<Step> open = new PriorityQueue<>(Comparator.comparingInt(Step::estimate)
                .thenComparing(Comparator.comparingInt(Step::length).reversed()).thenComparingInt(Step::order));
        Int2IntOpenHashMap costs = new Int2IntOpenHashMap();
        costs.defaultReturnValue(Integer.MAX_VALUE);
        Flood flood = new Flood();
        int order = 0;
        open.add(new Step(from, departure, 1, 0, 0, order++, null));
        for (int i = 0; i < MAX_STEPS && !open.isEmpty() && flood.spread(); i++) {
            Step step = open.remove();
            if (step.pos.equals(to)) {
                return positions(step);
            }
            if (step.cost > costs.get(key(step.pos, step.direction))) {
                continue;
            }
            for (Direction direction : DIRECTIONS) {
                BlockPos next = step.pos.relative(direction);
                int length = step.length + 1;
                if (length + next.distManhattan(to) > maxLength || !hasRoom(level, next)) {
                    continue;
                }
                int cost = step.cost + WIRE_COST + (isMidAir(next) ? MID_AIR_COST : 0);
                if (step.direction != null && step.direction != direction) {
                    cost += CORNER_COST;
                }
                if (next.equals(to) && arrival != null && arrival != direction) {
                    cost += CORNER_COST;
                }
                int key = key(next, direction);
                if (cost < costs.get(key)) {
                    costs.put(key, cost);
                    open.add(new Step(next, direction, length, cost, cost + estimate(next, direction), order++, step));
                }
            }
        }
        return null;
    }

    /** What the rest of the way costs at least. */
    private int estimate(BlockPos pos, Direction direction) {
        int corners = 0;
        for (Direction.Axis axis : Direction.Axis.VALUES) {
            int distance = to.get(axis) - pos.get(axis);
            boolean isAhead = direction.getAxis() == axis && distance * direction.getAxisDirection().getStep() > 0;
            if (distance != 0 && !isAhead) {
                corners++;
            }
        }
        return pos.distManhattan(to) * WIRE_COST + corners * CORNER_COST;
    }

    private boolean isMidAir(BlockPos pos) {
        return midAir.computeIfAbsent(key(pos, null), key -> {
            for (Direction direction : DIRECTIONS) {
                BlockPos neighbor = pos.relative(direction);
                if (level.isLoaded(neighbor)
                        && level.getBlockState(neighbor).isFaceSturdy(level, neighbor, direction.getOpposite())) {
                    return false;
                }
            }
            return true;
        });
    }

    /** A number for a position, which is never further away than {@link #MAX_LENGTH}, and a direction. */
    private int key(BlockPos pos, @Nullable Direction direction) {
        int x = pos.getX() - from.getX() + MAX_LENGTH;
        int y = pos.getY() - from.getY() + MAX_LENGTH;
        int z = pos.getZ() - from.getZ() + MAX_LENGTH;
        return ((x << 8 | y) << 8 | z) << 3 | (direction == null ? DIRECTIONS.length : direction.ordinal());
    }

    private static List<BlockPos> positions(Step last) {
        List<BlockPos> positions = new ArrayList<>();
        for (Step step = last; step != null; step = step.previous) {
            positions.add(step.pos);
        }
        Collections.reverse(positions);
        return positions;
    }
}
