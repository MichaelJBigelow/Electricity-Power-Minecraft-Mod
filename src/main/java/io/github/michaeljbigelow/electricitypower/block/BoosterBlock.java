package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Carries power straight through like a wire, and lets it travel the full range again from there. */
public class BoosterBlock extends StraightWiringBlock {
    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction output : Direction.values()) {
            NODES.put(output, NodeDescriptor.booster(Faces.mask(output.getOpposite()), Faces.mask(output)));
        }
    }

    public BoosterBlock(Properties properties) {
        super(Form.FULL_BLOCK, properties);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }
}
