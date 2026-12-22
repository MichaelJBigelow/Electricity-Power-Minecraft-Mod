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

/** Carries power from the {@link #FACING} side to the five others. */
public class JunctionWiringBlock extends WiringBlock {
    /** The input side. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final Map<Direction, NodeDescriptor> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction input : Direction.values()) {
            NODES.put(input, NodeDescriptor.conductor(Faces.mask(input), Faces.allExcept(input)));
        }
    }

    public JunctionWiringBlock(Form form, Properties properties) {
        super(form, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH));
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
    protected BlockState placedWithInput(Direction input, boolean isPowered, BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, input);
    }

    @Override
    protected BlockState moveSides(BlockState state, UnaryOperator<Direction> move) {
        return state.setValue(FACING, move.apply(state.getValue(FACING)));
    }

    /** A junction has only one input, so it moves to the opposite side. */
    @Override
    public BlockState reversed(BlockState state) {
        return moveSides(state, Direction::getOpposite);
    }
}
