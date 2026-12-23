package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ExteriorWallLampBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** The outlet and the lamp in front of it. */
final class OutletTests {
    private static final BlockPos SOURCE = new BlockPos(2, 4, 8);
    private static final BlockPos OUTLET = SOURCE.east(4);
    /** Enough for the network, the outlet and the lamp to react to a change. */
    private static final int SETTLE = NetworkTests.SETTLE;

    private OutletTests() {
    }

    private static void outlet(GameTestHelper helper, BlockPos pos, Direction front) {
        helper.setBlock(pos, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, front));
    }

    private static void lamp(GameTestHelper helper, BlockPos pos) {
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.LAMP.get()), pos, Direction.NORTH);
        helper.assertBlockPresent(ModBlocks.LAMP.get(), pos);
    }

    private static void assertPowered(GameTestHelper helper, boolean expected) {
        helper.assertBlockProperty(OUTLET, OutletBlock.POWERED, expected);
    }

    private static void assertLit(GameTestHelper helper, BlockPos pos, boolean expected) {
        helper.assertBlockProperty(pos, LampBlock.LIT, expected);
        helper.assertValueEqual(helper.getBlockState(pos).getLightEmission(helper.getLevel(), helper.absolutePos(pos)),
                expected ? 15 : 0, "light level");
    }

    /** A source, three wires and an outlet with its front to the given side. */
    private static void line(GameTestHelper helper, Direction front) {
        NetworkTests.source(helper, SOURCE);
        NetworkTests.row(helper, SOURCE, Direction.EAST, 3);
        outlet(helper, OUTLET, front);
    }

    /** Turns an outlet with lamps around it. The lamps that are not in front of it do not even count as load. */
    static void lightsOnlyTheLampInFront(GameTestHelper helper) {
        List<Direction> sides = Stream.of(Direction.values()).filter(side -> side != Direction.WEST).toList();
        line(helper, Direction.UP);
        for (Direction side : sides) {
            lamp(helper, OUTLET.relative(side));
            assertLit(helper, OUTLET.relative(side), false);
        }
        var sequence = helper.startSequence();
        for (Direction front : sides) {
            sequence.thenExecute(() -> outlet(helper, OUTLET, front)).thenExecuteAfter(SETTLE, () -> {
                assertPowered(helper, true);
                for (Direction side : sides) {
                    assertLit(helper, OUTLET.relative(side), side == front);
                }
                helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)).load(), 10L, "load");
            });
        }
        // A new lamp at the side stays dark too.
        BlockPos atTheSide = OUTLET.relative(sides.getFirst());
        sequence.thenExecute(() -> {
            helper.setBlock(atTheSide, Blocks.AIR);
            lamp(helper, atTheSide);
            assertLit(helper, atTheSide, false);
        }).thenExecuteAfter(SETTLE, () -> {
            assertLit(helper, atTheSide, false);
            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)).load(), 10L, "load");
        }).thenSucceed();
    }

    /** For each side of the outlet: a source there powers it unless that side is the front. */
    static void takesPowerOnAllSidesButTheFront(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            for (Direction side : Direction.values()) {
                BlockPos wire = OUTLET.relative(side);
                sequence.thenExecute(() -> {
                    outlet(helper, OUTLET, front);
                    NetworkTests.source(helper, wire.relative(side));
                    NetworkTests.wire(helper, wire, side.getOpposite());
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, side != front);
                    helper.setBlock(wire.relative(side), Blocks.AIR);
                    helper.setBlock(wire, Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> assertPowered(helper, false));
            }
        }
        sequence.thenSucceed();
    }

    /** For each front and each side with power: which of the wires around the outlet get power. */
    static void passesPowerToAllOtherSides(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            for (Direction side : Direction.values()) {
                sequence.thenExecute(() -> {
                    outlet(helper, OUTLET, front);
                    for (Direction output : Direction.values()) {
                        NetworkTests.wire(helper, OUTLET.relative(output), output);
                    }
                    NetworkTests.source(helper, OUTLET.relative(side));
                }).thenExecuteAfter(SETTLE, () -> {
                    for (Direction output : Direction.values()) {
                        if (output != side) {
                            NetworkTests.assertEnergized(helper, OUTLET.relative(output), side != front);
                        }
                    }
                });
            }
        }
        sequence.thenSucceed();
    }

    /** Power from the right side runs the lamp in front, and what is left also runs a lamp at the wires above the outlet. */
    static void passesTheRemainingPowerUp(GameTestHelper helper) {
        BlockPos right = OUTLET.north();
        BlockPos above = OUTLET.above();
        BlockPos lampInFront = OUTLET.east();
        BlockPos lampAbove = above.above().east();
        outlet(helper, OUTLET, Direction.EAST);
        PowerLimitTests.burningGenerator(helper, right.north(2));
        NetworkTests.row(helper, right.north(2), Direction.SOUTH, 1);
        NetworkTests.wire(helper, right, Direction.SOUTH);
        helper.setBlock(above, ModBlocks.WIRE_JUNCTION.get());
        helper.setBlock(above.above(), ModBlocks.WIRE_JUNCTION.get());
        helper.setBlock(lampAbove, ModBlocks.EXTERIOR_WALL_LAMP.get().defaultBlockState()
                .setValue(ExteriorWallLampBlock.FACING, Direction.EAST));
        lamp(helper, lampInFront);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    assertLit(helper, lampInFront, true);
                    helper.assertBlockProperty(lampAbove, ExteriorWallLampBlock.LIT, true);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(above)),
                            new Circuit(100, 20, true), "circuit");
                    helper.setBlock(right, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    assertLit(helper, lampInFront, false);
                    helper.assertBlockProperty(lampAbove, ExteriorWallLampBlock.LIT, false);
                })
                .thenSucceed();
    }

    /** The direction follows the supply when that moves to the other side. */
    static void changesDirection(GameTestHelper helper) {
        BlockPos west = OUTLET.west();
        BlockPos east = OUTLET.east();
        outlet(helper, OUTLET, Direction.NORTH);
        NetworkTests.source(helper, west);
        NetworkTests.wire(helper, east, Direction.EAST);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, east, true);
                    NetworkTests.wire(helper, west, Direction.WEST);
                    NetworkTests.source(helper, east);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    NetworkTests.assertEnergized(helper, west, true);
                    helper.setBlock(east, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    NetworkTests.assertEnergized(helper, west, false);
                })
                .thenSucceed();
    }

    static void rowOfOutlets(GameTestHelper helper) {
        NetworkTests.source(helper, SOURCE);
        for (int i = 1; i <= 5; i++) {
            outlet(helper, SOURCE.east(i), Direction.NORTH);
        }
        BlockPos lamp = SOURCE.east(5).north();
        lamp(helper, lamp);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, lamp, true);
                    helper.setBlock(SOURCE, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertLit(helper, lamp, false))
                .thenSucceed();
    }

    static void followsTheWire(GameTestHelper helper) {
        line(helper, Direction.NORTH);
        BlockPos lamp = OUTLET.north();
        lamp(helper, lamp);
        BlockPos wire = SOURCE.east(2);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, lamp, true);
                    helper.destroyBlock(wire);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    assertLit(helper, lamp, false);
                    NetworkTests.wire(helper, wire, Direction.EAST);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    assertLit(helper, lamp, true);
                })
                .thenSucceed();
    }

    static void lampNeedsAnOutlet(GameTestHelper helper) {
        line(helper, Direction.NORTH);
        BlockPos onOutlet = OUTLET.north();
        BlockPos onWire = SOURCE.east(2).above();
        BlockPos onSource = SOURCE.above();
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    lamp(helper, onOutlet);
                    assertLit(helper, onOutlet, true);
                    lamp(helper, onWire);
                    lamp(helper, onSource);
                    helper.setBlock(onWire.above(), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, onWire, false);
                    assertLit(helper, onSource, false);
                    helper.destroyBlock(OUTLET);
                    assertLit(helper, onOutlet, false);
                })
                .thenSucceed();
    }

    static void lampBetweenTwoOutlets(GameTestHelper helper) {
        line(helper, Direction.EAST);
        BlockPos lamp = OUTLET.east();
        BlockPos otherOutlet = lamp.east();
        BlockPos otherSource = otherOutlet.east();
        lamp(helper, lamp);
        outlet(helper, otherOutlet, Direction.WEST);
        NetworkTests.source(helper, otherSource);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertLit(helper, lamp, true);
                    helper.setBlock(SOURCE, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    assertLit(helper, lamp, true);
                    helper.setBlock(otherSource, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertLit(helper, lamp, false))
                .thenSucceed();
    }

    /** What a world looks like if the supply disappeared while the outlet was not loaded, or after a command. */
    static void correctsAWrongState(GameTestHelper helper) {
        BlockPos lamp = OUTLET.north();
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.POWERED, true));
        lamp(helper, lamp);
        assertLit(helper, lamp, true);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    assertLit(helper, lamp, false);
                    // The same again for an outlet that is already known to the network.
                    helper.setBlock(OUTLET, helper.getBlockState(OUTLET).setValue(OutletBlock.POWERED, true));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    line(helper, Direction.NORTH);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    helper.setBlock(OUTLET, helper.getBlockState(OUTLET).setValue(OutletBlock.POWERED, false));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    assertLit(helper, lamp, true);
                })
                .thenSucceed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.OUTLET.get()), pos, look);
            helper.assertBlockProperty(pos, OutletBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }
}
