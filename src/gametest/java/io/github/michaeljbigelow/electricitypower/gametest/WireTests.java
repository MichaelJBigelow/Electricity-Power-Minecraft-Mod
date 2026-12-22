package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/** The three kinds of wire: how they are placed, where they let power through and what they are made of. */
final class WireTests {
    private static final List<WiringBlock> WIRES =
            List.of(ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(), ModBlocks.WIRE_JUNCTION.get());
    private static final BlockPos CENTER = new BlockPos(7, 4, 7);

    private WireTests() {
    }

    /** Makes a player look into the given direction and place one item so that the block ends up at {@code pos}. */
    static void placeLooking(GameTestHelper helper, ItemStack stack, BlockPos pos, Direction look) {
        placeLooking(helper, stack, pos, look.getAxis().isHorizontal() ? look.toYRot() : 0,
                look == Direction.UP ? -90 : look == Direction.DOWN ? 90 : 0);
    }

    private static void placeLooking(GameTestHelper helper, ItemStack stack, BlockPos pos, float yRot, float xRot) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setYRot(yRot);
        player.setYHeadRot(yRot);
        player.setXRot(xRot);
        helper.placeAt(player, stack, pos.below(), Direction.UP);
    }

    private static NodeDescriptor node(BlockState state) {
        return ((WiringBlock) state.getBlock()).describeNode(state);
    }

    private static BlockState corner(Direction input, Direction output) {
        return ModBlocks.WIRE_CORNER.get().defaultBlockState().setValue(CornerWiringBlock.BEND, WireBend.of(input, output));
    }

    private static BlockState junction(Direction input) {
        return ModBlocks.WIRE_JUNCTION.get().defaultBlockState().setValue(JunctionWiringBlock.FACING, input);
    }

    static void inputFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            for (WiringBlock block : WIRES) {
                BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 4 + 3 * WIRES.indexOf(block));
                placeLooking(helper, new ItemStack(block), pos, look);
                NodeDescriptor node = node(helper.getBlockState(pos));
                helper.assertValueEqual(node.inputs(), Faces.mask(look.getOpposite()), "input of " + block + " looking " + look);
                if (block == ModBlocks.WIRE.get()) {
                    helper.assertValueEqual(node.outputs(), Faces.mask(look), "output of " + block);
                } else if (block == ModBlocks.WIRE_JUNCTION.get()) {
                    helper.assertValueEqual(node.outputs(), Faces.allExcept(look.getOpposite()), "outputs of " + block);
                }
            }
        }
        helper.succeed();
    }

    /** The output of a corner is on the side the player looks at second most. */
    static void cornerOutputFollowsTheSecondDirection(GameTestHelper helper) {
        assertCorner(helper, 2, Direction.NORTH.toYRot() + 30, 0, Direction.SOUTH, Direction.EAST);
        assertCorner(helper, 4, Direction.NORTH.toYRot() - 30, 0, Direction.SOUTH, Direction.WEST);
        assertCorner(helper, 6, Direction.NORTH.toYRot() + 10, 30, Direction.SOUTH, Direction.DOWN);
        assertCorner(helper, 8, Direction.EAST.toYRot() + 10, -30, Direction.WEST, Direction.UP);
        assertCorner(helper, 10, Direction.WEST.toYRot() + 20, 80, Direction.UP, Direction.WEST);
        assertCorner(helper, 12, Direction.SOUTH.toYRot() + 20, -80, Direction.DOWN, Direction.SOUTH);
        helper.succeed();
    }

    private static void assertCorner(GameTestHelper helper, int x, float yRot, float xRot, Direction input, Direction output) {
        BlockPos pos = new BlockPos(x, 2, 8);
        placeLooking(helper, new ItemStack(ModBlocks.WIRE_CORNER.get()), pos, yRot, xRot);
        helper.assertBlockProperty(pos, CornerWiringBlock.BEND, WireBend.of(input, output));
    }

    /** For all 24 corners: feeds the input and puts wires that lead away on all other sides. */
    static void cornerLeadsAroundTheBend(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (WireBend bend : WireBend.values()) {
            sequence.thenExecute(() -> surround(helper, corner(bend.input(), bend.output()), bend.input()))
                    .thenExecuteAfter(NetworkTests.SETTLE, () -> assertPowerLeaves(helper, bend.input(), Set.of(bend.output())));
        }
        sequence.thenSucceed();
    }

    static void junctionLeadsToAllSides(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction input : Direction.values()) {
            sequence.thenExecute(() -> surround(helper, junction(input), input))
                    .thenExecuteAfter(NetworkTests.SETTLE,
                            () -> assertPowerLeaves(helper, input, Faces.directions(Faces.allExcept(input))));
        }
        sequence.thenSucceed();
    }

    static void junctionIgnoresPowerAtItsOutputs(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction input : Direction.values()) {
            for (Direction fed : Faces.directions(Faces.allExcept(input))) {
                sequence.thenExecute(() -> surround(helper, junction(input), fed))
                        .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                            NetworkTests.assertEnergized(helper, CENTER, false);
                            assertPowerLeaves(helper, fed, Set.of());
                        });
            }
        }
        sequence.thenSucceed();
    }

    /** Puts a block in the middle, a source with a wire at one side of it, and wires that lead away on the others. */
    static void surround(GameTestHelper helper, BlockState state, Direction fed) {
        for (Direction side : Direction.values()) {
            helper.setBlock(CENTER.relative(side, 2), side == fed
                    ? ModBlocks.CREATIVE_POWER_SOURCE.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
            NetworkTests.wire(helper, CENTER.relative(side), side == fed ? side.getOpposite() : side);
        }
        helper.setBlock(CENTER, state);
    }

    static void assertPowerLeaves(GameTestHelper helper, Direction fed, Set<Direction> expected) {
        NetworkTests.assertEnergized(helper, CENTER.relative(fed), true);
        for (Direction side : Direction.values()) {
            if (side != fed) {
                NetworkTests.assertEnergized(helper, CENTER.relative(side), expected.contains(side));
            }
        }
    }

    /** Runs in all four rotations, the way a structure block would place a line that somebody saved. */
    static void rotatedLineWorks(GameTestHelper helper) {
        BlockPos junction = CENTER.north(2);
        NetworkTests.source(helper, CENTER.south(3));
        rotated(helper, CENTER.south(2), ModBlocks.WIRE.get().defaultBlockState());
        rotated(helper, CENTER.south(), corner(Direction.SOUTH, Direction.EAST));
        rotated(helper, CENTER.south().east(), corner(Direction.WEST, Direction.NORTH));
        rotated(helper, CENTER.east(), corner(Direction.SOUTH, Direction.WEST));
        rotated(helper, CENTER, corner(Direction.EAST, Direction.NORTH));
        rotated(helper, CENTER.north(), ModBlocks.WIRE.get().defaultBlockState());
        rotated(helper, junction, junction(Direction.SOUTH));
        rotated(helper, junction.west(), corner(Direction.EAST, Direction.UP));
        rotated(helper, junction.west().above(), corner(Direction.DOWN, Direction.WEST));
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            NetworkTests.assertEnergized(helper, junction, true);
            helper.assertValueEqual(NetworkTests.network(helper).hops(helper.absolutePos(junction.west().above())), 9, "hops");
            helper.succeed();
        });
    }

    private static void rotated(GameTestHelper helper, BlockPos pos, BlockState state) {
        helper.setBlock(pos, state.rotate(helper.getTestRotation()));
    }

    /** Rotating or mirroring any wire moves its inputs and outputs along. */
    static void rotationAndMirroringMoveTheSides(GameTestHelper helper) {
        for (Block block : WIRES) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                for (Rotation rotation : Rotation.values()) {
                    assertMoved(helper, state, state.rotate(rotation), rotation::rotate);
                }
                for (Mirror mirror : Mirror.values()) {
                    assertMoved(helper, state, state.mirror(mirror), mirror::mirror);
                }
            }
        }
        helper.succeed();
    }

    private static void assertMoved(GameTestHelper helper, BlockState before, BlockState after, UnaryOperator<Direction> move) {
        helper.assertValueEqual(Faces.directions(node(after).inputs()), moved(node(before).inputs(), move), "inputs");
        helper.assertValueEqual(Faces.directions(node(after).outputs()), moved(node(before).outputs(), move), "outputs");
    }

    private static Set<Direction> moved(int faces, UnaryOperator<Direction> move) {
        return Faces.directions(faces).stream().map(move).collect(Collectors.toSet());
    }

    static void hasNoBlockEntity(GameTestHelper helper) {
        for (Block block : WIRES) {
            helper.assertTrue(!block.defaultBlockState().hasBlockEntity(), "wires must not have a block entity");
            helper.assertValueEqual(block.getStateDefinition().getProperties().size(), 1, "properties of a wire");
        }
        helper.succeed();
    }
}
