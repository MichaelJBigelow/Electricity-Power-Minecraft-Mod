package io.github.michaeljbigelow.electricitypower.wiring;

import io.github.michaeljbigelow.electricitypower.ServerConfig;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.power.Appliance;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * The line of wires that the Wire Tool builds between two sides that a player has picked.
 *
 * <p>The server builds what this says, and the client draws it before. Both work it out by themselves, so it must depend on
 * nothing that only the server knows, such as where power is right now.
 *
 * @param pieces all wires, from the first side to the second one; empty if there is no way
 * @param problem why the line cannot be built, or null if it can
 * @param available how many wires the player has
 */
public record WirePlan(List<Piece> pieces, @Nullable Problem problem, int available) {
    public static final String READY_KEY = "item.electricitypower.wire_tool.ready";
    public static final String READY_CREATIVE_KEY = "item.electricitypower.wire_tool.ready_creative";

    /** One wire of the line. */
    public record Piece(BlockPos pos, BlockState state) {
    }

    /** Why a line cannot be built. */
    public enum Problem {
        /** The block has to do with power, but not on this side. */
        NO_CONNECTION,
        NO_ROOM,
        SAME_SIDE,
        TOO_FAR,
        NO_WAY,
        NOT_ALLOWED,
        /** A player or an animal stands there. */
        OBSTRUCTED,
        NOT_ENOUGH_WIRES;

        public String key() {
            return "item.electricitypower.wire_tool." + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What is known about one end of the line.
     *
     * @param pos where the wire goes
     * @param clicked the side of the wire that touches the picked block
     * @param sides the sides of the wire with a block that it can connect to
     * @param isFixed whether the picked block takes part in the network, so that the wire has to connect to it
     */
    private record End(BlockPos pos, Direction clicked, Set<Direction> sides, boolean isFixed) {
        static End of(Level level, WireEnd picked) {
            BlockPos pos = picked.wirePos();
            Direction clicked = picked.side().getOpposite();
            boolean isFixed = level.getBlockState(picked.block().pos()).getBlock() instanceof PowerNode;
            // If the player has picked the ground or a wall, the wire connects to what is next to it.
            Set<Direction> sides = isFixed ? EnumSet.of(clicked) : EnumSet.allOf(Direction.class);
            sides.removeIf(side -> !isConnection(level, pos.relative(side), side.getOpposite()));
            return new End(pos, clicked, sides, isFixed);
        }
    }

    /** Whether power can get in or out at a side of a block. */
    private static boolean isConnection(Level level, BlockPos pos, Direction side) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        NodeDescriptor node = PowerNode.at(level, pos);
        return node != null && ((node.inputs() | node.outputs()) & Faces.mask(side)) != 0;
    }

    /** One of the sides, but not the given one, or null if there is none. */
    private static @Nullable Direction choose(Set<Direction> sides, @Nullable Direction except) {
        return sides.stream().filter(side -> side != except).findFirst().orElse(null);
    }

    /** Why a line can neither start nor end at the given side, or null if it can. */
    public static @Nullable Problem check(Level level, WireEnd picked) {
        BlockState state = level.getBlockState(picked.block().pos());
        End end = End.of(level, picked);
        if (end.isFixed ? end.sides.isEmpty() : state.getBlock() instanceof Appliance) {
            return Problem.NO_CONNECTION;
        }
        return WireRoute.hasRoom(level, end.pos) ? null : Problem.NO_ROOM;
    }

    /** Plans a line between two sides. */
    public static WirePlan create(Level level, Player player, WireEnd first, WireEnd second) {
        int available = count(player.getInventory());
        if (first.equals(second)) {
            return new WirePlan(List.of(), Problem.SAME_SIDE, available);
        }
        int range = ServerConfig.MAX_WIRE_RANGE.get();
        int maxLength = range == 0 ? WireRoute.MAX_LENGTH : Math.min(range, WireRoute.MAX_LENGTH);
        // The player can be far away from the first block by now. Looking at it would load its chunk, so this comes before.
        if (first.wirePos().distManhattan(second.wirePos()) + 1 > maxLength || !level.isLoaded(first.block().pos())) {
            return new WirePlan(List.of(), Problem.TOO_FAR, available);
        }
        Problem problem = check(level, first);
        if (problem == null) {
            problem = check(level, second);
        }
        if (problem != null) {
            return new WirePlan(List.of(), problem, available);
        }

        End start = End.of(level, first);
        End finish = End.of(level, second);
        List<Piece> pieces = start.pos.equals(finish.pos)
                ? List.of(singlePiece(start, finish)) : line(level, start, finish, maxLength);
        return new WirePlan(pieces, findProblem(level, player, pieces, available), available);
    }

    /** One wire between two blocks. If they do not decide where its ends are, the sides that were clicked do. */
    private static Piece singlePiece(End start, End finish) {
        // A block that was picked comes first. The same switch, for example, can be next to both ends.
        Direction first = start.isFixed ? start.clicked : choose(start.sides, finish.isFixed ? finish.clicked : null);
        Direction second = finish.isFixed ? finish.clicked : choose(finish.sides, first);
        if (first == null) {
            first = start.clicked != second ? start.clicked : second.getOpposite();
        }
        if (second == null) {
            second = finish.clicked != first ? finish.clicked : first.getOpposite();
        }
        return piece(start.pos, first, second);
    }

    private static List<Piece> line(Level level, End start, End finish, int maxLength) {
        Direction first = choose(start.sides, null);
        Direction last = choose(finish.sides, null);
        List<BlockPos> way = WireRoute.find(level, start.pos, first == null ? null : first.getOpposite(), finish.pos, last, maxLength);
        if (way == null) {
            return List.of();
        }
        List<Piece> pieces = new ArrayList<>();
        Direction back = first;
        for (int i = 0; i < way.size(); i++) {
            BlockPos pos = way.get(i);
            Direction ahead = i + 1 < way.size() ? directionTo(pos, way.get(i + 1)) : last;
            // Where nothing connects, the line goes straight on.
            if (back == null) {
                back = ahead.getOpposite();
            }
            if (ahead == null) {
                ahead = back.getOpposite();
            }
            pieces.add(piece(pos, back, ahead));
            back = ahead.getOpposite();
        }
        return List.copyOf(pieces);
    }

    private static Direction directionTo(BlockPos from, BlockPos to) {
        for (Direction direction : Direction.values()) {
            if (from.relative(direction).equals(to)) {
                return direction;
            }
        }
        throw new IllegalArgumentException(from + " is not next to " + to);
    }

    private static Piece piece(BlockPos pos, Direction first, Direction second) {
        return new Piece(pos, first == second.getOpposite()
                ? ModBlocks.WIRE.get().defaultBlockState().setValue(StraightWiringBlock.FACING, second)
                : ModBlocks.WIRE_CORNER.get().defaultBlockState().setValue(CornerWiringBlock.BEND, WireBend.of(first, second)));
    }

    private static @Nullable Problem findProblem(Level level, Player player, List<Piece> pieces, int available) {
        if (pieces.isEmpty()) {
            return Problem.NO_WAY;
        }
        for (Piece piece : pieces) {
            if (!level.mayInteract(player, piece.pos)) {
                return Problem.NOT_ALLOWED;
            }
        }
        for (Piece piece : pieces) {
            if (!level.isUnobstructed(piece.state, piece.pos, CollisionContext.placementContext(player))) {
                return Problem.OBSTRUCTED;
            }
        }
        return player.hasInfiniteMaterials() || available >= pieces.size() ? null : Problem.NOT_ENOUGH_WIRES;
    }

    /** Wires and Corner Wires can be crafted into each other, so the tool uses either one for both. */
    private static boolean isWire(ItemStack stack) {
        return stack.is(ModItems.WIRE.get()) || stack.is(ModItems.WIRE_CORNER.get());
    }

    private static int count(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            count += isWire(stack) ? stack.getCount() : 0;
        }
        return count;
    }

    /** Takes the wires of this line out of an inventory, if possible those that look like the pieces. */
    public void takeWires(Inventory inventory) {
        int corners = (int) pieces.stream().filter(piece -> piece.state.is(ModBlocks.WIRE_CORNER.get())).count();
        int straight = pieces.size() - corners;
        int missing = take(inventory, new ItemStack(ModItems.WIRE.get()), straight)
                + take(inventory, new ItemStack(ModItems.WIRE_CORNER.get()), corners);
        missing = take(inventory, new ItemStack(ModItems.WIRE.get()), missing);
        take(inventory, new ItemStack(ModItems.WIRE_CORNER.get()), missing);
        inventory.setChanged();
    }

    /** Returns how many are still missing. */
    private static int take(Inventory inventory, ItemStack wire, int count) {
        for (int slot = 0; slot < inventory.getContainerSize() && count > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(wire.getItem())) {
                int taken = Math.min(count, stack.getCount());
                stack.shrink(taken);
                count -= taken;
            }
        }
        return count;
    }

    /** What the player sees above the hotbar. */
    public Component describe(Player player) {
        if (problem == Problem.NOT_ENOUGH_WIRES) {
            return Component.translatable(problem.key(), pieces.size(), available);
        }
        if (problem != null) {
            return Component.translatable(problem.key());
        }
        return player.hasInfiniteMaterials()
                ? Component.translatable(READY_CREATIVE_KEY, pieces.size())
                : Component.translatable(READY_KEY, pieces.size(), available);
    }
}
