package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** How far power travels, and the booster. */
final class RangeTests {
    private static final BlockPos SOURCE = new BlockPos(1, 2, 8);

    private RangeTests() {
    }

    /** Changes the range in the whole dimension until the next test starts. The test has to run alone. */
    static void setRange(GameTestHelper helper, int range) {
        NetworkTests.network(helper).useSettings(PowerSettings.defaults().withMaxRange(range));
    }

    private static BlockState booster(Direction output) {
        return ModBlocks.BOOSTER.get().defaultBlockState().setValue(StraightWiringBlock.FACING, output);
    }

    /** Builds a source and a line of wires that winds through the test area. Returns the positions of the wires. */
    private static List<BlockPos> longLine(GameTestHelper helper, int length) {
        List<BlockPos> path = new ArrayList<>();
        BlockPos pos = new BlockPos(1, 1, 1);
        Direction alongX = Direction.EAST;
        Direction alongZ = Direction.SOUTH;
        // The source, the wires and one more position that the last wire leads to.
        while (path.size() < length + 2) {
            path.add(pos);
            if (isInside(pos.relative(alongX).getX())) {
                pos = pos.relative(alongX);
            } else {
                alongX = alongX.getOpposite();
                if (isInside(pos.relative(alongZ).getZ())) {
                    pos = pos.relative(alongZ);
                } else {
                    alongZ = alongZ.getOpposite();
                    pos = pos.above();
                }
            }
        }
        NetworkTests.source(helper, path.getFirst());
        for (int i = 1; i <= length; i++) {
            Direction input = direction(path.get(i), path.get(i - 1));
            Direction output = direction(path.get(i), path.get(i + 1));
            if (input == output.getOpposite()) {
                NetworkTests.wire(helper, path.get(i), output);
            } else {
                helper.setBlock(path.get(i), ModBlocks.WIRE_CORNER.get().defaultBlockState()
                        .setValue(CornerWiringBlock.BEND, WireBend.of(input, output)));
            }
        }
        return path.subList(1, length + 1);
    }

    private static boolean isInside(int coordinate) {
        return coordinate >= 1 && coordinate <= 14;
    }

    private static Direction direction(BlockPos from, BlockPos to) {
        return Direction.getApproximateNearest(Vec3.atLowerCornerOf(to.subtract(from)));
    }

    /** Checks that the first {@code count} wires have power and all others do not. */
    private static void assertEnergizedUpTo(GameTestHelper helper, List<BlockPos> wires, int count) {
        for (int i = 0; i < wires.size(); i++) {
            NetworkTests.assertEnergized(helper, wires.get(i), i < count);
        }
    }

    static void lineEndsAtTheRange(GameTestHelper helper) {
        setRange(helper, 8);
        BlockPos otherSource = SOURCE.above(3);
        NetworkTests.source(helper, SOURCE);
        NetworkTests.row(helper, SOURCE, Direction.EAST, 8);
        helper.setBlock(SOURCE.east(9), ModBlocks.OUTLET.get());
        NetworkTests.source(helper, otherSource);
        NetworkTests.row(helper, otherSource, Direction.EAST, 9);
        helper.setBlock(otherSource.east(10), ModBlocks.OUTLET.get());
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertRow(helper, SOURCE, Direction.EAST, 1, 8, true);
                    helper.assertBlockProperty(SOURCE.east(9), OutletBlock.POWERED, true);
                    NetworkTests.assertRow(helper, otherSource, Direction.EAST, 1, 8, true);
                    NetworkTests.assertRow(helper, otherSource, Direction.EAST, 9, 9, false);
                    helper.assertBlockProperty(otherSource.east(10), OutletBlock.POWERED, false);
                    // The new range takes effect without any other change.
                    setRange(helper, 9);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertRow(helper, otherSource, Direction.EAST, 9, 9, true);
                    helper.assertBlockProperty(otherSource.east(10), OutletBlock.POWERED, true);
                })
                .thenSucceed();
    }

    static void boosterRestoresTheRange(GameTestHelper helper) {
        setRange(helper, 8);
        List<BlockPos> line = longLine(helper, 20);
        BlockPos ninth = line.get(8);
        Direction output = helper.getBlockState(ninth).getValue(StraightWiringBlock.FACING);
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    assertEnergizedUpTo(helper, line, 8);
                    helper.setBlock(ninth, booster(output));
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    assertEnergizedUpTo(helper, line, 8 + 1 + 8);
                })
                .thenSucceed();
    }

    static void reversedBoosterBlocksTheLine(GameTestHelper helper) {
        NetworkTests.source(helper, SOURCE);
        NetworkTests.row(helper, SOURCE, Direction.EAST, 5);
        helper.setBlock(SOURCE.east(3), booster(Direction.WEST));
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            NetworkTests.assertRow(helper, SOURCE, Direction.EAST, 1, 2, true);
            NetworkTests.assertRow(helper, SOURCE, Direction.EAST, 3, 5, false);
            helper.succeed();
        });
    }

    static void noLimit(GameTestHelper helper) {
        setRange(helper, 0);
        List<BlockPos> line = longLine(helper, 200);
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            assertEnergizedUpTo(helper, line, 200);
            helper.succeed();
        });
    }

    static void defaultIs64Wires(GameTestHelper helper) {
        List<BlockPos> line = longLine(helper, 70);
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            assertEnergizedUpTo(helper, line, 64);
            helper.succeed();
        });
    }

    static void junctionCountsLikeAWire(GameTestHelper helper) {
        NetworkTests.source(helper, SOURCE);
        NetworkTests.row(helper, SOURCE, Direction.EAST, 3);
        BlockPos junction = SOURCE.east(2);
        helper.setBlock(junction, ModBlocks.WIRE_JUNCTION.get().defaultBlockState()
                .setValue(JunctionWiringBlock.FACING, Direction.WEST));
        helper.runAfterDelay(NetworkTests.SETTLE, () -> {
            helper.assertValueEqual(NetworkTests.network(helper).hops(helper.absolutePos(junction)), 2, "hops of the junction");
            helper.assertValueEqual(NetworkTests.network(helper).hops(helper.absolutePos(junction.east())), 3, "hops behind it");
            helper.succeed();
        });
    }

    static void boosterPointsWhereThePlayerLooks(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.BOOSTER.get()), pos, look);
            helper.assertBlockProperty(pos, StraightWiringBlock.FACING, look);
        }
        helper.succeed();
    }
}
