package io.github.michaeljbigelow.electricitypower.power;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Implemented by blocks that react to the power they receive. The block needs a {@link PowerNodeBlockEntity},
 * or a block entity that calls {@link PowerNetwork#track} and {@link PowerNetwork#untrack} in the same way. */
public interface PowerListener extends PowerNode {
    /**
     * Called after the network was worked out if different input faces have power than at the last call, if the circuit of
     * the block {@linkplain PowerNetwork#canSupplyAppliances has enough power} now or no longer, or if the
     * {@linkplain PowerNetwork#powerLevel level} of the power that arrives is different. For a Power Meter, also if the
     * {@linkplain PowerNetwork#flow flow} is different. Also called once after the block was placed or loaded.
     *
     * <p>It is safe to change blocks here, including this one. If that affects the network, it is worked out again at
     * the end of the next tick.
     *
     * @param poweredInputs the input faces that power arrives at
     */
    void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs);
}
