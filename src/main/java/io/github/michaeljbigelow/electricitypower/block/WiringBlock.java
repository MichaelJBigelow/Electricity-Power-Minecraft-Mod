package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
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
public abstract class WiringBlock extends PowerNodeBlock {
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
        super(properties);
        this.form = form;
    }

    public Form form() {
        return form;
    }

    /** The sides that power gets in and out. */
    @Override
    public abstract NodeDescriptor describeNode(BlockState state);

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

    /** Whether the block next to the given side has an output there. It does not matter if it has power right now. */
    protected static boolean canGivePower(Level level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof PowerNode node
                && (node.describeNode(neighbor).outputs() & Faces.mask(side.getOpposite())) != 0;
    }

    /** Whether the block next to the given side has an input there. */
    protected static boolean canTakePower(Level level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof PowerNode node
                && node.describeNode(neighbor).accepts(Faces.face(side.getOpposite()));
    }

    /** Moves the ends to other sides. Opposite sides must stay opposite. */
    protected abstract BlockState moveSides(BlockState state, UnaryOperator<Direction> move);

    /** Turns the block by 90 degrees, clockwise for somebody who looks at the given side. */
    protected final BlockState turned(BlockState state, Direction side) {
        Direction.Axis axis = side.getAxis();
        return moveSides(state, side.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? direction -> direction.getClockWise(axis) : direction -> direction.getCounterClockWise(axis));
    }

    /**
     * What a click with the Wrench does: it turns the block around the clicked side, clockwise or, while sneaking, the other
     * way. Around its own ends, a straight wire would stay the same, so it is turned to another side instead.
     *
     * @return the same state if the block connects to the same sides no matter how it is turned
     */
    public BlockState wrenched(BlockState state, Direction side, boolean isSneaking) {
        // Clockwise around one side is counterclockwise around the opposite one.
        BlockState turned = turned(state, isSneaking ? side.getOpposite() : side);
        if (describeNode(turned).equals(describeNode(state))) {
            turned = turned(state, side.getAxis().isVertical() ? Direction.NORTH : Direction.UP);
        }
        return describeNode(turned).equals(describeNode(state)) ? state : turned;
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

    /** The name of a copy contains the name of the original, so it does not need a translation of its own. */
    @Override
    public MutableComponent getName() {
        BlockState original = form.original();
        return original == null
                ? super.getName() : Component.translatable(getDescriptionId(), original.getBlock().getName());
    }

    /** Some vanilla blocks change at random, for example copper. Copies do not, and the property is only there for that. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return false;
    }

    // The way that light passes through a block and which of its faces are drawn is not part of the block's properties.
    // Glass, for example, is different here.

    @Override
    protected int getLightDampening(BlockState state) {
        BlockState original = form.original();
        return original == null ? super.getLightDampening(state) : original.getLightDampening();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        BlockState original = form.original();
        return original == null ? super.propagatesSkylightDown(state) : original.propagatesSkylightDown();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState original = form.original();
        return original == null ? super.getShadeBrightness(state, level, pos) : original.getShadeBrightness(level, pos);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockState original = form.original();
        return original == null
                ? super.getVisualShape(state, level, pos, context) : original.getVisualShape(level, pos, context);
    }

    /** Whether the face between this block and its neighbour is left out, as it is between two blocks of glass. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
        BlockState original = form.original();
        return original == null
                ? super.skipRendering(state, neighborState, direction)
                : original.skipRendering(originalOf(neighborState), direction);
    }

    /** The same for the face of a vanilla block that touches this one. */
    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir) {
        BlockState original = form.original();
        return original == null
                ? super.hidesNeighborFace(level, pos, state, neighborState, dir)
                : neighborState.skipRendering(original, dir.getOpposite());
    }

    /** Whether water behind this block looks still, as it does behind glass. */
    @Override
    public boolean shouldDisplayFluidOverlay(BlockState state, BlockAndLightGetter level, BlockPos pos, FluidState fluidState) {
        BlockState original = form.original();
        return original == null
                ? super.shouldDisplayFluidOverlay(state, level, pos, fluidState)
                : original.shouldDisplayFluidOverlay(level, pos, fluidState);
    }

    private static BlockState originalOf(BlockState state) {
        return state.getBlock() instanceof WiringBlock block && block.form.original() != null ? block.form.original() : state;
    }
}
