package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The switch. */
final class SwitchTests {
    private static final BlockPos SOURCE = new BlockPos(2, 4, 8);
    private static final BlockPos SWITCH = SOURCE.east(2);

    private SwitchTests() {
    }

    private static BlockState state(Direction front, boolean on) {
        return ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, front).setValue(SwitchBlock.ON, on);
    }

    static void connectsAndCutsTheLine(GameTestHelper helper) {
        BlockPos behind = SWITCH.east();
        NetworkTests.source(helper, SOURCE);
        NetworkTests.wire(helper, SOURCE.east(), Direction.EAST);
        helper.setBlock(SWITCH, state(Direction.NORTH, false));
        NetworkTests.wire(helper, behind, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, behind, false);
                    helper.useBlock(SWITCH);
                    helper.assertBlockProperty(SWITCH, SwitchBlock.ON, true);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, behind, true);
                    helper.useBlock(SWITCH);
                    helper.assertBlockProperty(SWITCH, SwitchBlock.ON, false);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> NetworkTests.assertEnergized(helper, behind, false))
                .thenSucceed();
    }

    /** For every front, feeds a switch that is on from every side. */
    static void connectsAllSidesButTheFront(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            for (Direction fed : Direction.values()) {
                Set<Direction> expected = EnumSet.noneOf(Direction.class);
                if (fed != front) {
                    expected.addAll(Faces.directions(Faces.allExcept(front)));
                    expected.remove(fed);
                }
                sequence.thenExecute(() -> WireTests.surround(helper, state(front, true), fed))
                        .thenExecuteAfter(NetworkTests.SETTLE, () -> WireTests.assertPowerLeaves(helper, fed, expected));
            }
        }
        sequence.thenSucceed();
    }

    /** Two switches feed each other, which must not keep them alive without a source. */
    static void twoInARow(GameTestHelper helper) {
        BlockPos second = SWITCH.east();
        BlockPos behind = second.east();
        NetworkTests.source(helper, SOURCE);
        NetworkTests.wire(helper, SOURCE.east(), Direction.EAST);
        helper.setBlock(SWITCH, state(Direction.NORTH, true));
        helper.setBlock(second, state(Direction.UP, true));
        NetworkTests.wire(helper, behind, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, SWITCH, true);
                    NetworkTests.assertEnergized(helper, second, true);
                    NetworkTests.assertEnergized(helper, behind, true);
                    helper.setBlock(SOURCE, Blocks.AIR);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, SWITCH, false);
                    NetworkTests.assertEnergized(helper, second, false);
                    NetworkTests.assertEnergized(helper, behind, false);
                })
                .thenSucceed();
    }

    static void worksInAdventureModeWithAnItemInHand(GameTestHelper helper) {
        helper.setBlock(SWITCH, state(Direction.NORTH, false));
        Player player = helper.makeMockPlayer(GameType.ADVENTURE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(SWITCH, player);
        helper.assertBlockProperty(SWITCH, SwitchBlock.ON, true);
        helper.succeed();
    }

    static void ignoresRedstone(GameTestHelper helper) {
        helper.setBlock(SWITCH, state(Direction.NORTH, false));
        helper.setBlock(SWITCH.above(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            helper.assertBlockProperty(SWITCH, SwitchBlock.ON, false);
            helper.succeed();
        });
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.SWITCH.get()), pos, look);
            helper.assertBlockProperty(pos, SwitchBlock.FACING, look.getOpposite());
            helper.assertBlockProperty(pos, SwitchBlock.ON, false);
        }
        helper.succeed();
    }
}
