package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ComputerBlock;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity.Side;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlock;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlockEntity;
import io.github.michaeljbigelow.electricitypower.computer.PaintColor;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import io.github.michaeljbigelow.electricitypower.menu.PrinterMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Printer, and the Computers next to it. */
final class PrinterTests {
    private static final BlockPos PRINTER = ComputerTests.COMPUTER;
    /** The fronts are in the north, so the east is on the left. The Printer is on the right side of this Computer. */
    private static final BlockPos LEFT_COMPUTER = PRINTER.east();
    private static final BlockPos RIGHT_COMPUTER = PRINTER.west();
    private static final int SETTLE = ComputerTests.SETTLE;
    /** Until a map is printed. */
    static final int PRINTED = PrinterBlockEntity.PRINTING_TICKS + 2 * SETTLE;

    private PrinterTests() {
    }

    private static PrinterBlockEntity printer(GameTestHelper helper) {
        return helper.getBlockEntity(PRINTER, PrinterBlockEntity.class);
    }

    private static Player holding(GameTestHelper helper, GameType mode, ItemStack stack) {
        Player player = helper.makeMockPlayer(mode);
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** A Printer between two running Computers. All of them have power. */
    private static void office(GameTestHelper helper) {
        for (BlockPos pos : List.of(LEFT_COMPUTER, RIGHT_COMPUTER)) {
            helper.setBlock(pos, ModBlocks.COMPUTER.get().defaultBlockState().setValue(ComputerBlock.ON, true));
            ComputerTests.power(helper, pos);
        }
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        ComputerTests.power(helper, PRINTER);
    }

    private static PrinterStatus status(GameTestHelper helper, BlockPos computer, Side side) {
        return ComputerTests.computer(helper, computer).printerStatus(side);
    }

    private static void assertStatus(GameTestHelper helper, PrinterStatus expected, String when) {
        PrinterStatus status = status(helper, LEFT_COMPUTER, Side.RIGHT);
        helper.assertTrue(status == expected, "The printer is " + status + " instead of " + expected + " " + when);
    }

    /** The data of the only map that lies around. */
    private static MapItemSavedData printedMap(GameTestHelper helper) {
        List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, PRINTER, 3);
        helper.assertValueEqual(items.size(), 1, "printed maps");
        ItemStack map = items.getFirst().getItem();
        helper.assertTrue(map.is(Items.FILLED_MAP) && map.getCount() == 1, "The printer has made " + map);
        items.getFirst().discard();
        MapItemSavedData data = MapItem.getSavedData(map, helper.getLevel());
        helper.assertTrue(data != null, "The map is empty");
        return data;
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper) {
        ComputerTests.takesPowerOnlyAtTheBack(helper, ModBlocks.PRINTER.get());
    }

    static void rightClickPutsInUpToOneStack(GameTestHelper helper) {
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        Player player = holding(helper, GameType.SURVIVAL, new ItemStack(Items.MAP, 40));
        helper.useBlock(PRINTER, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "The player still holds " + player.getMainHandItem());
        helper.assertValueEqual(printer(helper).paperCount(), 40, "maps after the first click");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MAP, 40));
        for (int i = 0; i < 2; i++) {
            helper.useBlock(PRINTER, player);
            helper.assertValueEqual(printer(helper).paperCount(), 64, "maps in the full printer");
            helper.assertTrue(player.getMainHandItem().is(Items.MAP), "The player holds " + player.getMainHandItem());
            helper.assertValueEqual(player.getMainHandItem().getCount(), 16, "maps that do not fit");
        }
        helper.assertFalse(player.getInventory().contains(stack -> stack.is(Items.FILLED_MAP)), "The click has made a map of the land");
        helper.succeed();
    }

    static void creativePlayersKeepTheirMaps(GameTestHelper helper) {
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        Player player = holding(helper, GameType.CREATIVE, new ItemStack(Items.MAP, 3));
        helper.useBlock(PRINTER, player);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 3, "maps of the player");
        helper.assertValueEqual(printer(helper).paperCount(), 3, "maps in the printer");
        helper.succeed();
    }

    /** An empty hand, other items and maps that are not empty open the dialog. */
    static void otherItemsOpenTheDialog(GameTestHelper helper) {
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        BlockPos pos = helper.absolutePos(PRINTER);
        for (ItemStack stack : List.of(new ItemStack(Items.STICK), new ItemStack(Items.FILLED_MAP), new ItemStack(Items.PAPER))) {
            Player player = holding(helper, GameType.SURVIVAL, stack);
            InteractionResult result = helper.getBlockState(PRINTER).useItemOn(stack, helper.getLevel(), player,
                    InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            helper.assertTrue(result == InteractionResult.TRY_WITH_EMPTY_HAND, stack + " does not open the dialog");
        }
        helper.assertValueEqual(printer(helper).paperCount(), 0, "maps in the printer");
        helper.succeed();
    }

    static void onlySlotTakesOnlyEmptyMaps(GameTestHelper helper) {
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        PrinterBlockEntity printer = printer(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        PrinterMenu menu = (PrinterMenu) printer.createMenu(1, player.getInventory(), player);
        helper.assertValueEqual(menu.slots.size(), 1 + 36, "slots together with those of the player");
        for (ItemStack stack : List.of(new ItemStack(Items.MAP), new ItemStack(Items.FILLED_MAP), new ItemStack(Items.PAPER))) {
            helper.assertValueEqual(menu.slots.getFirst().mayPlace(stack), stack.is(Items.MAP), "slot takes " + stack);
            helper.assertValueEqual(printer.canPlaceItem(0, stack), stack.is(Items.MAP), "hopper puts in " + stack);
        }
        printer.addPaper(2);
        helper.assertFalse(printer.canTakeItem(printer, 0, printer.getItem(0)), "A hopper takes the empty maps out");
        helper.succeed();
    }

    /** Wherever the front of the Computer is. That of the Printer does not matter. */
    static void hasToBeOnTheLeftOrRight(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            helper.setBlock(PRINTER, ModBlocks.COMPUTER.get().defaultBlockState().setValue(ComputerBlock.FACING, front));
            for (Direction direction : Direction.values()) {
                for (Direction printerFront : Direction.Plane.HORIZONTAL) {
                    BlockPos pos = PRINTER.relative(direction);
                    helper.setBlock(pos, ModBlocks.PRINTER.get().defaultBlockState().setValue(PrinterBlock.FACING, printerFront));
                    for (Side side : Side.values()) {
                        // Somebody who looks at the front sees the clockwise side on the left.
                        Direction expected = side == Side.LEFT ? front.getClockWise() : front.getCounterClockWise();
                        helper.assertValueEqual(status(helper, PRINTER, side) != PrinterStatus.NONE, direction == expected,
                                side + " printer of a computer that faces " + front + " with a printer in the " + direction);
                    }
                    helper.setBlock(pos, Blocks.AIR);
                }
            }
        }
        helper.succeed();
    }

    /** The map shows the painting as it was at the click, and nothing else can change it. */
    static void printsThePaintingOnAMap(GameTestHelper helper) {
        office(helper);
        BlockPos outlet = helper.absolutePos(PRINTER.south());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        byte[][] painting = new byte[1][];
        long[] loadBefore = new long[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertStatus(helper, PrinterStatus.NO_PAPER, "without maps");
                    ComputerMenu menu = ComputerTests.open(helper, LEFT_COMPUTER, player);
                    helper.assertFalse(menu.clickMenuButton(player, ComputerMenu.printButton(Side.RIGHT)), "It prints without a map");
                    printer(helper).addPaper(5);
                    assertStatus(helper, PrinterStatus.READY, "with maps");
                    ComputerTests.paint(helper, LEFT_COMPUTER, player, PaintColor.BLUE, 30, 100);
                    painting[0] = ComputerTests.computer(helper, LEFT_COMPUTER).canvas().copyColors();
                    loadBefore[0] = NetworkTests.network(helper).circuit(outlet).load();
                    helper.assertFalse(menu.clickMenuButton(player, ComputerMenu.printButton(Side.LEFT)), "There is no left printer");
                    helper.assertTrue(menu.clickMenuButton(player, ComputerMenu.printButton(Side.RIGHT)), "It does not print");
                    assertStatus(helper, PrinterStatus.PRINTING, "after the click");
                    helper.assertFalse(menu.clickMenuButton(player, ComputerMenu.printButton(Side.RIGHT)), "It prints two at once");
                    ComputerTests.paint(helper, LEFT_COMPUTER, player, PaintColor.RED, 60, 60);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(PRINTER, PrinterBlock.ON, true);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), loadBefore[0] + 20, "load");
                })
                .thenExecuteAfter(PRINTED, () -> {
                    MapItemSavedData map = printedMap(helper);
                    helper.assertTrue(Arrays.equals(map.colors, painting[0]), "The map does not show the painting");
                    helper.assertTrue(map.locked, "The map is not locked");
                    helper.assertValueEqual((int) map.scale, 0, "scale");
                    helper.assertValueEqual(printer(helper).paperCount(), 4, "maps that are left");
                    helper.assertBlockProperty(PRINTER, PrinterBlock.ON, false);
                    assertStatus(helper, PrinterStatus.READY, "at the end");
                })
                .thenSucceed();
    }

    static void worksForTwoComputers(GameTestHelper helper) {
        office(helper);
        printer(helper).addPaper(2);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ComputerTests.paint(helper, LEFT_COMPUTER, player, PaintColor.GREEN, 20, 20);
        ComputerTests.paint(helper, RIGHT_COMPUTER, player, PaintColor.PURPLE, 20, 20);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.assertTrue(
                        ComputerTests.computer(helper, LEFT_COMPUTER).print(Side.RIGHT), "The left computer cannot print"))
                .thenExecuteAfter(PRINTED, () -> {
                    helper.assertTrue(printedMap(helper).colors[20 + 20 * 128] == PaintColor.GREEN.mapId(), "wrong painting");
                    helper.assertTrue(ComputerTests.computer(helper, RIGHT_COMPUTER).print(Side.LEFT), "The right computer cannot print");
                    assertStatus(helper, PrinterStatus.PRINTING, "for the other computer");
                })
                .thenExecuteAfter(PRINTED, () -> {
                    helper.assertTrue(printedMap(helper).colors[20 + 20 * 128] == PaintColor.PURPLE.mapId(), "wrong painting");
                    assertStatus(helper, PrinterStatus.NO_PAPER, "after the last map");
                })
                .thenSucceed();
    }

    /** The painting waits in the Printer, also while the world is saved. */
    static void goesOnAfterAPowerCut(GameTestHelper helper) {
        office(helper);
        printer(helper).addPaper(1);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.assertTrue(
                        ComputerTests.computer(helper, LEFT_COMPUTER).print(Side.RIGHT), "It does not print"))
                .thenExecuteAfter(PrinterBlockEntity.PRINTING_TICKS / 2, () -> helper.setBlock(PRINTER.south(), Blocks.AIR))
                .thenExecuteAfter(PRINTED, () -> {
                    helper.assertItemEntityNotPresent(Items.FILLED_MAP, PRINTER, 3);
                    assertStatus(helper, PrinterStatus.NO_POWER, "without power");
                    var registries = helper.getLevel().registryAccess();
                    BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(PRINTER), helper.getBlockState(PRINTER),
                            printer(helper).saveWithFullMetadata(registries), registries);
                    helper.getLevel().setBlockEntity(loaded);
                    helper.assertTrue(printer(helper) == loaded, "The printer was not loaded");
                    ComputerTests.power(helper, PRINTER);
                })
                .thenExecuteAfter(PrinterBlockEntity.PRINTING_TICKS / 2 + 2 * SETTLE, () -> {
                    printedMap(helper);
                    assertStatus(helper, PrinterStatus.NO_PAPER, "at the end");
                })
                .thenSucceed();
    }

    static void onlyPrintsForARunningComputer(GameTestHelper helper) {
        office(helper);
        printer(helper).addPaper(1);
        helper.setBlock(LEFT_COMPUTER, helper.getBlockState(LEFT_COMPUTER).setValue(ComputerBlock.ON, false));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertStatus(helper, PrinterStatus.READY, "next to a computer that is off");
                    helper.assertFalse(ComputerTests.computer(helper, LEFT_COMPUTER).print(Side.RIGHT), "It prints");
                })
                .thenSucceed();
    }

    /** With a block in front of the Printer, the map comes out at the top. */
    static void mapComesOutAtTheTopIfTheFrontIsBlocked(GameTestHelper helper) {
        office(helper);
        helper.setBlock(PRINTER.north(), Blocks.STONE);
        printer(helper).addPaper(1);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> ComputerTests.computer(helper, LEFT_COMPUTER).print(Side.RIGHT))
                .thenExecuteAfter(PRINTED, () -> {
                    List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM, PRINTER, 3);
                    helper.assertValueEqual(items.size(), 1, "printed maps");
                    helper.assertTrue(items.getFirst().getY() >= helper.absolutePos(PRINTER).getY() + 0.45, "The map is in the printer");
                })
                .thenSucceed();
    }

    static void dropsTheMapsWhenItBreaks(GameTestHelper helper) {
        helper.setBlock(PRINTER, ModBlocks.PRINTER.get());
        printer(helper).addPaper(7);
        helper.destroyBlock(PRINTER);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(Items.MAP, PRINTER, 2));
    }
}
