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

/** Wires connect to a block that delivers power, no matter where the player looks. */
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

    private static void assertInput(GameTestHelper helper, BlockPos pos, Direction input, String what) {
        BlockState state = helper.getBlockState(pos);
        helper.assertTrue(state.getBlock() instanceof WiringBlock, what + ": nothing was placed");
        helper.assertValueEqual(Faces.directions(((WiringBlock) state.getBlock()).describeNode(state).inputs()),
                Set.of(input), what);
    }

    /** Clicks all sides of a source while looking into all directions. */
    static void connectsToASource(GameTestHelper helper) {
        NetworkTests.source(helper, CENTER);
        for (WiringBlock wire : WIRES) {
            for (Direction side : Direction.values()) {
                for (Direction look : Direction.values()) {
                    helper.setBlock(CENTER.relative(side), Blocks.AIR);
                    click(helper, wire, CENTER, side, look);
                    assertInput(helper, CENTER.relative(side), side.getOpposite(), wire + " at " + side + " looking " + look);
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

    /** Only a burning generator counts, and it lets a wire be placed instead of showing its fuel. */
    static void connectsToABurningGenerator(GameTestHelper helper) {
        BlockState generator = ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.SOUTH);
        BlockPos east = CENTER.east();
        helper.setBlock(CENTER, generator);
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.EAST, Direction.WEST);
        assertInput(helper, east, Direction.EAST, "next to a cold generator");

        helper.setBlock(east, Blocks.AIR);
        helper.setBlock(CENTER, generator.setValue(CoalGeneratorBlock.LIT, true));
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.EAST, Direction.WEST);
        assertInput(helper, east, Direction.WEST, "next to a burning generator");
        // No power comes out at the front.
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.SOUTH, Direction.NORTH);
        assertInput(helper, CENTER.south(), Direction.SOUTH, "at the front of a burning generator");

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
            // The side of a wire delivers nothing, so only the direction of the player counts.
            click(helper, ModBlocks.WIRE.get(), source.north(2), Direction.EAST, Direction.SOUTH);
            assertInput(helper, source.north(2).east(), Direction.NORTH, "beside a line");
        }).thenSucceed();
    }

    static void ignoresALineWithoutPower(GameTestHelper helper) {
        BlockPos toggle = CENTER.south(2);
        NetworkTests.source(helper, CENTER.south(3));
        helper.setBlock(toggle, ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.UP));
        NetworkTests.wire(helper, CENTER.south(), Direction.NORTH);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    click(helper, ModBlocks.WIRE.get(), CENTER.south(), Direction.NORTH, Direction.EAST);
                    assertInput(helper, CENTER, Direction.WEST, "at the end of a line without power");
                    helper.setBlock(CENTER, Blocks.AIR);
                    helper.setBlock(toggle, helper.getBlockState(toggle).setValue(SwitchBlock.ON, true));
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    click(helper, ModBlocks.WIRE.get(), CENTER.south(), Direction.NORTH, Direction.EAST);
                    assertInput(helper, CENTER, Direction.SOUTH, "at the end of a line with power");
                })
                .thenSucceed();
    }

    /** The player clicks the floor in front of the end of a line. If they click a source, that one wins. */
    static void findsPowerNextToTheClickedBlock(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        NetworkTests.source(helper, CENTER.west());
        click(helper, ModBlocks.WIRE.get(), CENTER.below(), Direction.UP, Direction.DOWN);
        assertInput(helper, CENTER, Direction.WEST, "on the floor next to a source");

        helper.setBlock(CENTER, Blocks.AIR);
        NetworkTests.source(helper, CENTER.south());
        click(helper, ModBlocks.WIRE.get(), CENTER.below(), Direction.UP, Direction.NORTH);
        assertInput(helper, CENTER, Direction.SOUTH, "on the floor between two sources, coming from the south");

        helper.setBlock(CENTER, Blocks.AIR);
        click(helper, ModBlocks.WIRE.get(), CENTER.west(), Direction.EAST, Direction.NORTH);
        assertInput(helper, CENTER, Direction.WEST, "between two sources, clicking the one in the west");
        helper.succeed();
    }

    /** A wire connects to the sides of an outlet that power leaves through, and not to the others. */
    static void connectsToTheOutputsOfAnOutlet(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
        NetworkTests.source(helper, CENTER.west());
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            click(helper, ModBlocks.WIRE.get(), CENTER, Direction.EAST, Direction.NORTH);
            assertInput(helper, CENTER.east(), Direction.WEST, "at the output");
            click(helper, ModBlocks.WIRE.get(), CENTER, Direction.UP, Direction.NORTH);
            assertInput(helper, CENTER.above(), Direction.SOUTH, "at a side without power");
            helper.succeed();
        });
    }

    /** A corner on the floor does not lead into the floor, and prefers a block that takes the power. */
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
        helper.succeed();
    }
}
