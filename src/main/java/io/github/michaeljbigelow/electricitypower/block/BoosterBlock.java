package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Carries power straight through and lets it travel the full range again from there. Unlike a wire, it has a direction: power
 * gets in opposite to {@link #FACING} and out at that side.
 */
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

    /** Power only ever gets through in one direction, so the ends can be closed but not turned around. */
    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        Direction output = state.getValue(FACING);
        return side == output ? FaceSetting.OUTPUT_ONLY
                : side == output.getOpposite() ? FaceSetting.INPUT_ONLY : FaceSetting.LOCKED;
    }

    /**
     * Its input goes where power arrives right now, because nothing else tells the direction of a line. A client only knows
     * that about blocks that make power. When it guesses wrong, the server corrects the placed block right away.
     */
    @Override
    protected boolean connectsTo(Level level, BlockPos pos, Direction side) {
        BlockPos neighborPos = pos.relative(side);
        BlockState neighbor = level.getBlockState(neighborPos);
        return canGivePower(level, pos, side)
                && (((PowerNode) neighbor.getBlock()).describeNode(neighbor).emitting()
                        || level instanceof ServerLevel serverLevel
                                && PowerNetwork.get(serverLevel).poweredOutputs(neighborPos).contains(side.getOpposite()));
    }

    /** Input and output change places while sneaking, and also when turning the block would change nothing. */
    @Override
    public UnaryOperator<Direction> wrenchMove(BlockState state, FaceWiring wiring, Direction side, boolean isSneaking) {
        return isSneaking || side.getAxis() == state.getValue(FACING).getAxis() ? Direction::getOpposite : turnAround(side);
    }
}
