package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Carries power around a corner. */
public class CornerWiringBlock extends WiringBlock {
    /** The input and the output side. */
    public static final EnumProperty<WireBend> BEND = EnumProperty.create("bend", WireBend.class);

    private static final Map<WireBend, NodeDescriptor> NODES = new EnumMap<>(WireBend.class);

    static {
        for (WireBend bend : WireBend.values()) {
            NODES.put(bend, NodeDescriptor.conductor(Faces.mask(bend.input()), Faces.mask(bend.output())));
        }
    }

    public CornerWiringBlock(Form form, Properties properties) {
        super(form, properties);
        // Items show the default state. With these sides, both ends can be seen in the inventory.
        registerDefaultState(defaultBlockState().setValue(BEND, WireBend.NORTH_TO_EAST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BEND);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(BEND));
    }

    /**
     * The output is on the side that the player looks at next after the one opposite to the input.
     *
     * <p>If the input has power, the output rather goes where the power is of use: to a block that takes it, or at least
     * not into a wall or the floor.
     */
    @Override
    protected BlockState placedWithInput(Direction input, boolean isPowered, BlockPlaceContext context) {
        List<Direction> sides = Arrays.stream(lookingDirections(context)).filter(side -> side.getAxis() != input.getAxis()).toList();
        Direction output = sides.getFirst();
        if (isPowered) {
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            output = sides.stream().filter(side -> takesPower(level, pos, side)).findFirst()
                    .or(() -> sides.stream().filter(side -> isOpen(level, pos, side)).findFirst())
                    .orElse(output);
        }
        return defaultBlockState().setValue(BEND, WireBend.of(input, output));
    }

    private static boolean takesPower(Level level, BlockPos pos, Direction side) {
        BlockState neighbor = level.getBlockState(pos.relative(side));
        return neighbor.getBlock() instanceof PowerNode node
                && node.describeNode(neighbor).accepts(Faces.face(side.getOpposite()));
    }

    /** Whether the line can go on at this side. */
    private static boolean isOpen(Level level, BlockPos pos, Direction side) {
        BlockPos neighborPos = pos.relative(side);
        BlockState neighbor = level.getBlockState(neighborPos);
        return !(neighbor.getBlock() instanceof PowerNode) && !neighbor.isFaceSturdy(level, neighborPos, side.getOpposite());
    }

    @Override
    protected BlockState moveSides(BlockState state, UnaryOperator<Direction> move) {
        WireBend bend = state.getValue(BEND);
        return state.setValue(BEND, WireBend.of(move.apply(bend.input()), move.apply(bend.output())));
    }

    @Override
    public BlockState reversed(BlockState state) {
        WireBend bend = state.getValue(BEND);
        return state.setValue(BEND, WireBend.of(bend.output(), bend.input()));
    }
}
