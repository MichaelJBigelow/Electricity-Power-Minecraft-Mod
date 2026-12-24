package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.menu.RobotLawnmowerMenu;
import io.github.michaeljbigelow.electricitypower.menu.RobotMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockTags;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.robot.MowerPlants;
import io.github.michaeljbigelow.electricitypower.robot.RobotLawnmower;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.robot.RobotSettings;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Robot Lawnmower: how it mows, charges and follows its settings. The lawn is an island, so that it never leaves its test.
 * Tests with a Charging Station run alone, because the mower would also find the ones of other tests.
 */
final class RobotLawnmowerTests {
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;
    private static final int GROUND = 2;
    private static final BlockPos HOME = new BlockPos(8, GROUND + 1, 8);
    private static final BlockPos STATION = new BlockPos(3, GROUND + 1, 3);
    /** 20 percent of the battery. */
    private static final int LOW = 60;

    private RobotLawnmowerTests() {
    }

    private static void lawn(GameTestHelper helper, Block plant) {
        for (int x = 0; x < ModGameTests.WIDTH; x++) {
            for (int z = 0; z < ModGameTests.WIDTH; z++) {
                helper.setBlock(new BlockPos(x, GROUND, z), Blocks.GRASS_BLOCK);
                helper.setBlock(new BlockPos(x, GROUND + 1, z), plant);
            }
        }
    }

    private static RobotLawnmower mower(GameTestHelper helper, BlockPos pos, int charge) {
        RobotLawnmower mower = helper.spawn(ModEntityTypes.ROBOT_LAWNMOWER.get(), pos);
        mower.setBattery(mower.battery().withCharge(charge));
        return mower;
    }

    private static void station(GameTestHelper helper, BlockPos pos, boolean powered) {
        if (powered) {
            NetworkTests.source(helper, pos.below());
        }
        helper.setBlock(pos, ModBlocks.CHARGING_STATION.get());
    }

    private static void assertStatus(GameTestHelper helper, RobotLawnmower mower, RobotStatus status) {
        helper.assertValueEqual(mower.status(), status, "status");
    }

    private static void assertAt(GameTestHelper helper, RobotLawnmower mower, BlockPos station) {
        helper.assertValueEqual(mower.currentStation(), helper.absolutePos(station), "station");
    }

    private static void rightClick(RobotLawnmower mower, Player player) {
        mower.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    static void isAsLargeAsASlab(GameTestHelper helper) {
        EntityType<RobotLawnmower> type = ModEntityTypes.ROBOT_LAWNMOWER.get();
        helper.assertValueEqual(type.getHeight(), 0.5F, "height");
        helper.assertTrue(type.getWidth() > 0.9F && type.getWidth() <= 1, "width is " + type.getWidth());
        helper.succeed();
    }

    /** Placed like a block. It cuts all the grass and nothing else, on less than one battery. */
    static void mowsTheWholeLawn(GameTestHelper helper) {
        lawn(helper, Blocks.SHORT_GRASS);
        BlockPos flower = new BlockPos(5, GROUND + 1, 5);
        helper.setBlock(flower, Blocks.DANDELION);
        BlockPos wall = new BlockPos(10, GROUND + 1, 4);
        helper.setBlock(wall, Blocks.STONE);
        BlockPos tall = new BlockPos(11, GROUND + 1, 11);
        DoublePlantBlock.placeAt(helper.getLevel(), Blocks.TALL_GRASS.defaultBlockState(), helper.absolutePos(tall), Block.UPDATE_CLIENTS);
        // A step in the lawn
        BlockPos hill = new BlockPos(13, GROUND + 1, 7);
        helper.setBlock(hill, Blocks.GRASS_BLOCK);
        helper.setBlock(hill.above(), Blocks.FERN);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(ModItems.ROBOT_LAWNMOWER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, HOME.below(), Direction.UP);
        helper.assertTrue(stack.isEmpty(), "the item is still there");
        RobotLawnmower mower = helper.findOneEntity(ModEntityTypes.ROBOT_LAWNMOWER.get());
        helper.assertTrue(mower.isOn(), "is off");
        helper.succeedWhen(() -> {
            helper.forEveryBlockInStructure(pos -> {
                for (Block grass : List.of(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN)) {
                    helper.assertFalse(helper.getBlockState(pos).is(grass), "still grass at " + pos);
                }
            });
            assertStatus(helper, mower, RobotStatus.WORKING);
            helper.assertBlockPresent(Blocks.DANDELION, flower);
            helper.assertBlockPresent(Blocks.STONE, wall);
            helper.assertEntityNotPresent(EntityTypes.ITEM);
        });
    }

    /** The holes are hardly wider than the mower. It must not hang on the edge of one and turn around there. */
    static void getsThroughHoles(GameTestHelper helper) {
        for (int x = 5; x <= 11; x++) {
            for (int z = 5; z <= 11; z++) {
                boolean isHole = x % 2 == 0 && z % 2 == 0;
                helper.setBlock(new BlockPos(x, GROUND - 1, z), Blocks.GRASS_BLOCK);
                helper.setBlock(new BlockPos(x, GROUND, z), isHole ? Blocks.SHORT_GRASS : Blocks.GRASS_BLOCK);
                helper.setBlock(new BlockPos(x, GROUND + 1, z), isHole ? Blocks.AIR : Blocks.SHORT_GRASS);
            }
        }
        mower(helper, HOME.east(), RobotLawnmower.BATTERY_CAPACITY);
        helper.succeedWhen(() -> helper.forEveryBlockInStructure(
                pos -> helper.assertFalse(helper.getBlockState(pos).is(Blocks.SHORT_GRASS), "still grass at " + pos)));
    }

    private static int inCollector(RobotLawnmower mower, Item item) {
        return mower.bin().countItem(item);
    }

    private static void drop(GameTestHelper helper, Item item, BlockPos pos) {
        ItemEntity entity = helper.spawnItem(item, Vec3.atBottomCenterOf(pos));
        entity.setDeltaMovement(Vec3.ZERO);
    }

    private static void fillCollector(RobotLawnmower mower) {
        for (int i = 0; i < mower.bin().getContainerSize(); i++) {
            mower.bin().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    /** It cuts poppies and a sunflower but no grass, and collects what they drop. The other items are on its way. */
    static void cutsAndCollectsTheChosenPlants(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        BlockPos grass = HOME.offset(2, 0, 1);
        BlockPos dandelion = HOME.offset(-2, 0, 1);
        BlockPos sunflower = HOME.offset(3, 0, -3);
        helper.setBlock(grass, Blocks.SHORT_GRASS);
        helper.setBlock(dandelion, Blocks.DANDELION);
        List<BlockPos> poppies = List.of(HOME.offset(1, 0, 4), HOME.offset(-3, 0, -2), HOME.offset(5, 0, 0));
        poppies.forEach(pos -> helper.setBlock(pos, Blocks.POPPY));
        DoublePlantBlock.placeAt(helper.getLevel(), Blocks.SUNFLOWER.defaultBlockState(), helper.absolutePos(sunflower),
                Block.UPDATE_CLIENTS);
        drop(helper, Items.STRING, HOME.offset(-4, 0, 3));
        drop(helper, Items.BONE, HOME.offset(4, 0, 5));
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        mower.setPlants(MowerPlants.of(plant -> plant == Blocks.POPPY || plant == Blocks.SUNFLOWER));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(inCollector(mower, Items.POPPY), 3, "poppies");
            helper.assertValueEqual(inCollector(mower, Items.SUNFLOWER), 1, "sunflowers");
            helper.assertValueEqual(inCollector(mower, Items.STRING), 1, "string");
            helper.assertValueEqual(inCollector(mower, Items.BONE), 1, "bone");
            poppies.forEach(pos -> helper.assertBlockPresent(Blocks.AIR, pos));
            helper.assertBlockPresent(Blocks.AIR, sunflower.above());
            helper.assertBlockPresent(Blocks.SHORT_GRASS, grass);
            helper.assertBlockPresent(Blocks.DANDELION, dandelion);
            helper.assertEntityNotPresent(EntityTypes.ITEM);
        });
    }

    /** The plant drops as an item if there is no room, and the mower waits until a player empties the collector. */
    static void waitsWithAFullCollector(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        helper.setBlock(HOME, Blocks.POPPY);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        mower.setPlants(MowerPlants.of(plant -> plant == Blocks.POPPY));
        fillCollector(mower);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.BIN_FULL))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.AIR, HOME);
                    helper.assertItemEntityCountIs(Items.POPPY, HOME, 2, 1);
                    mower.bin().setItem(0, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.WORKING))
                .thenWaitUntil(() -> helper.assertValueEqual(inCollector(mower, Items.POPPY), 1, "poppies"))
                .thenSucceed();
    }

    /** Although the battery is full, and the station has no power. */
    static void emptiesItsCollectorIntoTheStation(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        station(helper, STATION, false);
        ChargingStationBlockEntity station = helper.getBlockEntity(STATION, ChargingStationBlockEntity.class);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        fillCollector(mower);
        drop(helper, Items.STRING, HOME);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(station.countItem(Items.COBBLESTONE), 9 * 64, "stones in the station"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(mower.bin().isEmpty() || inCollector(mower, Items.STRING) == 1, "the collector is not empty");
                    assertStatus(helper, mower, RobotStatus.WORKING);
                })
                .thenSucceed();
    }

    static void dialogChoosesThePlants(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, 150);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        RobotLawnmowerMenu menu = new RobotLawnmowerMenu(1, player.getInventory(), mower.bin(), mower);
        List<Block> plants = menu.plants();
        helper.assertTrue(plants.size() > 40, "only " + plants);
        helper.assertValueEqual(plants.getFirst(), Blocks.SHORT_GRASS, "first plant");
        for (int i = 0; i < plants.size(); i++) {
            Block plant = plants.get(i);
            helper.assertFalse(new ItemStack(plant).isEmpty(), "no icon for " + plant);
            boolean isDefault = plant.defaultBlockState().is(ModBlockTags.MOWABLE);
            helper.assertValueEqual(menu.isCut(i), isDefault, "default of " + plant);
            helper.assertTrue(menu.clickMenuButton(player, RobotLawnmowerMenu.plantButton(i)), "button for " + plant);
            helper.assertValueEqual(menu.isCut(i), !isDefault, "choice of " + plant);
            helper.assertValueEqual(mower.plants().cuts(plant.defaultBlockState()), !isDefault, "the mower cuts " + plant);
            helper.assertValueEqual(mower.plants().choices().size(), i + 1, "number of choices");
        }
        menu.clickMenuButton(player, RobotLawnmowerMenu.ALL_BUTTON);
        helper.assertTrue(plants.stream().allMatch(plant -> mower.plants().cuts(plant.defaultBlockState())), "does not cut all");
        helper.assertFalse(mower.plants().cuts(Blocks.OAK_LOG.defaultBlockState()), "cuts logs");
        menu.clickMenuButton(player, RobotLawnmowerMenu.NONE_BUTTON);
        helper.assertTrue(plants.stream().noneMatch(plant -> mower.plants().cuts(plant.defaultBlockState())), "still cuts");
        menu.clickMenuButton(player, RobotLawnmowerMenu.DEFAULT_BUTTON);
        helper.assertValueEqual(mower.plants(), MowerPlants.DEFAULT, "plants");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "something can be put into the collector");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /** It moves and turns all the time, but it does not get anywhere. */
    static void givesUpSoonWhenItGetsNowhere(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        Vec3 place = mower.position();
        // The step, and since when. Places that it cannot find a way to only take a tick.
        long[] current = {-1, 0};
        helper.onEachTick(() -> {
            mower.setPos(place.add(helper.getTick() % 2 == 0 ? 0.1 : -0.1, 0, 0));
            int step = step(helper, mower);
            long ticks = helper.getTick() - current[1];
            if (step != current[0]) {
                current[0] = step;
                current[1] = helper.getTick();
                if (ticks > 20) {
                    helper.succeed();
                }
            } else if (ticks > 80) {
                helper.fail("still tries to get to the same place");
            }
        });
    }

    private static int step(GameTestHelper helper, RobotLawnmower mower) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        mower.saveWithoutId(output);
        return output.buildResult().getIntOr("step", -1);
    }

    /** It leaves the lawn when the battery gets low, waits until it is full, and goes on by itself. */
    static void chargesAndGoesOn(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        station(helper, STATION, true);
        RobotLawnmower mower = mower(helper, HOME, LOW + 2);
        int[] lowest = {0};
        helper.startSequence()
                .thenExecuteAfter(10, () -> assertStatus(helper, mower, RobotStatus.WORKING))
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.RETURNING))
                .thenExecute(() -> helper.assertValueEqual(mower.battery().charge(), LOW, "charge on the way back"))
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.CHARGING))
                .thenExecute(() -> {
                    assertAt(helper, mower, STATION);
                    lowest[0] = mower.battery().charge();
                })
                .thenExecuteAfter(100, () -> {
                    assertStatus(helper, mower, RobotStatus.CHARGING);
                    helper.assertValueEqual(mower.battery().charge(), lowest[0] + 25, "charge after five seconds");
                })
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.WORKING))
                .thenExecute(() -> helper.assertTrue(mower.battery().isFull(), "starts with " + mower.battery()))
                .thenWaitUntil(() -> helper.assertTrue(mower.currentStation() == null, "is still at the station"))
                .thenSucceed();
    }

    /** The nearest station has no power, and the farthest one is not needed. */
    static void choosesTheNearestStationWithPower(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        BlockPos withoutPower = HOME.east(3);
        BlockPos near = HOME.west(4);
        BlockPos far = HOME.north(7);
        station(helper, withoutPower, false);
        station(helper, near, true);
        station(helper, far, true);
        RobotLawnmower mower = mower(helper, HOME, LOW);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.CHARGING))
                .thenExecute(() -> assertAt(helper, mower, near))
                .thenSucceed();
    }

    static void waitsAtAStationWithoutPower(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        station(helper, STATION, false);
        RobotLawnmower mower = mower(helper, HOME, LOW);
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.NO_POWER))
                .thenExecute(() -> {
                    assertAt(helper, mower, STATION);
                    NetworkTests.source(helper, STATION.below());
                })
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.CHARGING))
                .thenSucceed();
    }

    /** It keeps the rest of the charge for the way to a station that is built later. */
    static void waitsForAStation(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, LOW);
        helper.startSequence()
                .thenExecuteAfter(150, () -> {
                    assertStatus(helper, mower, RobotStatus.NO_STATION);
                    helper.assertValueEqual(mower.battery().charge(), LOW, "charge");
                    station(helper, STATION, true);
                })
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.CHARGING))
                .thenSucceed();
    }

    static void rightClickTurnsItOffAndOn(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3[] place = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    assertStatus(helper, mower, RobotStatus.WORKING);
                    rightClick(mower, player);
                    helper.assertFalse(mower.isOn(), "does not turn off");
                })
                .thenExecuteAfter(10, () -> place[0] = mower.position())
                .thenExecuteAfter(20, () -> {
                    assertStatus(helper, mower, RobotStatus.OFF);
                    helper.assertValueEqual(mower.position(), place[0], "place");
                    rightClick(mower, player);
                    helper.assertTrue(mower.isOn(), "does not turn on");
                })
                .thenExecuteAfter(40, () -> {
                    assertStatus(helper, mower, RobotStatus.WORKING);
                    helper.assertTrue(mower.position().distanceTo(place[0]) > 0.5, "does not move");
                    helper.getLevel().getServer().getPlayerList().remove(player);
                })
                .thenSucceed();
    }

    static void sneakingOpensTheDialog(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, 150);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(mower.position());
        player.setShiftKeyDown(true);
        rightClick(mower, player);
        helper.assertTrue(mower.isOn(), "turns off as well");
        helper.assertTrue(player.containerMenu instanceof RobotLawnmowerMenu, "no dialog");
        RobotLawnmowerMenu menu = (RobotLawnmowerMenu) player.containerMenu;
        helper.assertValueEqual(menu.settings(), RobotSettings.DEFAULT, "settings");
        helper.assertValueEqual(menu.charge(), 50, "charge");
        for (RobotMode mode : List.of(RobotMode.DAYTIME, RobotMode.SCHEDULE, RobotMode.CONTINUOUS, RobotMode.SCHEDULE)) {
            helper.assertTrue(menu.clickMenuButton(player, RobotMenu.modeButton(mode)), "button for " + mode);
            helper.assertValueEqual(mower.settings().mode(), mode, "mode");
        }
        menu.clickMenuButton(player, RobotMenu.startButton(0));
        menu.clickMenuButton(player, RobotMenu.stopButton(95));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.settings(), new RobotSettings(RobotMode.SCHEDULE, new TimerSchedule(0, 95)), "settings");
        helper.assertValueEqual(mower.settings(), menu.settings(), "settings of the mower");
        for (int button : new int[] {-1, RobotLawnmowerMenu.plantButton(menu.plants().size()), 1000}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        mower.discard();
        helper.assertFalse(menu.stillValid(player), "the dialog stays open without the mower");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /** During the day only: at night, it goes to the station and waits there, also when it is full. */
    static void restsAtNight(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        station(helper, STATION, true);
        helper.setTime(NOON);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY - 5);
        mower.setSettings(RobotSettings.DEFAULT.withMode(RobotMode.DAYTIME));
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    assertStatus(helper, mower, RobotStatus.WORKING);
                    helper.setTime(MIDNIGHT);
                })
                .thenWaitUntil(() -> assertStatus(helper, mower, RobotStatus.WAITING))
                .thenExecute(() -> {
                    assertAt(helper, mower, STATION);
                    helper.assertTrue(mower.battery().isFull(), "waits with " + mower.battery());
                })
                .thenExecuteAfter(40, () -> {
                    assertStatus(helper, mower, RobotStatus.WAITING);
                    helper.setTime(NOON);
                })
                .thenExecuteAfter(5, () -> assertStatus(helper, mower, RobotStatus.WORKING))
                .thenSucceed();
    }

    static void followsTheSchedule(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        helper.setTime(NOON);
        RobotLawnmower mower = mower(helper, HOME, RobotLawnmower.BATTERY_CAPACITY);
        // From 10 PM to 2 AM
        mower.setSettings(new RobotSettings(RobotMode.SCHEDULE, new TimerSchedule(88, 8)));
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    assertStatus(helper, mower, RobotStatus.WAITING);
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(5, () -> {
                    assertStatus(helper, mower, RobotStatus.WORKING);
                    helper.setTime(NOON);
                })
                .thenExecuteAfter(5, () -> assertStatus(helper, mower, RobotStatus.WAITING))
                .thenSucceed();
    }

    static void keepsItsStateWhenSaved(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, 123);
        RobotSettings settings = new RobotSettings(RobotMode.SCHEDULE, new TimerSchedule(5, 17));
        mower.setSettings(settings);
        mower.setOn(false);
        mower.setPlants(MowerPlants.of(plant -> plant == Blocks.POPPY));
        mower.bin().setItem(3, new ItemStack(Items.WHEAT_SEEDS, 5));
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        mower.saveWithoutId(output);
        RobotLawnmower loaded = helper.spawn(ModEntityTypes.ROBOT_LAWNMOWER.get(), HOME);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        helper.assertValueEqual(loaded.battery(), mower.battery(), "battery");
        helper.assertValueEqual(loaded.settings(), settings, "settings");
        helper.assertFalse(loaded.isOn(), "is on");
        helper.assertValueEqual(loaded.plants(), mower.plants(), "plants");
        helper.assertValueEqual(loaded.bin().getItem(3).getCount(), 5, "seeds");
        helper.succeed();
    }

    /** The item keeps the charge, the settings and the plants, and so does the mower that is placed with it. */
    static void oneHitPicksItUp(GameTestHelper helper) {
        lawn(helper, Blocks.AIR);
        RobotLawnmower mower = mower(helper, HOME, 123);
        RobotSettings settings = RobotSettings.DEFAULT.withMode(RobotMode.DAYTIME);
        mower.setSettings(settings);
        MowerPlants plants = MowerPlants.of(plant -> plant == Blocks.POPPY);
        mower.setPlants(plants);
        mower.bin().setItem(0, new ItemStack(Items.STRING, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.attack(mower);
        helper.assertItemEntityCountIs(Items.STRING, HOME, 2, 5);
        helper.getEntities(EntityTypes.ITEM).stream().filter(item -> item.getItem().is(Items.STRING)).forEach(ItemEntity::discard);
        helper.assertTrue(mower.isRemoved(), "is still there");
        ItemEntity drop = helper.findOneEntity(EntityTypes.ITEM);
        ItemStack stack = drop.getItem().copy();
        drop.discard();
        helper.assertTrue(stack.is(ModItems.ROBOT_LAWNMOWER.get()), "drops " + stack);
        Battery battery = stack.get(ModDataComponents.BATTERY.get());
        helper.assertValueEqual(battery.charge(), 123, "charge of the item");

        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, HOME.below(), Direction.UP);
        RobotLawnmower placed = helper.findOneEntity(ModEntityTypes.ROBOT_LAWNMOWER.get());
        helper.assertValueEqual(placed.battery(), battery, "battery");
        helper.assertValueEqual(placed.settings(), settings, "settings");
        helper.assertValueEqual(placed.plants(), plants, "plants");

        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        creative.attack(placed);
        helper.assertTrue(placed.isRemoved(), "is still there");
        helper.assertEntityNotPresent(EntityTypes.ITEM);
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, iron, iron,
                redstone, new ItemStack(Items.SHEARS), redstone, copper, new ItemStack(ModItems.WIRE.get()), copper));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.ROBOT_LAWNMOWER.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
