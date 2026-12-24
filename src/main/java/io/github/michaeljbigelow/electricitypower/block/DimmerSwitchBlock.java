package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Lets a part of the power through that arrives on any side except the front. A right-click opens a dialog with a dial for it.
 * At 0 percent, it cuts the line like a {@link SwitchBlock} that is off.
 */
public class DimmerSwitchBlock extends PowerNodeBlock {
    /** The side with the knob. Power neither gets in nor out there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** How much of the power gets through, in steps of 10 percent. */
    public static final IntegerProperty DIAL = IntegerProperty.create("dial", 0, PowerLevel.STEPS);
    private static final int PERCENT_PER_STEP = NodeDescriptor.ALL_POWER / PowerLevel.STEPS;

    /** For each front, the descriptor of every position of the dial. */
    private static final Map<Direction, NodeDescriptor[]> NODES = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.values()) {
            int sides = Faces.allExcept(front);
            NodeDescriptor[] nodes = new NodeDescriptor[PowerLevel.STEPS + 1];
            nodes[0] = new NodeDescriptor(sides, sides, false, false, false);
            for (int step = 1; step < nodes.length; step++) {
                nodes[step] = NodeDescriptor.dimmer(sides, percent(step));
            }
            NODES.put(front, nodes);
        }
    }

    public DimmerSwitchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DIAL, PowerLevel.STEPS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DIAL);
    }

    /** The percentage for a position of the dial. */
    public static int percent(int dial) {
        return dial * PERCENT_PER_STEP;
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return NODES.get(state.getValue(FACING))[state.getValue(DIAL)];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.openMenu(dialog(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    /** The dialog with the dial. */
    public MenuProvider dialog(Level level, BlockPos pos) {
        return new SimpleMenuProvider((containerId, inventory, player) ->
                new DimmerSwitchMenu(containerId, ContainerLevelAccess.create(level, pos)), getName());
    }

    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == state.getValue(FACING) ? FaceSetting.LOCKED : FaceSetting.ANY;
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
