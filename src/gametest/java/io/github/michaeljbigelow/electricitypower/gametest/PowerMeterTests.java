package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MeterConnections;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.wiring.WireEnd;
import io.github.michaeljbigelow.electricitypower.wiring.WirePlan;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Power Meter: what it shows, and that no more than two wires connect to it. */
final class PowerMeterTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final BlockPos SOURCE = new BlockPos(2, 3, 8);
    private static final BlockPos METER = SOURCE.east(2);
    private static final BlockPos OUTLET = METER.east(2);
    private static final BlockPos SECOND_OUTLET = OUTLET.east();
    private static final BlockPos CENTER = new BlockPos(7, 4, 7);

    private PowerMeterTests() {
    }

    private static void meter(GameTestHelper helper, BlockPos pos, Direction front) {
        helper.setBlock(pos, ModBlocks.POWER_METER.get().defaultBlockState().setValue(PowerMeterBlock.FACING, front));
    }

    private static void outlet(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
    }

    /** Right-clicks the side of a block with a block in the hand, like a player who looks into the given direction. */
    private static void click(GameTestHelper helper, Block block, BlockPos clicked, Direction side, Direction look) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        player.setYRot(look.toYRot());
        player.setYHeadRot(look.toYRot());
        BlockPos absolute = helper.absolutePos(clicked);
        helper.useBlock(clicked, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
    }

    private static void assertShows(GameTestHelper helper, BlockPos pos, String reading, Status status) {
        PowerMeterBlockEntity meter = helper.getBlockEntity(pos, PowerMeterBlockEntity.class);
        helper.assertValueEqual(meter.reading().getString(), reading, "reading");
        helper.assertValueEqual(meter.status(), status, "status");
    }

    private static void assertConnected(GameTestHelper helper, BlockPos pos, Direction... sides) {
        BlockState state = helper.getBlockState(pos);
        Set<Direction> expected = EnumSet.noneOf(Direction.class);
        expected.addAll(List.of(sides));
        helper.assertValueEqual(state.getValue(PowerMeterBlock.CONNECTIONS).directions(state.getValue(PowerMeterBlock.FACING)),
                expected, "connected sides");
    }

    /** A generator, a wire, the meter, a wire and two outlets with the front in the north. */
    private static void line(GameTestHelper helper) {
        helper.setBlock(SOURCE, ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        helper.getBlockEntity(SOURCE, CoalGeneratorBlockEntity.class)
                .addFuel(new ItemStack(Items.COAL), helper.makeMockPlayer(GameType.SURVIVAL));
        NetworkTests.wire(helper, SOURCE.east(), Direction.EAST);
        meter(helper, METER, Direction.NORTH);
        NetworkTests.wire(helper, METER.east(), Direction.EAST);
        outlet(helper, OUTLET);
        outlet(helper, SECOND_OUTLET);
    }

    /** Lamps before the meter do not count, and the display follows every change. */
    static void showsTheFlow(GameTestHelper helper) {
        meter(helper, METER, Direction.NORTH);
        assertShows(helper, METER, "0 W", Status.NO_POWER);
        line(helper);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "0 W", Status.DELIVERED);
                    helper.setBlock(SECOND_OUTLET.north(), ModBlocks.LAMP.get());
                    helper.setBlock(OUTLET.north(), ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "20 W", Status.DELIVERED);
                    outlet(helper, SOURCE.west());
                    helper.setBlock(SOURCE.west().north(), ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(METER)).load(), 30L, "load");
                    assertShows(helper, METER, "20 W", Status.DELIVERED);
                    helper.setBlock(SECOND_OUTLET.north(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "10 W", Status.DELIVERED);
                    helper.destroyBlock(METER.east());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "0 W", Status.DELIVERED);
                    helper.destroyBlock(METER.west());
                })
                .thenExecuteAfter(SETTLE, () -> assertShows(helper, METER, "0 W", Status.NO_POWER))
                .thenSucceed();
    }

    /** Nothing runs during an overload, so nothing flows. */
    static void showsAnOverload(GameTestHelper helper) {
        line(helper);
        NetworkTests.network(helper).useSettings(lampLoad(60));
        helper.setBlock(SECOND_OUTLET.north(), ModBlocks.LAMP.get());
        helper.setBlock(OUTLET.north(), ModBlocks.LAMP.get());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "0 W", Status.OVERLOAD);
                    helper.setBlock(SECOND_OUTLET.north(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertShows(helper, METER, "60 W", Status.DELIVERED))
                .thenSucceed();
    }

    static void worksWithoutLimits(GameTestHelper helper) {
        line(helper);
        NetworkTests.network(helper).useSettings(lampLoad(60).withoutLimits());
        helper.setBlock(SECOND_OUTLET.north(), ModBlocks.LAMP.get());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "60 W", Status.DELIVERED);
                    helper.setBlock(OUTLET.north(), ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, METER, "120 W", Status.DELIVERED);
                    helper.assertBlockProperty(OUTLET, OutletBlock.POWERED, true);
                    helper.assertBlockProperty(OUTLET, OutletBlock.OVERLOADED, false);
                })
                .thenSucceed();
    }

    private static PowerSettings lampLoad(int watts) {
        PowerSettings settings = PowerSettings.defaults();
        return new PowerSettings(settings.maxRange(), settings.limits(), settings.coalGeneratorSupply(), watts,
                settings.smallWindTurbineSupply(), settings.largeWindTurbineSupply(), settings.portableReactorSupply(),
                settings.washingMachineLoad(), settings.microwaveLoad(),
                settings.chargingStationLoad(), settings.uvLightLoad(), settings.recessedLightLoad(),
                settings.exteriorWallLampLoad(), settings.solarPanelSupply(), settings.powerBankSupply(),
                settings.powerBankCapacity(), settings.vintageTvLoad(), settings.vcrLoad(), settings.vintageRadioLoad(),
                settings.computerLoad(), settings.printerLoad(),
                settings.electricFireplaceLoad(), settings.ceilingFanLoad(), settings.chandelierLoad(),
                settings.doorbellLoad(), settings.teleporterLoad(), settings.motionSensorLoadPerBlock(),
                settings.variablePistonLoad(), settings.energyConverterLimit(), settings.fePerWatt());
    }

    /** For each pair of sides: power gets from one to the other, unless one of them is the front. */
    static void connectsOnFiveSides(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction front : List.of(Direction.NORTH, Direction.EAST)) {
            for (Direction in : Direction.values()) {
                for (Direction out : Direction.values()) {
                    if (in == out) {
                        continue;
                    }
                    sequence.thenExecute(() -> {
                        meter(helper, CENTER, front);
                        NetworkTests.source(helper, CENTER.relative(in));
                        click(helper, ModBlocks.WIRE.get(), CENTER, out, out.getAxis().isHorizontal() ? out.getOpposite() : Direction.NORTH);
                    }).thenExecuteAfter(SETTLE, () -> {
                        NetworkTests.assertEnergized(helper, CENTER, in != front);
                        NetworkTests.assertEnergized(helper, CENTER.relative(out), in != front && out != front);
                        for (BlockPos pos : List.of(CENTER, CENTER.relative(in), CENTER.relative(out))) {
                            helper.setBlock(pos, Blocks.AIR);
                        }
                    });
                }
            }
        }
        sequence.thenSucceed();
    }

    static void takesOnlyTwoWires(GameTestHelper helper) {
        meter(helper, CENTER, Direction.NORTH);
        assertConnected(helper, CENTER);
        // The player looks along the wall, so that only the meter can be the reason for the direction of a wire.
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.UP, Direction.EAST);
        assertConnected(helper, CENTER, Direction.UP);
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.SOUTH, Direction.EAST);
        assertConnected(helper, CENTER, Direction.UP, Direction.SOUTH);
        // The third wire is not turned towards the meter.
        click(helper, ModBlocks.WIRE.get(), CENTER, Direction.DOWN, Direction.EAST);
        helper.assertBlockPresent(ModBlocks.WIRE.get(), CENTER.below());
        assertConnected(helper, CENTER, Direction.UP, Direction.SOUTH);
        // Not even a wire that already has an end there gets power.
        NetworkTests.wire(helper, CENTER.east(), Direction.EAST);
        NetworkTests.source(helper, CENTER.above(2));
        assertConnected(helper, CENTER, Direction.UP, Direction.SOUTH);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, CENTER, true);
                    NetworkTests.assertEnergized(helper, CENTER.south(), true);
                    NetworkTests.assertEnergized(helper, CENTER.below(), false);
                    NetworkTests.assertEnergized(helper, CENTER.east(), false);
                    // It takes the place of one that is gone.
                    helper.destroyBlock(CENTER.south());
                    assertConnected(helper, CENTER, Direction.UP, Direction.EAST);
                })
                .thenExecuteAfter(SETTLE, () -> NetworkTests.assertEnergized(helper, CENTER.east(), true))
                .thenSucceed();
    }

    /** The clicked block comes first, and the display always faces the player. */
    static void isPlacedAtTheEndOfALine(GameTestHelper helper) {
        NetworkTests.wire(helper, CENTER.above(), Direction.UP);
        NetworkTests.wire(helper, CENTER.below(), Direction.UP);
        NetworkTests.wire(helper, CENTER.east(), Direction.EAST);
        click(helper, ModBlocks.POWER_METER.get(), CENTER.east(), Direction.WEST, Direction.SOUTH);
        helper.assertBlockProperty(CENTER, PowerMeterBlock.FACING, Direction.NORTH);
        BlockState state = helper.getBlockState(CENTER);
        Set<Direction> connected = state.getValue(PowerMeterBlock.CONNECTIONS).directions(Direction.NORTH);
        helper.assertValueEqual(connected.size(), MeterConnections.MAX, "number of connections");
        helper.assertTrue(connected.contains(Direction.EAST), "The clicked wire should be connected, not only " + connected);
        helper.succeed();
    }

    static void connectsAfterACommand(GameTestHelper helper) {
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, CENTER.relative(side), side);
        }
        meter(helper, CENTER, Direction.WEST);
        BlockState state = helper.getBlockState(CENTER);
        helper.assertTrue(state.getValue(PowerMeterBlock.CONNECTIONS).isFull(), "Two of the wires should be connected: " + state);
        helper.succeed();
    }

    private static WireEnd end(GameTestHelper helper, BlockPos pos, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        return WireEnd.clicked(helper.getLevel(), absolute, side, Vec3.atCenterOf(absolute).relative(side, 0.5));
    }

    static void connectsToTheWireTool(GameTestHelper helper) {
        meter(helper, CENTER, Direction.NORTH);
        helper.assertValueEqual(WirePlan.check(helper.getLevel(), end(helper, CENTER, Direction.NORTH)),
                WirePlan.Problem.NO_CONNECTION, "problem at the front");
        for (Direction side : List.of(Direction.UP, Direction.WEST)) {
            helper.assertTrue(WirePlan.check(helper.getLevel(), end(helper, CENTER, side)) == null, "A line can start at " + side);
            NetworkTests.wire(helper, CENTER.relative(side), side);
        }
        helper.assertValueEqual(WirePlan.check(helper.getLevel(), end(helper, CENTER, Direction.EAST)),
                WirePlan.Problem.NO_CONNECTION, "problem with a third wire");
        helper.succeed();
    }

    static void canBeTurnedAndMirrored(GameTestHelper helper) {
        BlockState state = ModBlocks.POWER_METER.get().defaultBlockState().setValue(PowerMeterBlock.FACING, Direction.NORTH)
                .setValue(PowerMeterBlock.CONNECTIONS, MeterConnections.TOP_LEFT);
        helper.assertValueEqual(sides(state), Set.of(Direction.UP, Direction.EAST), "sides");
        helper.assertValueEqual(sides(state.rotate(Rotation.CLOCKWISE_90)), Set.of(Direction.UP, Direction.SOUTH), "turned sides");
        for (Mirror mirror : Mirror.values()) {
            BlockState mirrored = state.mirror(mirror);
            helper.assertValueEqual(mirrored.getValue(PowerMeterBlock.FACING), mirror.mirror(Direction.NORTH), "front " + mirror);
            helper.assertValueEqual(sides(mirrored), Set.of(Direction.UP, mirror.mirror(Direction.EAST)), "sides " + mirror);
        }
        helper.succeed();
    }

    private static Set<Direction> sides(BlockState state) {
        return state.getValue(PowerMeterBlock.CONNECTIONS).directions(state.getValue(PowerMeterBlock.FACING));
    }

    static void shortensBigNumbers(GameTestHelper helper) {
        helper.assertValueEqual(PowerMeterBlockEntity.format(9_999), "9999 W", "text");
        helper.assertValueEqual(PowerMeterBlockEntity.format(10_000), "10.0 kW", "text");
        helper.assertValueEqual(PowerMeterBlockEntity.format(12_399), "12.3 kW", "text");
        helper.assertValueEqual(PowerMeterBlockEntity.format(9_999_999), "9999.9 kW", "text");
        helper.assertValueEqual(PowerMeterBlockEntity.format(25_060_000), "25.0 MW", "text");
        helper.succeed();
    }

    /** What the game sends to the players is enough to show the same. */
    static void sendsItsDisplay(GameTestHelper helper) {
        line(helper);
        helper.setBlock(SECOND_OUTLET.north(), ModBlocks.LAMP.get());
        helper.runAfterDelay(SETTLE, () -> {
            PowerMeterBlockEntity meter = helper.getBlockEntity(METER, PowerMeterBlockEntity.class);
            var registries = helper.getLevel().registryAccess();
            var received = new PowerMeterBlockEntity(meter.getBlockPos(), meter.getBlockState());
            received.loadWithComponents(TagValueInput.create(
                    ProblemReporter.DISCARDING, registries, meter.getUpdateTag(registries)));
            helper.assertValueEqual(received.watts(), 10L, "watts");
            helper.assertValueEqual(received.status(), Status.DELIVERED, "status");
            helper.succeed();
        });
    }
}
