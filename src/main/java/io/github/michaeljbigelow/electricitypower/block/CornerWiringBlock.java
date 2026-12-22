package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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

    /** The output is on the side that the player looks at next after the one opposite to the input. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction input = inputWhenPlaced(context);
        Player player = context.getPlayer();
        // Not the directions of the context: they put the clicked block first, no matter where the player looks.
        Direction[] looking = player != null ? Direction.orderedByNearest(player) : context.getNearestLookingDirections();
        for (Direction output : looking) {
            if (output.getAxis() != input.getAxis()) {
                return defaultBlockState().setValue(BEND, WireBend.of(input, output));
            }
        }
        throw new IllegalStateException("No direction next to " + input);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        WireBend bend = state.getValue(BEND);
        return state.setValue(BEND, WireBend.of(rotation.rotate(bend.input()), rotation.rotate(bend.output())));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        WireBend bend = state.getValue(BEND);
        return state.setValue(BEND, WireBend.of(mirror.mirror(bend.input()), mirror.mirror(bend.output())));
    }
}
