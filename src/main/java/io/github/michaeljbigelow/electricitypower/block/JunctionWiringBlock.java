package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.core.Face;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Connects all six sides with each other. */
public class JunctionWiringBlock extends WiringBlock {
    /** Makes no difference. It is only there because worlds are saved with it. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final NodeDescriptor NODE = NodeDescriptor.conductor(Face.ALL, Face.ALL);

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
        return NODE;
    }

    @Override
    protected BlockState placedWithEnd(Direction end, boolean isConnected, BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, end);
    }

    @Override
    protected BlockState moveSides(BlockState state, UnaryOperator<Direction> move) {
        return state.setValue(FACING, move.apply(state.getValue(FACING)));
    }
}
