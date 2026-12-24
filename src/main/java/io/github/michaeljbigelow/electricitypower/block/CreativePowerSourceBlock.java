package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.Face;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Endless power on all sides, for testing and for creative mode. */
public class CreativePowerSourceBlock extends PowerNodeBlock implements EntityBlock {
    private static final NodeDescriptor NODE = NodeDescriptor.emitter(Face.ALL);

    public CreativePowerSourceBlock(Properties properties) {
        super(properties);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODE;
    }

    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return FaceSetting.OUTPUT_ONLY;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }
}
