package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A block of the power network that can have a facade: it then looks like a vanilla block and lets light through in the same
 * way. What it does in the network is up to the subclasses.
 */
public abstract class FacadeBlock extends PowerNodeBlock {
    private final @Nullable BlockState original;

    /** @param original the vanilla block that this one is a copy of, or null if it has a look of its own */
    protected FacadeBlock(@Nullable BlockState original, Properties properties) {
        super(properties);
        this.original = original;
    }

    /** The vanilla block that this one is a copy of, or null if it has a look of its own. */
    public final @Nullable BlockState original() {
        return original;
    }

    /** The name of a copy contains the name of the original, so it does not need a translation of its own. */
    @Override
    public MutableComponent getName() {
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
        return original == null ? super.getLightDampening(state) : original.getLightDampening();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return original == null ? super.propagatesSkylightDown(state) : original.propagatesSkylightDown();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return original == null ? super.getShadeBrightness(state, level, pos) : original.getShadeBrightness(level, pos);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return original == null
                ? super.getVisualShape(state, level, pos, context) : original.getVisualShape(level, pos, context);
    }

    /** Whether the face between this block and its neighbour is left out, as it is between two blocks of glass. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
        return original == null
                ? super.skipRendering(state, neighborState, direction)
                : original.skipRendering(originalOf(neighborState), direction);
    }

    /** The same for the face of a vanilla block that touches this one. */
    @Override
    public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction dir) {
        return original == null
                ? super.hidesNeighborFace(level, pos, state, neighborState, dir)
                : neighborState.skipRendering(original, dir.getOpposite());
    }

    /** Whether water behind this block looks still, as it does behind glass. */
    @Override
    public boolean shouldDisplayFluidOverlay(BlockState state, BlockAndLightGetter level, BlockPos pos, FluidState fluidState) {
        return original == null
                ? super.shouldDisplayFluidOverlay(state, level, pos, fluidState)
                : original.shouldDisplayFluidOverlay(level, pos, fluidState);
    }

    private static BlockState originalOf(BlockState state) {
        return state.getBlock() instanceof FacadeBlock block && block.original != null ? block.original : state;
    }
}
