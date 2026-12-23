package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneRelayBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** The wrench: how it turns the blocks of a line, and that the power follows. */
final class WrenchTests {
    private static final BlockPos POS = new BlockPos(7, 4, 7);
    private static final WiredBlocks.Copies COPY = WiredBlocks.ALL.getFirst();
    /** One block of each shape, a full block, and copies of a vanilla block. */
    private static final List<WiringBlock> BLOCKS = List.of(ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(),
            ModBlocks.WIRE_JUNCTION.get(), ModBlocks.BOOSTER.get(), ModBlocks.REDSTONE_RELAY.get(), COPY.straight().block().get(), COPY.corner().block().get(),
            COPY.junction().block().get());

    private WrenchTests() {
    }

    /** One state for each direction. A relay without redstone next to it is always off. */
    private static List<BlockState> directions(WiringBlock block) {
        return block.getStateDefinition().getPossibleStates().stream()
                .filter(state -> !state.getValueOrElse(RedstoneRelayBlock.POWERED, false)).toList();
    }

    /** Right-clicks the given side of a block with a wrench, like a player would. */
    static BlockState click(GameTestHelper helper, BlockPos pos, Direction side, boolean sneaking) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WRENCH.get()));
        player.setShiftKeyDown(sneaking);
        BlockPos absolute = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
        helper.assertTrue(player.getMainHandItem().is(ModItems.WRENCH.get()), "The wrench is gone");
        return helper.getBlockState(pos);
    }

    private static NodeDescriptor node(BlockState state) {
        return ((WiringBlock) state.getBlock()).describeNode(state);
    }

    /** Where a side ends up after a quarter turn to the right, seen from outside of the given side. */
    private static Direction clockwise(Direction direction, Direction seenFrom) {
        if (direction.getAxis() == seenFrom.getAxis()) {
            return direction;
        }
        Vec3i cross = direction.getUnitVec3i().cross(seenFrom.getUnitVec3i());
        return Direction.getNearest(cross.getX(), cross.getY(), cross.getZ(), null);
    }

    private static int clockwise(int faces, Direction seenFrom) {
        return Faces.mask(Faces.directions(faces).stream().map(side -> clockwise(side, seenFrom)).toArray(Direction[]::new));
    }

    private static boolean isJunction(BlockState state) {
        return Faces.directions(node(state).inputs()).size() == 6;
    }

    static void turnsAroundTheClickedSide(GameTestHelper helper) {
        helper.assertValueEqual(clockwise(Direction.NORTH, Direction.UP), Direction.EAST, "north, seen from above");
        for (WiringBlock block : BLOCKS) {
            for (BlockState before : directions(block)) {
                for (Direction side : Direction.values()) {
                    helper.setBlock(POS, before);
                    BlockState after = click(helper, POS, side, false);
                    int inputs = clockwise(node(before).inputs(), side);
                    int outputs = clockwise(node(before).outputs(), side);
                    String what = before + " clicked " + side;
                    if (inputs != node(before).inputs() || outputs != node(before).outputs()) {
                        helper.assertValueEqual(node(after).inputs(), inputs, "inputs of " + what);
                        helper.assertValueEqual(node(after).outputs(), outputs, "outputs of " + what);
                    } else if (block == ModBlocks.BOOSTER.get()) {
                        assertReversed(helper, before, after);
                    } else if (isJunction(before)) {
                        helper.assertTrue(after == before, what + " was changed");
                    } else {
                        // The click was on an end of a straight wire, which is somewhere else now.
                        helper.assertFalse(Faces.directions(node(after).inputs()).contains(side), what + " was not turned");
                    }
                }
            }
        }
        helper.succeed();
    }

    private static void assertReversed(GameTestHelper helper, BlockState before, BlockState after) {
        helper.assertValueEqual(node(after).inputs(), node(before).outputs(), "input of " + before);
        helper.assertValueEqual(node(after).outputs(), node(before).inputs(), "output of " + before);
    }

    /** A click while sneaking undoes one without. Only a Booster has a direction that can be reversed. */
    static void turnsBackWhileSneaking(GameTestHelper helper) {
        for (WiringBlock block : BLOCKS) {
            for (BlockState before : directions(block)) {
                for (Direction side : Direction.values()) {
                    helper.setBlock(POS, before);
                    BlockState after = click(helper, POS, side, true);
                    if (block == ModBlocks.BOOSTER.get()) {
                        assertReversed(helper, before, after);
                    } else if (isJunction(before)) {
                        helper.assertTrue(after == before, before + " was changed");
                    } else if (clockwise(node(before).inputs(), side) != node(before).inputs()) {
                        helper.assertValueEqual(clockwise(node(after).inputs(), side), node(before).inputs(), before + " clicked " + side);
                        helper.assertTrue(click(helper, POS, side, false) == before, before + " is not the same after two clicks");
                    }
                }
            }
        }
        helper.succeed();
    }

    /** Clicks without sneaking are enough to get from any direction to any other. */
    static void reachesEveryDirection(GameTestHelper helper) {
        for (WiringBlock block : BLOCKS) {
            Set<NodeDescriptor> reached = new HashSet<>(Set.of(node(block.defaultBlockState())));
            Queue<BlockState> toTry = new ArrayDeque<>(List.of(block.defaultBlockState()));
            while (!toTry.isEmpty()) {
                BlockState state = toTry.remove();
                for (Direction side : Direction.values()) {
                    BlockState turned = block.wrenched(state, side, false);
                    if (reached.add(node(turned))) {
                        toTry.add(turned);
                    }
                }
            }
            Set<NodeDescriptor> all = directions(block).stream().map(WrenchTests::node).collect(Collectors.toSet());
            helper.assertValueEqual(reached, all, "directions of " + block);
        }
        helper.assertValueEqual(directions(ModBlocks.WIRE_CORNER.get()).stream().map(WrenchTests::node).distinct().count(), 12L, "corners");
        helper.succeed();
    }

    static void powerFollows(GameTestHelper helper) {
        BlockPos next = POS.north();
        NetworkTests.source(helper, POS.south());
        NetworkTests.wire(helper, POS, Direction.EAST);
        NetworkTests.wire(helper, next, Direction.NORTH);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, POS, false);
                    click(helper, POS, Direction.DOWN, false);
                    helper.assertBlockProperty(POS, StraightWiringBlock.FACING, Direction.NORTH);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, POS, true);
                    NetworkTests.assertEnergized(helper, next, true);
                    click(helper, POS, Direction.UP, true);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, POS, false);
                    NetworkTests.assertEnergized(helper, next, false);
                })
                .thenSucceed();
    }

    static void leavesOtherBlocksAlone(GameTestHelper helper) {
        for (BlockState state : List.of(Blocks.OAK_LOG.defaultBlockState(), ModBlocks.LAMP.get().defaultBlockState(),
                ModBlocks.AND_GATE.get().defaultBlockState(),
                ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.EAST))) {
            helper.setBlock(POS, state);
            helper.assertTrue(click(helper, POS, Direction.UP, false) == state, state + " was changed");
        }
        helper.succeed();
    }

    static void hasRecipeAndTag(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack none = ItemStack.EMPTY;
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, none, iron, none, iron, none, none, new ItemStack(Items.COPPER_INGOT), none));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.WRENCH.get()), "The recipe makes " + result);
        helper.assertTrue(result.is(Tags.Items.TOOLS_WRENCH), "The wrench is not in the tag for wrenches");
        helper.assertValueEqual(result.getMaxStackSize(), 1, "stack size");
        helper.succeed();
    }
}
