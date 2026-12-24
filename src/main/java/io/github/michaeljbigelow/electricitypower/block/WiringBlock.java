package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A block that carries power between its ends, in both directions. Only the {@link BoosterBlock} has a direction.
 *
 * <p>The three subclasses decide on which sides the ends are, and how that follows from the way the block is placed. What the
 * block looks like is independent of that: {@link Form} makes the difference between a thin wire, a full block and a copy of a vanilla block.
 */
public abstract class WiringBlock extends FacadeBlock {
    /**
     * What a wiring block looks like.
     *
     * @param isFullBlock whether the wire is inside of a full block
     * @param original the vanilla block that this one is a copy of, if it is one
     */
    public record Form(boolean isFullBlock, @Nullable BlockState original) {
        /** Only the wire itself. */
        public static final Form WIRE = new Form(false, null);
        /** A full block with the wire inside. */
        public static final Form FULL_BLOCK = new Form(true, null);

        /** A full block that looks like the given vanilla block, with the wire inside. */
        public static Form copyOf(BlockState original) {
            return new Form(true, original);
        }
    }

    private final Form form;

    protected WiringBlock(Form form, Properties properties) {
        super(form.original(), properties);
        this.form = form;
    }

    public Form form() {
        return form;
    }

    /** The sides that power gets in and out. */
    @Override
    public abstract NodeDescriptor describeNode(BlockState state);

    /** A thin wire is as wide as its sides need, so there is no face that could be changed. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return form.isFullBlock() ? FaceSetting.ANY : FaceSetting.LOCKED;
    }

    /**
     * One end is at a block that it can connect to, if there is one next to it. Otherwise that end faces the player, so that
     * the line goes on in the direction they look.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction connected = findConnectedSide(context);
        return connected != null
                ? placedWithEnd(connected, true, context)
                : placedWithEnd(context.getNearestLookingDirection().getOpposite(), false, context);
    }

    /**
     * The state of a newly placed block.
     *
     * @param end one of its ends; if the block has a direction, power gets in there
     * @param isConnected whether the end is at a block that it connects to
     */
    protected abstract BlockState placedWithEnd(Direction end, boolean isConnected, BlockPlaceContext context);

    /** The block that the player clicked comes first, and then the sides that face them most. */
    private @Nullable Direction findConnectedSide(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!context.replacingClickedOnBlock()) {
            Direction clicked = context.getClickedFace().getOpposite();
            if (connectsTo(level, pos, clicked)) {
                return clicked;
            }
        }
        for (Direction looking : lookingDirections(context)) {
            if (connectsTo(level, pos, looking.getOpposite())) {
                return looking.getOpposite();
            }
        }
        return null;
    }

    /** All directions, the one that the player looks at most first. */
    protected static Direction[] lookingDirections(BlockPlaceContext context) {
        Player player = context.getPlayer();
        // Not the directions of the context: they put the clicked block first, no matter where the player looks.
        return player != null ? Direction.orderedByNearest(player) : context.getNearestLookingDirections();
    }

    /** Whether a new block at a position puts an end at the given side, because of the block that is next to it there. */
    protected boolean connectsTo(Level level, BlockPos pos, Direction side) {
        return canGivePower(level, pos, side) || canTakePower(level, pos, side);
    }

    /** Whether a block is a wire of any kind, or a wired copy of a vanilla block. Some blocks only connect to these. */
    protected static boolean isWire(BlockState state) {
        return state.getBlock() instanceof WiringBlock || state.is(ModBlockTags.WIRED_BLOCKS);
    }

    /** Whether the block next to the given side has an output there. It does not matter if it has power right now. */
    protected static boolean canGivePower(Level level, BlockPos pos, Direction side) {
        NodeDescriptor neighbor = PowerNode.at(level, pos.relative(side));
        return neighbor != null && (neighbor.outputs() & Faces.mask(side.getOpposite())) != 0;
    }

    /** Whether the block next to the given side has an input there. */
    protected static boolean canTakePower(Level level, BlockPos pos, Direction side) {
        NodeDescriptor neighbor = PowerNode.at(level, pos.relative(side));
        return neighbor != null && neighbor.accepts(Faces.face(side.getOpposite()));
    }

    /** Moves the ends to other sides. Opposite sides must stay opposite. */
    protected abstract BlockState moveSides(BlockState state, UnaryOperator<Direction> move);

    /** Turns by 90 degrees, clockwise for somebody who looks at the given side. */
    protected static UnaryOperator<Direction> turnAround(Direction side) {
        Direction.Axis axis = side.getAxis();
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? direction -> direction.getClockWise(axis) : direction -> direction.getCounterClockWise(axis);
    }

    /**
     * What a click with the Wrench does: it turns the block around the clicked side, clockwise or, while sneaking, the other
     * way. Around its own ends, a straight wire would stay the same, so it is turned to another side instead.
     *
     * @param wiring what a player has changed about the block with the Config Tool, which is turned as well
     * @return where each side goes, or null if the block connects to the same sides no matter how it is turned
     */
    public @Nullable UnaryOperator<Direction> wrenchMove(BlockState state, FaceWiring wiring, Direction side, boolean isSneaking) {
        NodeDescriptor before = describeNode(state, wiring);
        // Clockwise around one side is counterclockwise around the opposite one.
        for (Direction around : List.of(isSneaking ? side.getOpposite() : side,
                side.getAxis().isVertical() ? Direction.NORTH : Direction.UP)) {
            UnaryOperator<Direction> turn = turnAround(around);
            if (!describeNode(moveSides(state, turn), FaceWirings.moved(wiring, turn)).equals(before)) {
                return turn;
            }
        }
        return null;
    }

    /** The state after {@link #wrenchMove}, for a block that no player has changed with the Config Tool. */
    public final BlockState wrenched(BlockState state, Direction side, boolean isSneaking) {
        UnaryOperator<Direction> move = wrenchMove(state, FaceWiring.DEFAULT, side, isSneaking);
        return move == null ? state : moveSides(state, move);
    }

    /** Turns a placed block and everything that a player has changed about it with the Config Tool. */
    public final BlockState wrench(ServerLevel level, BlockPos pos, BlockState state, UnaryOperator<Direction> move) {
        BlockState changed = moveSides(state, move);
        FaceWiring wiring = FaceWirings.at(level, pos);
        // First of all, so that the blocks next to this one never see one without the other.
        FaceWirings.store(level, pos, FaceWirings.moved(wiring, move));
        level.setBlockAndUpdate(pos, changed);
        if (!wiring.isDefault()) {
            FaceWirings.changed(level, pos);
        }
        return changed;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moveSides(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moveSides(state, mirror::mirror);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!form.isFullBlock()) {
            NodeDescriptor node = describeNode(state);
            return WireShapes.get(node.inputs() | node.outputs());
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return form.isFullBlock() && super.isPathfindable(state, type);
    }
}
