package io.github.michaeljbigelow.electricitypower.power;

import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import org.jspecify.annotations.Nullable;

/**
 * Implemented by every block that takes part in the power network. See {@code docs/power-network.md}.
 *
 * <p>Placing the block or changing its state updates the network automatically. Extend {@link
 * io.github.michaeljbigelow.electricitypower.block.PowerNodeBlock} so that removing it does too.
 */
public interface PowerNode extends IBlockExtension {
    /**
     * Returns what the block does in the network, as long as no player changes its faces. The answer must depend on nothing but the state. This is called often,
     * so return a descriptor that was created before instead of a new one.
     */
    NodeDescriptor describeNode(BlockState state);

    /**
     * Returns what the block does in the network after a player has changed its faces with the Config Tool.
     *
     * @param wiring what the player has changed; settings that the face cannot have are ignored
     */
    default NodeDescriptor describeNode(BlockState state, FaceWiring wiring) {
        NodeDescriptor base = describeNode(state);
        return wiring.isDefault()
                ? base : wiring.onlyWhere(face -> faceOptions(state, Faces.direction(face))).applyTo(base);
    }

    /**
     * Returns what the block at a position does in the network, or null if it does not take part in it. Use this instead of
     * {@link #describeNode(BlockState)} for every block in a world, because a player may have changed its faces.
     */
    static @Nullable NodeDescriptor at(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof PowerNode node ? node.describeNode(state, FaceWirings.at(level, pos)) : null;
    }

    /**
     * Returns what a player can choose for a side of the block with the Config Tool. The side is locked if there is nothing to
     * choose from. That is so for every side that the block needs for something else, such as the front of an outlet.
     */
    default Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return FaceSetting.LOCKED;
    }

    /** Whether a player can change at least one side of the block with the Config Tool. */
    default boolean isConfigurable(BlockState state) {
        for (Direction side : Direction.values()) {
            if (!faceOptions(state, side).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Returns the side that a player would call the front, or null if the block has none. Only for the Config Tool. */
    default @Nullable Direction front(BlockState state) {
        return null;
    }

    /**
     * Returns the watts that the block adds to its circuit while it emits power. A block that only passes on what it
     * gets, such as a logic gate, returns 0. Like the descriptor, the answer must depend on nothing but the arguments.
     */
    default long supply(BlockState state, PowerSettings settings) {
        return Circuit.UNLIMITED;
    }

    /**
     * Returns the watts that the block uses itself. Only counts for a receiver, which takes its power from the wire next
     * to it and not from an outlet. It has to count even while it gets no power, like the load of an {@link Appliance}.
     */
    default int load(BlockState state, PowerSettings settings) {
        return 0;
    }

    /**
     * Returns the most watts that the block can store right now, or 0 if it is full. Only counts for a {@linkplain
     * NodeDescriptor#storage storage}, whose {@link #supply} is the most that it can give.
     */
    default long intake(BlockState state, PowerSettings settings) {
        return 0;
    }

    @Override
    default void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        if (level instanceof ServerLevel serverLevel) {
            FaceWirings.blockReplaced(serverLevel, pos, oldState, newState);
            PowerNetwork network = PowerNetwork.get(serverLevel);
            boolean sameNode = oldState.is(newState.getBlock()) && describeNode(oldState).equals(describeNode(newState))
                    && supply(oldState, network.settings()) == supply(newState, network.settings())
                    && load(oldState, network.settings()) == load(newState, network.settings())
                    && intake(oldState, network.settings()) == intake(newState, network.settings());
            if (!sameNode) {
                network.markDirty();
            }
        }
    }
}
