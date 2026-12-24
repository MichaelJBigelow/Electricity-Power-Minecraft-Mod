package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.item.NavigationTabletItem;
import io.github.michaeljbigelow.electricitypower.menu.NavigationTabletMenu;
import io.github.michaeljbigelow.electricitypower.navigation.TerrainMap;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;

/** The Navigation Tablet: its battery, its dialog and the map. How the dialog looks is only tested by opening it. */
final class NavigationTabletTests {
    private static final BlockPos CENTER = new BlockPos(8, 2, 8);

    private NavigationTabletTests() {
    }

    private static ItemStack tablet(int charge) {
        ItemStack stack = new ItemStack(ModItems.NAVIGATION_TABLET.get());
        stack.set(ModDataComponents.BATTERY.get(), Battery.full(NavigationTabletItem.CAPACITY).withCharge(charge));
        return stack;
    }

    private static int charge(ItemStack stack) {
        return stack.get(ModDataComponents.BATTERY.get()).charge();
    }

    /** A player in the world with a tablet in the first slot of the hotbar. */
    private static ServerPlayer playerWith(GameTestHelper helper, ItemStack tablet) {
        helper.setBlock(CENTER.below(), Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(CENTER)));
        player.setNoGravity(true);
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, tablet);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static InteractionResult rightClick(GameTestHelper helper, ServerPlayer player, InteractionHand hand) {
        return player.gameMode.useItem(player, helper.getLevel(), player.getItemInHand(hand), hand);
    }

    private static boolean isOpen(ServerPlayer player) {
        return player.containerMenu instanceof NavigationTabletMenu;
    }

    static void rightClickOpensTheMap(GameTestHelper helper) {
        ItemStack tablet = new ItemStack(ModItems.NAVIGATION_TABLET.get());
        helper.assertValueEqual(charge(tablet), NavigationTabletItem.CAPACITY, "charge of a new tablet");
        ServerPlayer player = playerWith(helper, tablet);
        try {
            rightClick(helper, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(isOpen(player), "the dialog is not open");
            helper.assertValueEqual(((NavigationTabletMenu) player.containerMenu).charge(), 100, "charge in the dialog");
            player.getInventory().setSelectedSlot(1);
            helper.assertFalse(player.containerMenu.stillValid(player), "stays open while something else is selected");
            player.closeContainer();

            player.setItemInHand(InteractionHand.OFF_HAND, tablet.copy());
            helper.assertTrue(rightClick(helper, player, InteractionHand.OFF_HAND) == InteractionResult.PASS && !isOpen(player),
                    "works in the other hand");

            player.getInventory().setSelectedSlot(0);
            player.getInventory().setItem(0, tablet(0));
            rightClick(helper, player, InteractionHand.MAIN_HAND);
            helper.assertFalse(isOpen(player), "opens without charge");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    static void losesChargeOnlyWhileOpen(GameTestHelper helper) {
        ServerPlayer player = playerWith(helper, tablet(3));
        ItemStack tablet = player.getMainHandItem();
        helper.startSequence()
                .thenExecuteAfter(45, () -> {
                    helper.assertValueEqual(charge(tablet), 3, "charge while the map is closed");
                    rightClick(helper, player, InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(isOpen(player), "the dialog closes too early");
                    helper.assertValueInBetween(1, charge(tablet), 2, "charge while the map is open");
                    helper.assertValueEqual(((NavigationTabletMenu) player.containerMenu).charge(), 1, "percentage in the dialog");
                    player.closeContainer();
                })
                .thenExecuteAfter(45, () -> {
                    helper.assertValueInBetween(1, charge(tablet), 2, "charge after closing the map");
                    rightClick(helper, player, InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(45, () -> {
                    helper.assertValueEqual(charge(tablet), 0, "charge at the end");
                    helper.assertFalse(isOpen(player), "stays open without charge");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    static void chargesInTheStation(GameTestHelper helper) {
        NetworkTests.source(helper, CENTER.below());
        helper.setBlock(CENTER, ModBlocks.CHARGING_STATION.get());
        ItemStack tablet = tablet(0);
        helper.assertTrue(ChargingStationBlockEntity.accepts(tablet), "does not fit into the station");
        helper.getBlockEntity(CENTER, ChargingStationBlockEntity.class).setItem(ChargingStationBlockEntity.TOOL_SLOT, tablet);
        helper.succeedWhen(() -> helper.assertTrue(charge(tablet) >= 10, "charge is only " + charge(tablet)));
    }

    /** The color of a block on the map, no matter how light or dark. */
    private static void assertColor(GameTestHelper helper, int[] map, int size, int x, int y, MapColor expected) {
        Set<Integer> colors = Stream.of(MapColor.Brightness.values()).map(expected::calculateARGBColor).collect(Collectors.toSet());
        helper.assertTrue(colors.contains(map[y * size + x]), "wrong color at " + x + ", " + y + ": "
                + Integer.toHexString(map[y * size + x]));
    }

    static void mapHasThePlayerInTheMiddle(GameTestHelper helper) {
        int size = 9;
        int middle = size / 2;
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -1, -5), CENTER.offset(5, -1, 5))) {
            helper.setBlock(pos, Blocks.GOLD_BLOCK);
        }
        Block north = Blocks.DIAMOND_BLOCK;
        Block east = Blocks.LAPIS_BLOCK;
        Block here = Blocks.EMERALD_BLOCK;
        helper.setBlock(CENTER.below(), here);
        helper.setBlock(CENTER.below().north(3), north);
        helper.setBlock(CENTER.below().east(2), east);
        // Glass is invisible on a map, and water hides what is below it.
        helper.setBlock(CENTER.east(2), Blocks.GLASS);
        helper.setBlock(CENTER.below().south(2), Blocks.WATER);

        int[] map = TerrainMap.draw(helper.getLevel(), helper.absolutePos(CENTER), size);
        helper.assertValueEqual(map.length, size * size, "number of pixels");
        assertColor(helper, map, size, middle, middle, here.defaultMapColor());
        assertColor(helper, map, size, middle, middle - 3, north.defaultMapColor());
        assertColor(helper, map, size, middle + 2, middle, east.defaultMapColor());
        assertColor(helper, map, size, middle, middle + 2, MapColor.WATER);
        assertColor(helper, map, size, 0, 0, Blocks.GOLD_BLOCK.defaultMapColor());

        // One step to the east moves everything on the map to the west.
        map = TerrainMap.draw(helper.getLevel(), helper.absolutePos(CENTER.relative(Direction.EAST)), size);
        assertColor(helper, map, size, middle - 1, middle, here.defaultMapColor());
        helper.succeed();
    }

    static void mapShowsHeights(GameTestHelper helper) {
        int size = 9;
        int middle = size / 2;
        for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-5, -1, -5), CENTER.offset(5, -1, 5))) {
            helper.setBlock(pos, Blocks.GOLD_BLOCK);
        }
        helper.setBlock(CENTER, Blocks.GOLD_BLOCK);
        helper.setBlock(CENTER.above(), Blocks.GOLD_BLOCK);
        int[] map = TerrainMap.draw(helper.getLevel(), helper.absolutePos(CENTER), size);
        MapColor gold = Blocks.GOLD_BLOCK.defaultMapColor();
        helper.assertValueEqual(map[middle * size + middle], gold.calculateARGBColor(MapColor.Brightness.HIGH), "color of a hill");
        helper.assertValueEqual(map[(middle + 1) * size + middle], gold.calculateARGBColor(MapColor.Brightness.LOW),
                "color south of a hill");
        helper.assertValueEqual(map[(middle - 1) * size + middle], gold.calculateARGBColor(MapColor.Brightness.NORMAL),
                "color of flat land");
        helper.succeed();
    }

    /** The map may not load or generate the world around it. */
    static void mapLeavesOutWhatIsNotLoaded(GameTestHelper helper) {
        BlockPos farAway = helper.absolutePos(CENTER).east(1_000_000);
        for (int color : TerrainMap.draw(helper.getLevel(), farAway, 40)) {
            helper.assertValueEqual(color, TerrainMap.UNKNOWN_COLOR, "color far away");
        }
        helper.assertFalse(helper.getLevel().isLoaded(farAway), "the map loads the world");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(
                iron, new ItemStack(Items.GLASS), iron,
                redstone, new ItemStack(Items.COMPASS), redstone,
                iron, new ItemStack(ModItems.WIRE.get()), iron)), ModItems.NAVIGATION_TABLET.get());
        helper.succeed();
    }
}
