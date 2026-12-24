package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A light that is a part of the ceiling. It shines down, and power gets in and out on all other sides, so that several of them
 * can be next to each other without a wire in between.
 */
public class RecessedLightBlock extends WiredLightBlock {
    /** As bright as a {@link LampBlock}, because it lights up a room as well. */
    public static final int LIGHT = 15;

    private static final int SIDES = Faces.allExcept(Direction.DOWN);
    private static final NodeDescriptor NODE = NodeDescriptor.consumer(SIDES, SIDES);

    /** The housing. It is only open at the bottom, so the light cannot get out anywhere else. The model has the same measures. */
    private static final VoxelShape HOUSING =
            Shapes.join(Shapes.block(), Block.box(2, 0, 2, 14, 1, 14), BooleanOp.ONLY_FIRST);

    public RecessedLightBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(POWER, PowerLevel.STEPS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWER);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    /** The light comes out at the bottom. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == Direction.DOWN ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return settings.recessedLightLoad();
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
}
