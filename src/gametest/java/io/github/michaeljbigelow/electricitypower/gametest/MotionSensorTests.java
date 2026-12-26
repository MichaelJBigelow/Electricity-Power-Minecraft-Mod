package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlock;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.menu.MotionSensorMenu;
import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Motion Sensor and its dialog. */
final class MotionSensorTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    /** After this time, the sensor has looked at least once, and the network has settled. */
    private static final int LOOK = MotionSensorBlockEntity.TICKS_BETWEEN_LOOKS + 1 + SETTLE;
    private static final BlockPos SENSOR = new BlockPos(8, 3, 11);
    /** The shortest time on the dial. */
    private static final SensorSettings SHORT = SensorSettings.DEFAULT.with(Setting.TIME, 1);

    private MotionSensorTests() {
    }

    private static BlockState state(Direction front) {
        return ModBlocks.MOTION_SENSOR.get().defaultBlockState().setValue(MotionSensorBlock.FACING, front);
    }

    private static MotionSensorBlockEntity sensor(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, MotionSensorBlockEntity.class);
    }

    /** Places a sensor that looks to the north, with a wire at each of the four sides that leads away from it. */
    private static void sensorWithWires(GameTestHelper helper, SensorSettings settings) {
        helper.setBlock(SENSOR, state(Direction.NORTH));
        sensor(helper, SENSOR).setSettings(settings);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != Direction.Axis.Z) {
                NetworkTests.wire(helper, SENSOR.relative(side), side);
            }
        }
    }

    /** The same, with power at the back. */
    private static void sensorWithPower(GameTestHelper helper, SensorSettings settings) {
        sensorWithWires(helper, settings);
        NetworkTests.source(helper, SENSOR.south());
    }

    /** Something that only moves when a test moves it. */
    private static Entity stand(GameTestHelper helper, BlockPos pos) {
        Entity stand = helper.spawn(EntityTypes.ARMOR_STAND, pos);
        stand.setNoGravity(true);
        return stand;
    }

    private static void nudge(Entity entity) {
        entity.setPos(entity.position().add(0.1, 0, 0));
    }

    private static void assertOn(GameTestHelper helper, boolean on) {
        helper.assertBlockProperty(SENSOR, MotionSensorBlock.ON, on);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != Direction.Axis.Z) {
                NetworkTests.assertEnergized(helper, SENSOR.relative(side), on);
            }
        }
    }

    private static void wall(GameTestHelper helper, Block block) {
        for (int x = 1; x < 15; x++) {
            for (int y = 0; y < ModGameTests.HEIGHT; y++) {
                helper.setBlock(new BlockPos(x, y, SENSOR.getZ() - 3), block);
            }
        }
    }

    /** The time starts again with every movement. */
    static void staysOnUntilTheTimeIsOver(GameTestHelper helper) {
        sensorWithPower(helper, SHORT);
        Entity stand = stand(helper, SENSOR.north(5));
        helper.startSequence()
                .thenExecuteAfter(3 * LOOK, () -> {
                    assertOn(helper, false);
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenExecuteAfter(SHORT.ticks() - 2 * LOOK, () -> {
                    assertOn(helper, true);
                    nudge(stand);
                })
                .thenExecuteAfter(SHORT.ticks() - LOOK, () -> assertOn(helper, true))
                .thenExecuteAfter(3 * LOOK, () -> assertOn(helper, false))
                .thenSucceed();
    }

    /** Only the armor stand in a test does nothing by itself. Items fall, arrows fly, and players walk. */
    static void detectsPlayersAndObjects(GameTestHelper helper) {
        sensorWithPower(helper, SHORT);
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(SENSOR.north(4)));
        Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
        spectator.setPos(pos);
        helper.getLevel().addFreshEntity(spectator);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(pos);
        helper.startSequence()
                .thenExecuteAfter(2 * LOOK, () -> nudge(spectator))
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, false);
                    spectator.discard();
                    nudge(player);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, true);
                    helper.getLevel().getServer().getPlayerList().remove(player);
                })
                .thenExecuteAfter(SHORT.ticks() + LOOK, () -> {
                    assertOn(helper, false);
                    helper.spawnItem(Items.STICK, Vec3.atCenterOf(SENSOR.north(4).above()));
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenSucceed();
    }

    static void cannotSeeThroughWalls(GameTestHelper helper) {
        sensorWithPower(helper, SHORT);
        wall(helper, Blocks.STONE);
        Entity stand = stand(helper, SENSOR.north(5));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> nudge(stand))
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, false);
                    // What moved behind the wall does not count later.
                    wall(helper, Blocks.AIR);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, false);
                    wall(helper, Blocks.GLASS);
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenExecuteAfter(SHORT.ticks() + LOOK, () -> {
                    assertOn(helper, false);
                    wall(helper, Blocks.STONE);
                    // The head is visible through a hole.
                    helper.setBlock(SENSOR.north(3).above(), Blocks.AIR);
                    helper.setBlock(SENSOR.north(4).above(), Blocks.AIR);
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenSucceed();
    }

    static void seesOnlyWhatIsInFront(GameTestHelper helper) {
        SensorSettings settings = SHORT.with(Setting.FORWARD, 9).with(Setting.UP, 3).with(Setting.DOWN, 3);
        sensorWithPower(helper, settings);
        List<Entity> outside = new ArrayList<>();
        for (BlockPos pos : List.of(SENSOR.south(3), SENSOR.south(2).west(2), SENSOR.east(3), SENSOR.west(3), SENSOR.above(2),
                SENSOR.north(2).east(4), SENSOR.north(2).west(4))) {
            outside.add(stand(helper, pos));
        }
        Entity near = stand(helper, SENSOR.north());
        Entity aside = stand(helper, SENSOR.north(5).east(3));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> outside.forEach(MotionSensorTests::nudge))
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, false);
                    nudge(near);
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenExecuteAfter(settings.ticks() + LOOK, () -> {
                    assertOn(helper, false);
                    near.discard();
                    nudge(aside);
                })
                .thenExecuteAfter(LOOK, () -> assertOn(helper, true))
                .thenSucceed();
    }

    /** Something one block too far away in each direction. Then the range grows by that block. */
    static void rangeHasLimits(GameTestHelper helper) {
        SensorSettings small = SHORT.with(Setting.FORWARD, 4).with(Setting.UP, 1).with(Setting.DOWN, 1);
        sensorWithPower(helper, small);
        // An armor stand is almost two blocks high.
        Entity far = stand(helper, SENSOR.north(5));
        Entity high = stand(helper, SENSOR.north(3).above(2));
        Entity low = stand(helper, SENSOR.north(3).below(3));
        List<Entity> stands = List.of(far, high, low);
        var sequence = helper.startSequence()
                .thenExecuteAfter(LOOK, () -> stands.forEach(MotionSensorTests::nudge))
                .thenExecuteAfter(LOOK, () -> assertOn(helper, false));
        List<Setting> settings = List.of(Setting.FORWARD, Setting.UP, Setting.DOWN);
        for (int i = 0; i < stands.size(); i++) {
            Entity stand = stands.get(i);
            Setting setting = settings.get(i);
            sequence.thenExecute(() -> sensor(helper, SENSOR).setSettings(small.with(setting, small.get(setting) + 1)))
                    .thenExecuteAfter(LOOK, () -> {
                        assertOn(helper, false);
                        nudge(stand);
                    })
                    .thenExecuteAfter(LOOK, () -> {
                        assertOn(helper, true);
                        sensor(helper, SENSOR).setSettings(small);
                    })
                    .thenExecuteAfter(small.ticks() + LOOK, () -> assertOn(helper, false));
        }
        sequence.thenSucceed();
    }

    /** Power at one of the four sides gets through while the sensor is on, but it does not make the sensor work. */
    static void worksOnlyWithPowerAtTheBack(GameTestHelper helper) {
        sensorWithWires(helper, SensorSettings.DEFAULT);
        BlockPos fed = SENSOR.west();
        NetworkTests.wire(helper, fed, Direction.EAST);
        NetworkTests.source(helper, fed.west());
        Entity stand = stand(helper, SENSOR.north(4));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> nudge(stand))
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertBlockProperty(SENSOR, MotionSensorBlock.ON, false);
                    helper.assertValueEqual(sensor(helper, SENSOR).status(helper.getLevel()), Status.NO_POWER, "status");
                    NetworkTests.assertEnergized(helper, SENSOR.east(), false);
                    NetworkTests.source(helper, SENSOR.south());
                })
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertValueEqual(sensor(helper, SENSOR).status(helper.getLevel()), Status.WATCHING, "status");
                    NetworkTests.assertEnergized(helper, SENSOR.east(), false);
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertValueEqual(sensor(helper, SENSOR).status(helper.getLevel()), Status.ON, "status");
                    assertOn(helper, true);
                    helper.setBlock(SENSOR.south(), Blocks.AIR);
                })
                // It does not wait for the next look.
                .thenExecuteAfter(2 * SETTLE, () -> {
                    helper.assertBlockProperty(SENSOR, MotionSensorBlock.ON, false);
                    NetworkTests.assertEnergized(helper, SENSOR.east(), false);
                    NetworkTests.source(helper, SENSOR.south());
                })
                .thenExecuteAfter(LOOK, () -> helper.assertBlockProperty(SENSOR, MotionSensorBlock.ON, false))
                .thenSucceed();
    }

    static void needsMorePowerForABiggerRange(GameTestHelper helper) {
        BlockPos wire = SENSOR.south();
        sensorWithWires(helper, SensorSettings.DEFAULT);
        NetworkTests.wire(helper, wire, Direction.NORTH);
        NetworkTests.source(helper, wire.south());
        Entity stand = stand(helper, SENSOR.north(4));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> {
                    assertLoad(helper, wire, 10);
                    sensor(helper, SENSOR).setSettings(new SensorSettings(1, 16, 8, 8));
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertLoad(helper, wire, 32);
                    sensor(helper, SENSOR).setSettings(new SensorSettings(1, 4, 0, 0));
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertLoad(helper, wire, 4);
                    nudge(stand);
                })
                // While it is on, it does not count twice.
                .thenExecuteAfter(LOOK, () -> {
                    assertOn(helper, true);
                    assertLoad(helper, wire, 4);
                })
                .thenSucceed();
    }

    private static void assertLoad(GameTestHelper helper, BlockPos pos, long load) {
        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(pos)).load(), load, "load");
    }

    /** Ten lamps need all that the generator supplies. */
    static void detectsNothingDuringAnOverload(GameTestHelper helper) {
        BlockPos generator = new BlockPos(8, 4, 4);
        BlockPos pos = generator.south(7);
        PowerLimitTests.burningGenerator(helper, generator);
        List<BlockPos> lamps = PowerLimitTests.outletsWithLamps(helper, generator, 10);
        helper.setBlock(pos, state(Direction.SOUTH));
        Entity stand = stand(helper, pos.south(3));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertValueEqual(sensor(helper, pos).status(helper.getLevel()), Status.OVERLOADED, "status");
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertBlockProperty(pos, MotionSensorBlock.ON, false);
                    helper.destroyBlock(lamps.getFirst());
                })
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertValueEqual(sensor(helper, pos).status(helper.getLevel()), Status.WATCHING, "status");
                    helper.assertBlockProperty(lamps.getLast(), LampBlock.LIT, true);
                    nudge(stand);
                })
                .thenExecuteAfter(LOOK, () -> helper.assertBlockProperty(pos, MotionSensorBlock.ON, true))
                .thenSucceed();
    }

    /** The back is always an input, nothing connects at the front, and the four sides can be anything. */
    static void configToolChangesOnlyTheFourSides(GameTestHelper helper) {
        MotionSensorBlock block = ModBlocks.MOTION_SENSOR.get();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            Direction front = state.getValue(MotionSensorBlock.FACING);
            for (Direction side : Direction.values()) {
                boolean isLocked = side.getAxis() == front.getAxis();
                helper.assertValueEqual(block.faceOptions(state, side), isLocked ? FaceSetting.LOCKED : FaceSetting.ANY,
                        state + " at " + side);
                helper.assertValueEqual(FaceSetting.of(block.describeNode(state), Faces.face(side)),
                        side == front ? FaceSetting.DISABLED : isLocked ? FaceSetting.INPUT : FaceSetting.BOTH, state + " at " + side);
            }
        }
        sensorWithPower(helper, SHORT);
        for (Direction side : List.of(Direction.NORTH, Direction.SOUTH)) {
            for (FaceSetting setting : FaceSetting.values()) {
                helper.assertFalse(FaceWirings.choose(helper.getLevel(), helper.absolutePos(SENSOR), side, setting),
                        setting + " at " + side);
            }
        }
        ConfigToolTests.choose(helper, SENSOR, Direction.EAST, FaceSetting.DISABLED);
        ConfigToolTests.choose(helper, SENSOR, Direction.UP, FaceSetting.INPUT);
        ConfigToolTests.choose(helper, SENSOR, Direction.WEST, FaceSetting.OUTPUT);
        Entity stand = stand(helper, SENSOR.north(4));
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> nudge(stand))
                .thenExecuteAfter(LOOK, () -> {
                    helper.assertBlockProperty(SENSOR, MotionSensorBlock.ON, true);
                    NetworkTests.assertEnergized(helper, SENSOR.east(), false);
                    NetworkTests.assertEnergized(helper, SENSOR.above(), false);
                    NetworkTests.assertEnergized(helper, SENSOR.west(), true);
                    NetworkTests.assertEnergized(helper, SENSOR.below(), true);
                })
                .thenSucceed();
    }

    static void dialogChangesTheSettings(GameTestHelper helper) {
        helper.setBlock(SENSOR, state(Direction.NORTH));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MotionSensorMenu menu = (MotionSensorMenu) ModBlocks.MOTION_SENSOR.get()
                .dialog(helper.getLevel(), helper.absolutePos(SENSOR)).createMenu(1, player.getInventory(), player);
        helper.assertValueEqual(menu.settings(), SensorSettings.DEFAULT, "settings at first");
        helper.assertValueEqual(menu.status(), Status.NO_POWER, "status");
        for (Setting setting : Setting.values()) {
            for (int value : new int[] {setting.first(), setting.last()}) {
                helper.assertTrue(menu.clickMenuButton(player, MotionSensorMenu.button(setting, value)), setting + " " + value);
                helper.assertFalse(menu.clickMenuButton(player, MotionSensorMenu.button(setting, value)), "the same again");
                helper.assertValueEqual(menu.settings().get(setting), value, setting + " in the dialog");
                helper.assertValueEqual(sensor(helper, SENSOR).settings().get(setting), value, setting + " of the block");
            }
            helper.assertFalse(menu.clickMenuButton(player, MotionSensorMenu.button(setting, setting.last() + 1)), "too much");
        }
        helper.assertBlockProperty(SENSOR, MotionSensorBlock.REACH, SensorSettings.MAX_REACH);
        for (int button : new int[] {-1, MotionSensorMenu.button(Setting.TIME, 0), MotionSensorMenu.button(Setting.FORWARD, 0), 400}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        // Somebody else changes it.
        sensor(helper, SENSOR).setSettings(SHORT);
        menu.broadcastChanges();
        helper.assertValueEqual(menu.settings(), SHORT, "settings");
        helper.setBlock(SENSOR, Blocks.STONE);
        helper.assertFalse(menu.clickMenuButton(player, MotionSensorMenu.button(Setting.UP, 5)), "the block is gone");
        helper.succeed();
    }

    static void keepsItsSettings(GameTestHelper helper) {
        SensorSettings settings = new SensorSettings(4, 12, 0, 6);
        helper.setBlock(SENSOR, state(Direction.NORTH));
        sensor(helper, SENSOR).setSettings(settings);
        var saved = sensor(helper, SENSOR).saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertValueEqual(List.of(saved.getIntOr("time", -1), saved.getIntOr("forward", -1), saved.getIntOr("up", -1),
                saved.getIntOr("down", -1)), List.of(4, 12, 0, 6), "saved settings");
        // Turning the block does not reset it.
        BlockState turned = WrenchTests.click(helper, SENSOR, Direction.UP, false);
        helper.assertTrue(turned.is(ModBlocks.MOTION_SENSOR.get()), "The wrench makes " + turned);
        helper.assertValueEqual(sensor(helper, SENSOR).settings(), settings, "settings");
        helper.assertValueEqual(turned.getValue(MotionSensorBlock.REACH), settings.reach(), "reach");
        helper.succeed();
    }

    static void rightClickOpensTheDialog(GameTestHelper helper) {
        helper.setBlock(SENSOR, state(Direction.NORTH));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(SENSOR, player);
        helper.assertTrue(player.containerMenu instanceof MotionSensorMenu, "no dialog");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.Plane.HORIZONTAL) {
            BlockPos pos = new BlockPos(2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModItems.MOTION_SENSOR.get()), pos, look);
            helper.assertBlockProperty(pos, MotionSensorBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(1, 3, List.of(new ItemStack(Items.SPIDER_EYE), new ItemStack(Items.REDSTONE),
                new ItemStack(ModItems.WIRE_JUNCTION.get())));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.MOTION_SENSOR.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
