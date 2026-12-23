package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Makes the crop directly below it grow twice as fast while an outlet supplies it. It shines weakly, and only downwards.
 * If the power is dimmed, it helps the crop less in the same proportion.
 *
 * <p>Crops grow when the game picks them for a random tick. The game picks every block equally often, so a UV light gets as
 * many random ticks as the crop. At full power, it passes all of them on, no matter how fast the game rule makes them.
 */
public class UvLightBlock extends LampBlock {
    /** A quarter of a torch, which has 14. */
    public static final int LIGHT = 4;

    /** The housing. It is only open at the bottom, so the light cannot get out anywhere else. */
    private static final VoxelShape HOUSING =
            Shapes.join(Shapes.block(), Block.box(1, 0, 1, 15, 2, 15), BooleanOp.ONLY_FIRST);

    public UvLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return HOUSING;
    }

    /** Without this, the light would go through the housing. */
    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.uvLightLoad();
    }

    /** The tubes are at the bottom, so there is no plug. */
    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side != Direction.DOWN;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LIT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(PowerLevel.STEPS) >= state.getValue(POWER)) {
            return;
        }
        BlockPos cropPos = pos.below();
        BlockState crop = level.getBlockState(cropPos);
        if (crop.is(BlockTags.CROPS) && crop.isRandomlyTicking()) {
            crop.randomTick(level, cropPos, random);
        }
    }
}
