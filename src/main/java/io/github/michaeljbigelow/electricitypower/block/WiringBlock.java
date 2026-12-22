package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block that carries power from one input side to its output sides.
 *
 * <p>The three subclasses decide which sides these are, and how that follows from the way the block is placed. What the
 * block looks like is independent of that: {@link Form} makes the difference between a thin wire and a full block.
 */
public abstract class WiringBlock extends PowerNodeBlock {
    /** The shape of a wiring block. */
    public enum Form {
        /** Only the wire itself. */
        WIRE,
        /** A full block with the wire inside. */
        FULL_BLOCK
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

    /** The input faces the player: power flows the way they look. */
    protected static Direction inputWhenPlaced(BlockPlaceContext context) {
        return context.getNearestLookingDirection().getOpposite();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (form == Form.WIRE) {
            NodeDescriptor node = describeNode(state);
            return WireShapes.get(node.inputs() | node.outputs());
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return form != Form.WIRE && super.isPathfindable(state, type);
    }
}
