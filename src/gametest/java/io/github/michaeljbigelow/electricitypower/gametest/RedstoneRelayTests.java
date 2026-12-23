package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneRelayBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** The Redstone Relay: when power gets through, and which redstone counts. */
final class RedstoneRelayTests {
    private static final BlockPos RELAY = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;

    private RedstoneRelayTests() {
    }

    private static BlockState relay(Direction output) {
        return ModBlocks.REDSTONE_RELAY.get().defaultBlockState().setValue(RedstoneRelayBlock.FACING, output);
    }

    /** A source in the south, the relay, and a wire that leads away to the north. */
    private static void line(GameTestHelper helper) {
        NetworkTests.source(helper, RELAY.south());
        helper.setBlock(RELAY, relay(Direction.NORTH));
        NetworkTests.wire(helper, RELAY.north(), Direction.NORTH);
    }

    private static void assertOn(GameTestHelper helper, BlockPos pos, boolean expected) {
        helper.assertBlockProperty(pos, RedstoneRelayBlock.POWERED, expected);
    }

    /** Tries all outputs with a signal at each side. A signal at the output takes the place of the wire there. */
    static void needsASignalAtAControlSide(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction output : Direction.values()) {
            for (Direction signal : Direction.values()) {
                if (signal == output.getOpposite()) {
                    continue; // The source is there.
                }
                boolean expected = signal != output;
                sequence.thenExecute(() -> {
                    NetworkTests.source(helper, RELAY.relative(output, -1));
                    helper.setBlock(RELAY, relay(output));
                    NetworkTests.wire(helper, RELAY.relative(output), output);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertOn(helper, RELAY, false);
                    NetworkTests.assertEnergized(helper, RELAY, false);
                    NetworkTests.assertEnergized(helper, RELAY.relative(output), false);
                    helper.setBlock(RELAY.relative(signal), Blocks.REDSTONE_BLOCK);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertOn(helper, RELAY, expected);
                    NetworkTests.assertEnergized(helper, RELAY, expected);
                    if (expected) {
                        NetworkTests.assertEnergized(helper, RELAY.relative(output), true);
                    }
                    helper.setBlock(RELAY.relative(signal), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertOn(helper, RELAY, false);
                    NetworkTests.assertEnergized(helper, RELAY, false);
                });
            }
            sequence.thenExecute(() -> {
                helper.setBlock(RELAY.relative(output), Blocks.AIR);
                helper.setBlock(RELAY.relative(output, -1), Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    /** Unlike the signal of a converter, the power that gets through can run something. */
    static void switchesALamp(GameTestHelper helper) {
        BlockPos outlet = RELAY.north(2);
        BlockPos lamp = outlet.above();
        line(helper);
        helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
        helper.setBlock(lamp, ModBlocks.LAMP.get());
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    helper.assertBlockProperty(lamp, LampBlock.LIT, false);
                    helper.setBlock(RELAY.above(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(2 * SETTLE, () -> {
                    helper.assertBlockProperty(lamp, LampBlock.LIT, true);
                    helper.setBlock(RELAY.above(), Blocks.AIR);
                })
                .thenExecuteAfter(2 * SETTLE, () -> helper.assertBlockProperty(lamp, LampBlock.LIT, false))
                .thenSucceed();
    }

    /** Like a wire, it does not care where the power comes from. */
    static void worksBothWays(GameTestHelper helper) {
        NetworkTests.source(helper, RELAY.north());
        helper.setBlock(RELAY, relay(Direction.NORTH));
        NetworkTests.wire(helper, RELAY.south(), Direction.SOUTH);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, RELAY.south(), false);
                    helper.setBlock(RELAY.above(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertOn(helper, RELAY, true);
                    NetworkTests.assertEnergized(helper, RELAY.south(), true);
                })
                .thenSucceed();
    }

    /** Dust turns towards a control side and switches the relay, but not towards the ends. */
    static void connectsToRedstoneDust(GameTestHelper helper) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(RELAY.relative(side).below(), Blocks.STONE);
        }
        helper.setBlock(RELAY.east(2).below(), Blocks.STONE);
        helper.setBlock(RELAY, relay(Direction.NORTH));
        helper.setBlock(RELAY.east(), Blocks.REDSTONE_WIRE);
        helper.setBlock(RELAY.north(), Blocks.REDSTONE_WIRE);
        // Dust that leads past the end of the relay does not turn towards it.
        helper.setBlock(RELAY.north().east(), Blocks.REDSTONE_BLOCK);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(RELAY.north(), RedstoneWireBlock.SOUTH, RedstoneSide.NONE);
                    helper.assertBlockProperty(RELAY.east(), RedstoneWireBlock.WEST, RedstoneSide.SIDE);
                    // This dust is next to the same block of redstone.
                    helper.assertBlockProperty(RELAY.east(), RedstoneWireBlock.POWER, 15);
                    assertOn(helper, RELAY, true);
                    helper.setBlock(RELAY.east(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(RELAY.north(), RedstoneWireBlock.POWER, 15);
                    assertOn(helper, RELAY, false);
                })
                .thenSucceed();
    }

    /** The relay does not pass the redstone signal on, not even a strong one. */
    static void signalDoesNotGetThrough(GameTestHelper helper) {
        helper.setBlock(RELAY, relay(Direction.NORTH));
        helper.setBlock(RELAY.west(), Blocks.REDSTONE_LAMP);
        // A converter gives a strong signal, like a repeater.
        NetworkTests.source(helper, RELAY.east(2));
        helper.setBlock(RELAY.east(), ModBlocks.REDSTONE_CONVERTER.get().defaultBlockState()
                .setValue(RedstoneConverterBlock.ELECTRICITY, Direction.EAST)
                .setValue(RedstoneConverterBlock.REDSTONE, Direction.WEST));
        helper.runAfterDelay(2 * SETTLE, () -> {
            assertOn(helper, RELAY, true);
            helper.assertBlockProperty(RELAY.west(), RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    /** After a turn, redstone that was at a control side is at an end, and the other way round. */
    static void wrenchMovesTheControlSides(GameTestHelper helper) {
        helper.setBlock(RELAY, relay(Direction.NORTH));
        helper.setBlock(RELAY.east(), Blocks.REDSTONE_BLOCK);
        assertOn(helper, RELAY, true);
        WrenchTests.click(helper, RELAY, Direction.UP, false);
        helper.assertTrue(helper.getBlockState(RELAY) == relay(Direction.EAST), "after a turn: " + helper.getBlockState(RELAY));
        WrenchTests.click(helper, RELAY, Direction.UP, false);
        helper.assertTrue(helper.getBlockState(RELAY) == relay(Direction.SOUTH).setValue(RedstoneRelayBlock.POWERED, true),
                "after two turns: " + helper.getBlockState(RELAY));
        WrenchTests.click(helper, RELAY, Direction.UP, true);
        helper.assertTrue(helper.getBlockState(RELAY) == relay(Direction.EAST), "after a turn back: " + helper.getBlockState(RELAY));
        helper.succeed();
    }

    /** By a player, and with a wrong state by a command. */
    static void noticesTheSignalWhenPlaced(GameTestHelper helper) {
        BlockPos second = RELAY.east(4);
        helper.setBlock(RELAY.west(), Blocks.REDSTONE_BLOCK);
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.REDSTONE_RELAY.get()), RELAY, Direction.NORTH);
        helper.assertTrue(helper.getBlockState(RELAY) == relay(Direction.NORTH).setValue(RedstoneRelayBlock.POWERED, true),
                "placed: " + helper.getBlockState(RELAY));
        NetworkTests.source(helper, second.south());
        helper.setBlock(second, relay(Direction.NORTH).setValue(RedstoneRelayBlock.POWERED, true));
        assertOn(helper, second, false);
        NetworkTests.source(helper, RELAY.south());
        helper.runAfterDelay(SETTLE, () -> {
            NetworkTests.assertEnergized(helper, RELAY, true);
            NetworkTests.assertEnergized(helper, second, false);
            helper.succeed();
        });
    }

    /** A piston pushes the relay away from its signal and out of the line. */
    static void canBePushedByAPiston(GameTestHelper helper) {
        line(helper);
        // Not above the relay: a piston also reacts to redstone that is diagonally above it.
        helper.setBlock(RELAY.below(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(RELAY.west(), Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, RELAY.north(), true);
                    helper.setBlock(RELAY.west().below(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(10, () -> {
                    helper.assertBlockPresent(ModBlocks.REDSTONE_RELAY.get(), RELAY.east());
                    assertOn(helper, RELAY.east(), false);
                    NetworkTests.assertEnergized(helper, RELAY.north(), false);
                })
                .thenSucceed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        CraftingInput input = CraftingInput.of(3, 3,
                List.of(iron, iron, iron, wire, new ItemStack(Items.REDSTONE), wire, iron, iron, iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.REDSTONE_RELAY.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
