package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.menu.RobotMenu;
import io.github.michaeljbigelow.electricitypower.menu.RoboticVacuumMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.robot.RobotSettings;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** The Robotic Vacuum: where it goes in a house, and what it does with the items that it finds. */
final class RoboticVacuumTests {
    private static final int GROUND = 1;
    private static final int FLOOR = GROUND + 1;
    private static final int ROOF = 7;
    private static final int LAST = ModGameTests.WIDTH - 1;
    private static final BlockPos HOME = new BlockPos(3, FLOOR, 7);

    private RoboticVacuumTests() {
    }

    /** A house with one large room. Its walls are as high as the roof, so that it is never open to another test. */
    private static void house(GameTestHelper helper) {
        for (int x = 0; x <= LAST; x++) {
            for (int z = 0; z <= LAST; z++) {
                helper.setBlock(new BlockPos(x, GROUND, z), Blocks.OAK_PLANKS);
                helper.setBlock(new BlockPos(x, ROOF, z), Blocks.GLASS);
            }
        }
        for (int i = 0; i <= LAST; i++) {
            wall(helper, i, 0);
            wall(helper, i, LAST);
            wall(helper, 0, i);
            wall(helper, LAST, i);
        }
    }

    private static void wall(GameTestHelper helper, int x, int z) {
        for (int y = FLOOR; y < ROOF; y++) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS);
        }
    }

    /** A wall across the whole house with a door in it. */
    private static BlockPos wallWithDoor(GameTestHelper helper, int x, Block door) {
        for (int z = 1; z < LAST; z++) {
            wall(helper, x, z);
        }
        BlockPos pos = new BlockPos(x, FLOOR, 7);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            helper.setBlock(half == DoubleBlockHalf.LOWER ? pos : pos.above(), door.defaultBlockState()
                    .setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.HALF, half));
        }
        return pos;
    }

    private static void open(GameTestHelper helper, BlockPos door) {
        for (BlockPos half : List.of(door, door.above())) {
            helper.setBlock(half, helper.getBlockState(half).setValue(DoorBlock.OPEN, true));
        }
    }

    private static RoboticVacuum vacuum(GameTestHelper helper, BlockPos pos) {
        return helper.spawn(ModEntityTypes.ROBOTIC_VACUUM.get(), pos);
    }

    private static void drop(GameTestHelper helper, Item item, BlockPos pos) {
        ItemEntity entity = helper.spawnItem(item, Vec3.atBottomCenterOf(pos));
        entity.setDeltaMovement(Vec3.ZERO);
    }

    private static int inBin(RoboticVacuum vacuum, Item item) {
        return vacuum.bin().countItem(item);
    }

    private static void assertStatus(GameTestHelper helper, RoboticVacuum vacuum, RobotStatus status) {
        helper.assertValueEqual(vacuum.status(), status, "status");
    }

    private static void rightClick(RoboticVacuum vacuum, Player player) {
        vacuum.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    static void fitsThroughADoor(GameTestHelper helper) {
        EntityType<RoboticVacuum> type = ModEntityTypes.ROBOTIC_VACUUM.get();
        // An open door takes three pixels at one side, and the vacuum drives over the middle.
        helper.assertTrue(type.getWidth() / 2 < 0.5 - 3 / 16.0, "width is " + type.getWidth());
        helper.succeed();
    }

    /** Through an open door, which stays open. It does not step on the pressure plate. */
    static void cleansTheNextRoom(GameTestHelper helper) {
        house(helper);
        BlockPos door = wallWithDoor(helper, 6, Blocks.OAK_DOOR);
        open(helper, door);
        BlockPos plate = new BlockPos(2, FLOOR, 7);
        helper.setBlock(plate, Blocks.STONE_PRESSURE_PLATE);
        helper.setBlock(new BlockPos(9, FLOOR, 9), Blocks.CRAFTING_TABLE);
        helper.setBlock(new BlockPos(4, FLOOR, 4), Blocks.MOSS_CARPET);
        drop(helper, Items.STRING, new BlockPos(1, FLOOR, 1));
        drop(helper, Items.BONE, new BlockPos(14, FLOOR, 14));

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(ModItems.ROBOTIC_VACUUM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, HOME.below(), Direction.UP);
        helper.assertTrue(stack.isEmpty(), "the item is still there");
        RoboticVacuum vacuum = helper.findOneEntity(ModEntityTypes.ROBOTIC_VACUUM.get());
        helper.onEachTick(() -> {
            helper.assertBlockProperty(door, DoorBlock.OPEN, true);
            if (helper.getBlockState(plate).getValue(PressurePlateBlock.POWERED)) {
                helper.fail("presses the plate", plate);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string");
            helper.assertValueEqual(inBin(vacuum, Items.BONE), 1, "bone");
        });
    }

    /** It never opens the door, but goes on behind it after somebody else has done that. */
    static void doesNotOpenDoors(GameTestHelper helper) {
        house(helper);
        BlockPos door = wallWithDoor(helper, 5, Blocks.OAK_DOOR);
        drop(helper, Items.STRING, new BlockPos(1, FLOOR, 14));
        drop(helper, Items.BONE, new BlockPos(6, FLOOR, 7));
        RoboticVacuum vacuum = vacuum(helper, HOME);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string"))
                .thenExecuteAfter(300, () -> {
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                    helper.assertValueEqual(inBin(vacuum, Items.BONE), 0, "bone");
                    helper.assertBlockProperty(door, DoorBlock.OPEN, false);
                    open(helper, door);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.BONE), 1, "bone"))
                .thenSucceed();
    }

    /** Up two stairs to a second floor, and down again to an item that appears later. */
    static void takesTheStairs(GameTestHelper helper) {
        house(helper);
        for (int z = 1; z < LAST; z++) {
            for (int x = 10; x < LAST; x++) {
                helper.setBlock(new BlockPos(x, FLOOR + 1, z), Blocks.OAK_PLANKS);
            }
        }
        for (int i = 0; i < 2; i++) {
            helper.setBlock(new BlockPos(8 + i, FLOOR + i, 7),
                    Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        }
        drop(helper, Items.BONE, new BlockPos(13, FLOOR + 2, 2));
        RoboticVacuum vacuum = vacuum(helper, HOME);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.BONE), 1, "bone"))
                .thenExecute(() -> drop(helper, Items.STRING, new BlockPos(1, FLOOR, 1)))
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string"))
                .thenSucceed();
    }

    /** Through an open door, but not to where the roof ends. */
    static void neverLeavesTheHouse(GameTestHelper helper) {
        house(helper);
        BlockPos door = wallWithDoor(helper, 6, Blocks.OAK_DOOR);
        for (int x = 7; x <= LAST; x++) {
            for (int z = 0; z <= LAST; z++) {
                helper.setBlock(new BlockPos(x, ROOF, z), Blocks.AIR);
            }
        }
        open(helper, door);
        drop(helper, Items.BONE, new BlockPos(8, FLOOR, 7));
        drop(helper, Items.STRING, new BlockPos(5, FLOOR, 14));
        RoboticVacuum vacuum = vacuum(helper, HOME);
        helper.onEachTick(() -> helper.assertTrue(helper.relativePos(vacuum.blockPosition()).getX() <= 6, "is outside"));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string"))
                .thenExecuteAfter(300, () -> {
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                    helper.assertValueEqual(inBin(vacuum, Items.BONE), 0, "bone");
                })
                .thenSucceed();
    }

    static void doesNotWorkOutdoors(GameTestHelper helper) {
        helper.setBlock(HOME.below(), Blocks.STONE);
        helper.setBlock(HOME.below().east(), Blocks.STONE);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        Vec3 start = vacuum.position();
        helper.runAfterDelay(20, () -> {
            assertStatus(helper, vacuum, RobotStatus.OUTDOORS);
            helper.assertValueEqual(vacuum.position().horizontalDistance(), start.horizontalDistance(), "place");
            helper.assertValueEqual(vacuum.battery().charge(), RoboticVacuum.BATTERY_CAPACITY, "charge");
            helper.succeed();
        });
    }

    /** The test pretends that the vacuum started 18 blocks to the west, so it may go only 2 more blocks to the east. */
    static void staysWithinTwentyBlocks(GameTestHelper helper) {
        house(helper);
        int last = HOME.getX() + 2;
        drop(helper, Items.STRING, new BlockPos(last, FLOOR, 13));
        drop(helper, Items.BONE, new BlockPos(last + 2, FLOOR, 7));
        RoboticVacuum vacuum = vacuum(helper, HOME);
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        vacuum.saveWithoutId(output);
        output.store("home", BlockPos.CODEC,
                helper.absolutePos(new BlockPos(last, FLOOR, HOME.getZ())).offset(-RoboticVacuum.RANGE, 0, 0));
        vacuum.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        helper.assertValueEqual(RoboticVacuum.RANGE, 20, "range");
        helper.onEachTick(() -> helper.assertTrue(helper.relativePos(vacuum.blockPosition()).getX() <= last, "is too far away"));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string"))
                .thenExecuteAfter(300, () -> {
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                    helper.assertValueEqual(inBin(vacuum, Items.BONE), 0, "bone");
                })
                .thenSucceed();
    }

    /** It leaves an item that does not fit, and goes on as soon as a player has taken something out. */
    static void waitsWithAFullBin(GameTestHelper helper) {
        house(helper);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        Container bin = vacuum.bin();
        for (int i = 0; i < bin.getContainerSize(); i++) {
            bin.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        drop(helper, Items.STRING, HOME.south(2));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.startSequence()
                .thenWaitUntil(() -> assertStatus(helper, vacuum, RobotStatus.BIN_FULL))
                .thenExecute(() -> {
                    helper.assertEntityPresent(EntityTypes.ITEM);
                    player.snapTo(vacuum.position());
                    player.setShiftKeyDown(true);
                    rightClick(vacuum, player);
                    helper.assertTrue(player.containerMenu instanceof RoboticVacuumMenu, "no dialog");
                    player.containerMenu.quickMoveStack(player, 0);
                    helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 64, "stones of the player");
                    helper.assertTrue(bin.getItem(0).isEmpty(), "still in the bin");
                    helper.getLevel().getServer().getPlayerList().remove(player);
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string");
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                })
                .thenSucceed();
    }

    private static ChargingStationBlockEntity station(GameTestHelper helper, BlockPos pos) {
        NetworkTests.source(helper, pos.below());
        helper.setBlock(pos, ModBlocks.CHARGING_STATION.get());
        return helper.getBlockEntity(pos, ChargingStationBlockEntity.class);
    }

    private static void fill(Container container, int firstSlot) {
        for (int slot = firstSlot; slot < container.getContainerSize(); slot++) {
            container.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    /** It empties the full bin into the station, although the battery is full, and then picks up what did not fit. */
    static void emptiesItsBinIntoTheStation(GameTestHelper helper) {
        house(helper);
        ChargingStationBlockEntity station = station(helper, HOME.east(5));
        station.setItem(ChargingStationBlockEntity.FIRST_DUST_SLOT, new ItemStack(Items.COBBLESTONE, 60));
        RoboticVacuum vacuum = vacuum(helper, HOME);
        fill(vacuum.bin(), 0);
        drop(helper, Items.STRING, HOME.south(2));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(vacuum.bin().isEmpty(), "the bin is not empty"))
                .thenExecute(() -> {
                    helper.assertValueEqual(station.countItem(Items.COBBLESTONE), 60 + 9 * 64, "stones in the station");
                    // The stack that was already there is filled up first.
                    helper.assertValueEqual(station.getItem(ChargingStationBlockEntity.FIRST_DUST_SLOT).getCount(), 64, "first stack");
                    helper.assertTrue(station.getItem(ChargingStationBlockEntity.TOOL_SLOT).isEmpty(), "dust in the slot for the tool");
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string");
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                })
                .thenSucceed();
    }

    /** The bin does not have to be full, and the station needs no power. */
    static void emptiesItsBinWhenItRests(GameTestHelper helper) {
        house(helper);
        BlockPos pos = HOME.east(5);
        helper.setBlock(pos, ModBlocks.CHARGING_STATION.get());
        ChargingStationBlockEntity station = helper.getBlockEntity(pos, ChargingStationBlockEntity.class);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        vacuum.setBattery(vacuum.battery().withCharge(50));
        vacuum.bin().setItem(4, new ItemStack(Items.BONE, 3));
        helper.succeedWhen(() -> {
            assertStatus(helper, vacuum, RobotStatus.NO_POWER);
            helper.assertValueEqual(station.countItem(Items.BONE), 3, "bones in the station");
            helper.assertTrue(vacuum.bin().isEmpty(), "the bin is not empty");
        });
    }

    /** If the station is full as well, the vacuum waits there until somebody makes room in the station. */
    static void waitsAtAFullStation(GameTestHelper helper) {
        house(helper);
        ChargingStationBlockEntity station = station(helper, HOME.east(5));
        fill(station, ChargingStationBlockEntity.FIRST_DUST_SLOT);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        fill(vacuum.bin(), 0);
        drop(helper, Items.STRING, HOME.south(2));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertStatus(helper, vacuum, RobotStatus.BIN_FULL);
                    helper.assertTrue(vacuum.currentStation() != null, "is not at the station");
                })
                .thenExecuteAfter(40, () -> {
                    assertStatus(helper, vacuum, RobotStatus.BIN_FULL);
                    helper.assertValueEqual(inBin(vacuum, Items.COBBLESTONE), 9 * 64, "stones in the bin");
                    station.setItem(ChargingStationBlockEntity.FIRST_DUST_SLOT + 5, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(inBin(vacuum, Items.STRING), 1, "string");
                    helper.assertValueEqual(inBin(vacuum, Items.COBBLESTONE), 8 * 64, "stones that are left");
                })
                .thenSucceed();
    }

    /** The station is in the next room, right behind an open door. */
    static void chargesAndGoesOn(GameTestHelper helper) {
        house(helper);
        BlockPos door = wallWithDoor(helper, 6, Blocks.OAK_DOOR);
        open(helper, door);
        BlockPos station = door.east();
        station(helper, station);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        vacuum.setBattery(vacuum.battery().withCharge(62));
        helper.startSequence()
                .thenExecuteAfter(10, () -> assertStatus(helper, vacuum, RobotStatus.WORKING))
                .thenWaitUntil(() -> assertStatus(helper, vacuum, RobotStatus.RETURNING))
                .thenExecute(() -> helper.assertValueEqual(vacuum.battery().charge(), 60, "charge on the way back"))
                .thenWaitUntil(() -> assertStatus(helper, vacuum, RobotStatus.CHARGING))
                .thenExecute(() -> helper.assertValueEqual(vacuum.currentStation(), helper.absolutePos(station), "station"))
                .thenWaitUntil(() -> assertStatus(helper, vacuum, RobotStatus.WORKING))
                .thenExecute(() -> helper.assertTrue(vacuum.battery().isFull(), "starts with " + vacuum.battery()))
                .thenWaitUntil(() -> helper.assertTrue(vacuum.currentStation() == null, "is still at the station"))
                .thenSucceed();
    }

    static void rightClickTurnsItOffAndOn(GameTestHelper helper) {
        house(helper);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                    rightClick(vacuum, player);
                })
                .thenExecuteAfter(5, () -> {
                    assertStatus(helper, vacuum, RobotStatus.OFF);
                    rightClick(vacuum, player);
                })
                .thenExecuteAfter(5, () -> {
                    assertStatus(helper, vacuum, RobotStatus.WORKING);
                    helper.getLevel().getServer().getPlayerList().remove(player);
                })
                .thenSucceed();
    }

    /** The modes are the same as those of the mower. Nothing can be put into the bin. */
    static void sneakingOpensTheDialog(GameTestHelper helper) {
        house(helper);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(vacuum.position());
        player.setShiftKeyDown(true);
        rightClick(vacuum, player);
        helper.assertTrue(vacuum.isOn(), "turns off as well");
        helper.assertTrue(player.containerMenu instanceof RoboticVacuumMenu, "no dialog");
        RoboticVacuumMenu menu = (RoboticVacuumMenu) player.containerMenu;
        for (RobotMode mode : List.of(RobotMode.DAYTIME, RobotMode.SCHEDULE, RobotMode.CONTINUOUS)) {
            helper.assertTrue(menu.clickMenuButton(player, RobotMenu.modeButton(mode)), "button for " + mode);
            helper.assertValueEqual(vacuum.settings().mode(), mode, "mode");
        }
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "something can be put into the bin");
        player.getInventory().setItem(9, new ItemStack(Items.DIRT));
        helper.assertTrue(menu.quickMoveStack(player, RoboticVacuum.BIN_SIZE).isEmpty(), "something was moved into the bin");
        helper.assertTrue(vacuum.bin().isEmpty(), "the bin is not empty");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void keepsItsBinWhenSaved(GameTestHelper helper) {
        house(helper);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        vacuum.bin().setItem(3, new ItemStack(Items.STRING, 5));
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        vacuum.saveWithoutId(output);
        RoboticVacuum loaded = vacuum(helper, HOME.east());
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        ItemStack stack = loaded.bin().getItem(3);
        helper.assertTrue(stack.is(Items.STRING) && stack.getCount() == 5, "loads " + stack);
        helper.succeed();
    }

    /** The item keeps the charge and the settings, but the bin is emptied. */
    static void oneHitPicksItUp(GameTestHelper helper) {
        house(helper);
        RoboticVacuum vacuum = vacuum(helper, HOME);
        RobotSettings settings = RobotSettings.DEFAULT.withMode(RobotMode.DAYTIME);
        vacuum.setSettings(settings);
        vacuum.setBattery(vacuum.battery().withCharge(123));
        vacuum.bin().setItem(0, new ItemStack(Items.STRING, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.attack(vacuum);
        helper.assertTrue(vacuum.isRemoved(), "is still there");
        helper.assertItemEntityCountIs(Items.STRING, HOME, 2, 5);
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertValueEqual(drops.size(), 2, "drops");
        ItemStack stack = drops.stream().map(ItemEntity::getItem).filter(item -> item.is(ModItems.ROBOTIC_VACUUM.get()))
                .findFirst().orElseThrow();
        Battery battery = stack.get(ModDataComponents.BATTERY.get());
        helper.assertValueEqual(battery.charge(), 123, "charge of the item");
        helper.assertValueEqual(stack.get(ModDataComponents.ROBOT_SETTINGS.get()), settings, "settings of the item");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, iron, iron,
                redstone, new ItemStack(Items.HOPPER), redstone, copper, new ItemStack(ModItems.WIRE.get()), copper));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.ROBOTIC_VACUUM.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
