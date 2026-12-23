package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Wires connect to the blocks next to them, no matter where the player looks. */
final class PlacementTests {
    private static final BlockPos CENTER = new BlockPos(7, 4, 7);
    private static final List<WiringBlock> WIRES = List.of(ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(),
            ModBlocks.WIRE_JUNCTION.get(), ModBlocks.BOOSTER.get(), ModBlocks.REDSTONE_RELAY.get(), WiredBlocks.ALL.getFirst().straight().block().get());

    private PlacementTests() {
    }

    /** Right-clicks the side of a block with an item in the hand, like a player who looks into the given direction. */
    private static void click(GameTestHelper helper, ItemStack stack, BlockPos clicked, Direction side, float yRot, float xRot) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setYRot(yRot);
        player.setYHeadRot(yRot);
        player.setXRot(xRot);
        BlockPos absolute = helper.absolutePos(clicked);
        helper.useBlock(clicked, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
    }

    private static void click(GameTestHelper helper, WiringBlock wire, BlockPos clicked, Direction side, Direction look) {
        click(helper, new ItemStack(wire), clicked, side, look.getAxis().isHorizontal() ? look.toYRot() : 0,
                look == Direction.UP ? -90 : look == Direction.DOWN ? 90 : 0);
    }

    /** Checks where one end is. The input of a Booster has to be there. */
    private static void assertEnd(GameTestHelper helper, BlockPos pos, Direction end, String what) {
        BlockState state = helper.getBlockState(pos);
        helper.assertTrue(state.getBlock() instanceof WiringBlock, what + ": nothing was placed");
        Set<Direction> ends = Faces.directions(((WiringBlock) state.getBlock()).describeNode(state).inputs());
        helper.assertTrue(ends.contains(end), what + ": the ends are " + ends + " and not " + end);
    }

    /** Clicks all sides of a source while looking into all directions. */
    static void connectsToASource(GameTestHelper helper) {
        NetworkTests.source(helper, CENTER);
        for (WiringBlock wire : WIRES) {
            for (Direction side : Direction.values()) {
                for (Direction look : Direction.values()) {
                    helper.setBlock(CENTER.relative(side), Blocks.AIR);
                    click(helper, wire, CENTER, side, look);
                    assertEnd(helper, CENTER.relative(side), side.getOpposite(), wire + " at " + side + " looking " + look);
                }
            }
        }
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            for (Direction side : Direction.values()) {
                NetworkTests.assertEnergized(helper, CENTER.relative(side), true);
            }
            helper.succeed();
        });
    }

    /** It does not have to burn, and it lets a wire be placed instead of showing its fuel. */
    static void connectsToAGenerator(GameTestHelper helper) {
        BlockState generator = ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.SOUTH);
        for (boolean isBurning : List.of(false, true)) {
            helper.setBlock(CENTER.east(), Blocks.AIR);
            helper.setBlock(CENTER.south(), Blocks.AIR);
            helper.setBlock(CENTER, generator.setValue(CoalGeneratorBlock.LIT, isBurning));
            click(helper, ModBlocks.WIRE.get(), CENTER, Direction.EAST, Direction.NORTH);
            assertEnd(helper, CENTER.east(), Direction.WEST, "next to a generator");
            // No power comes out at the front.
            click(helper, ModBlocks.WIRE.get(), CENTER, Direction.SOUTH, Direction.WEST);
            assertEnd(helper, CENTER.south(), Direction.EAST, "at the front of a generator");
        }

        // A charging station takes its power from the top of the generator.
        click(helper, new ItemStack(ModItems.CHARGING_STATION.get()), CENTER, Direction.UP, 0, 0);
        helper.assertBlockProperty(CENTER.above(), ChargingStationBlock.WIRED, true);
        helper.setBlock(CENTER.above(), Blocks.AIR);

        // Other blocks still show the fuel.
        click(helper, new ItemStack(Items.STONE), CENTER, Direction.UP, 0, 0);
        helper.assertBlockPresent(Blocks.AIR, CENTER.above());
        helper.succeed();
    }

    /** Builds a line by clicking the end of the last wire each time, and looks back at the source all the time. */
    static void continuesALine(GameTestHelper helper) {
        BlockPos source = CENTER.south(4);
        NetworkTests.source(helper, source);
        var sequence = helper.startSequence();
        for (int i = 0; i < 5; i++) {
            BlockPos last = source.north(i);
            sequence.thenExecuteAfter(NetworkTests.SETTLE, () -> {
                click(helper, ModBlocks.WIRE.get(), last, Direction.NORTH, Direction.SOUTH);
                helper.assertBlockProperty(last.north(), StraightWiringBlock.FACING, Direction.NORTH);
            });
        }
        sequence.thenExecuteAfter(NetworkTests.SETTLE, () -> {
            NetworkTests.assertEnergized(helper, source.north(5), true);
            // Nothing connects to the side of a wire, so only the direction of the player counts.
            click(helper, ModBlocks.WIRE.get(), source.north(2), Direction.EAST, Direction.SOUTH);
            assertEnd(helper, source.north(2).east(), Direction.NORTH, "beside a line");
        }).thenSucceed();
    }

    /** Only a Booster has to know where the power comes from. */
    static void connectsToALineWithoutPower(GameTestHelper helper) {
        BlockPos toggle = CENTER.south(2);
        NetworkTests.source(helper, CENTER.south(3));
        helper.setBlock(toggle, ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.UP));
        NetworkTests.wire(helper, CENTER.south(), Direction.NORTH);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    click(helper, ModBlocks.WIRE.get(), CENTER.south(), Direction.NORTH, Direction.EAST);
                    assertEnd(helper, CENTER, Direction.SOUTH, "at the end of a line without power");
                    helper.setBlock(CENTER, Blocks.AIR);
                    click(helper, ModBlocks.BOOSTER.get(), CENTER.south(), Direction.NORTH, Direction.EAST);
                    assertEnd(helper, CENTER, Direction.WEST, "booster at the end of a line without power");
                    helper.setBlock(CENTER, Blocks.AIR);
                    helper.setBlock(toggle, helper.getBlockState(toggle).setValue(SwitchBlock.ON, true));
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    click(helper, ModBlocks.BOOSTER.get(), CENTER.south(), Direction.NORTH, Direction.EAST);
                    assertEnd(helper, CENTER, Direction.SOUTH, "booster at the end of a line with power");
                })
                .thenSucceed();
    }

    /** The player clicks the floor in front of the end of a line. If they click a source, that one wins. */
    static void connectsNextToTheClickedBlock(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        NetworkTests.source(helper, CENTER.west());
        click(helper, ModBlocks.WIRE.get(), CENTER.below(), Direction.UP, Direction.DOWN);
        assertEnd(helper, CENTER, Direction.WEST, "on the floor next to a source");

        helper.setBlock(CENTER, Blocks.AIR);
        NetworkTests.source(helper, CENTER.south());
        click(helper, ModBlocks.WIRE.get(), CENTER.below(), Direction.UP, Direction.NORTH);
        assertEnd(helper, CENTER, Direction.SOUTH, "on the floor between two sources, coming from the south");

        helper.setBlock(CENTER, Blocks.AIR);
        click(helper, ModBlocks.WIRE.get(), CENTER.west(), Direction.EAST, Direction.NORTH);
        assertEnd(helper, CENTER, Direction.WEST, "between two sources, clicking the one in the west");
        helper.succeed();
    }

    /** Power can leave an outlet on every side, no matter where it arrives right now. */
    static void connectsToEverySideOfAnOutlet(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
        for (Direction side : Direction.values()) {
            click(helper, ModBlocks.WIRE.get(), CENTER, side, side.getClockWise(side.getAxis() == Direction.Axis.Y ? Direction.Axis.X : Direction.Axis.Y));
            assertEnd(helper, CENTER.relative(side), side.getOpposite(), "at side " + side);
        }
        helper.succeed();
    }

    /** A corner on the floor does not lead into the floor, and prefers a block that power can flow to or from. */
    static void cornerLeadsToAUsefulSide(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        NetworkTests.source(helper, CENTER.south());
        float right = Direction.NORTH.toYRot() + 20;
        click(helper, new ItemStack(ModBlocks.WIRE_CORNER.get()), CENTER.south(), Direction.NORTH, right, 60);
        helper.assertBlockProperty(CENTER, CornerWiringBlock.BEND, WireBend.SOUTH_TO_EAST);

        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER.west(), ModBlocks.OUTLET.get());
        click(helper, new ItemStack(ModBlocks.WIRE_CORNER.get()), CENTER.south(), Direction.NORTH, right, 60);
        helper.assertBlockProperty(CENTER, CornerWiringBlock.BEND, WireBend.SOUTH_TO_WEST);

        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER.west(), Blocks.STONE);
        helper.setBlock(CENTER.east(), Blocks.STONE);
        helper.setBlock(CENTER.above(), Blocks.STONE);
        click(helper, new ItemStack(ModBlocks.WIRE_CORNER.get()), CENTER.south(), Direction.NORTH, right, 60);
        helper.assertBlockProperty(CENTER, CornerWiringBlock.BEND, WireBend.SOUTH_TO_DOWN);

        // From an outlet back to a generator that does not burn.
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER.south(), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
        helper.setBlock(CENTER.east(), Blocks.AIR);
        helper.setBlock(CENTER.west(), ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        click(helper, new ItemStack(ModBlocks.WIRE_CORNER.get()), CENTER.south(), Direction.NORTH, right, 60);
        helper.assertBlockProperty(CENTER, CornerWiringBlock.BEND, WireBend.SOUTH_TO_WEST);
        helper.succeed();
    }
}
