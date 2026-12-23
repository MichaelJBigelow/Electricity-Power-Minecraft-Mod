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
    /** The two ends. It makes no difference which one comes first. */
    public static final EnumProperty<WireBend> BEND = EnumProperty.create("bend", WireBend.class);

    private static final Map<WireBend, NodeDescriptor> NODES = new EnumMap<>(WireBend.class);

    static {
        for (WireBend bend : WireBend.values()) {
            int ends = Faces.mask(bend.first(), bend.second());
            NODES.put(bend, NodeDescriptor.conductor(ends, ends));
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
     * The other end is on the side that the player looks at next after the one opposite to the first end.
     *
     * <p>If the first end is connected, the other one rather goes where that is of use: to a block that power can flow to or
     * from, or at least not into a wall or the floor.
     */
    @Override
    protected BlockState placedWithEnd(Direction end, boolean isConnected, BlockPlaceContext context) {
        List<Direction> sides = Arrays.stream(lookingDirections(context)).filter(side -> side.getAxis() != end.getAxis()).toList();
        Direction otherEnd = sides.getFirst();
        if (isConnected) {
            Level level = context.getLevel();
            BlockPos pos = context.getClickedPos();
            otherEnd = sides.stream().filter(side -> canFlow(level, pos, end, side) || canFlow(level, pos, side, end)).findFirst()
                    .or(() -> sides.stream().filter(side -> isOpen(level, pos, side)).findFirst())
                    .orElse(otherEnd);
        }
        return defaultBlockState().setValue(BEND, WireBend.of(end, otherEnd));
    }

    private static boolean canFlow(Level level, BlockPos pos, Direction from, Direction to) {
        return canGivePower(level, pos, from) && canTakePower(level, pos, to);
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
        return state.setValue(BEND, WireBend.of(move.apply(bend.first()), move.apply(bend.second())));
    }
}
