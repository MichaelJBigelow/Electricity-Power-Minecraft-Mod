package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Carries power straight through, between the {@link #FACING} side and the opposite one. */
public class StraightWiringBlock extends WiringBlock {
    /** One of the two ends. It makes no difference which one, except for a Booster: there it is the output. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            int ends = Faces.mask(facing, facing.getOpposite());
            NODES.put(facing, NodeDescriptor.conductor(ends, ends));
        }
    }

    public StraightWiringBlock(Form form, Properties properties) {
        super(form, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING));
    }

    @Override
    protected BlockState placedWithEnd(Direction end, boolean isConnected, BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, end.getOpposite());
    }

    @Override
    protected BlockState moveSides(BlockState state, UnaryOperator<Direction> move) {
        return state.setValue(FACING, move.apply(state.getValue(FACING)));
    }
}
