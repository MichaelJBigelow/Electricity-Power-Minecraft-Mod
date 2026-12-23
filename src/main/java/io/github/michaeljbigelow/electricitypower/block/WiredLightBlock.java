package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Base class for the lights that take their power directly from a wire next to them, and do not need an outlet like {@link
 * LampBlock}. They are therefore a part of the power network. Subclasses must be receivers with {@link #LIT} and {@link #POWER}.
 * The {@link CeilingFanBlock} is one too, although it does not shine.
 */
public abstract class WiredLightBlock extends PowerNodeBlock implements PowerListener, EntityBlock, DimmableLight {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    protected WiredLightBlock(Properties properties) {
        super(properties);
    }

    /**
     * For lights that only take power from wires and wired copies of vanilla blocks: whether power can get in at a side. That is
     * only not possible while there is a block that gives power but is not a wire. Without any block, it is, so that a new wire
     * finds the light. The answer has to be a part of the block state, because a node may only depend on that.
     */
    protected static boolean isOpenForWires(Level level, BlockPos pos, Direction side) {
        return WiringBlock.isWire(level.getBlockState(pos.relative(side))) || !WiringBlock.canGivePower(level, pos, side);
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        BlockState correct = correctState(PowerNetwork.get(level), pos, state);
        if (state != correct) {
            level.setBlockAndUpdate(pos, correct);
        }
    }

    private static BlockState correctState(PowerNetwork network, BlockPos pos, BlockState state) {
        boolean lit = network.canSupplyAppliances(pos);
        return state.setValue(LIT, lit).setValue(POWER, lit ? network.powerLevel(pos) : PowerLevel.STEPS);
    }

    /** Asks the network again if something other than the network has changed the state, such as a command. */
    @Override
    public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        PowerListener.super.onBlockStateChange(level, pos, oldState, newState);
        if (level instanceof ServerLevel serverLevel && newState.is(this)) {
            PowerNetwork network = PowerNetwork.get(serverLevel);
            if (newState != correctState(network, pos, newState)) {
                network.tellAgain(pos);
            }
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }
}
