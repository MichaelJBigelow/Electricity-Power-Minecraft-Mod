package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ComputerBlock;
import io.github.michaeljbigelow.electricitypower.block.ComputerBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PaintColor;
import io.github.michaeljbigelow.electricitypower.computer.PaintStroke;
import io.github.michaeljbigelow.electricitypower.computer.PaintTip;
import io.github.michaeljbigelow.electricitypower.computer.WeatherReport;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

/** The Computer without its Printers. */
final class ComputerTests {
    static final BlockPos COMPUTER = new BlockPos(8, 4, 8);
    /** Until the outlets and the machines have noticed a change. */
    static final int SETTLE = 5;

    private ComputerTests() {
    }

    /** A source and an outlet in the south, which is behind the machine. */
    static void power(GameTestHelper helper, BlockPos machine) {
        NetworkTests.source(helper, machine.south(2));
        helper.setBlock(machine.south(), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
    }

    static ComputerBlockEntity computer(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, ComputerBlockEntity.class);
    }

    static ComputerMenu open(GameTestHelper helper, BlockPos pos, Player player) {
        return (ComputerMenu) computer(helper, pos).createMenu(1, player.getInventory(), player);
    }

    static void paint(GameTestHelper helper, BlockPos pos, Player player, PaintColor color, int x, int y) {
        open(helper, pos, player).paint(player, Optional.of(
                new PaintStroke(color, PaintTip.LARGE, List.of(new PaintStroke.Point(x, y), new PaintStroke.Point(x + 20, y)))));
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper) {
        takesPowerOnlyAtTheBack(helper, ModBlocks.COMPUTER.get());
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper, Block machine) {
        helper.setBlock(COMPUTER, machine);
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            sequence.thenExecute(() -> {
                        NetworkTests.source(helper, COMPUTER.relative(side, 2));
                        helper.setBlock(COMPUTER.relative(side), ModBlocks.OUTLET.get().defaultBlockState()
                                .setValue(OutletBlock.FACING, side.getOpposite()));
                    })
                    .thenExecuteAfter(SETTLE, () -> {
                        helper.assertBlockProperty(COMPUTER, ComputerBlock.POWERED, side == Direction.SOUTH);
                        helper.setBlock(COMPUTER.relative(side), Blocks.AIR);
                        helper.setBlock(COMPUTER.relative(side, 2), Blocks.AIR);
                    })
                    .thenExecuteAfter(SETTLE, () -> helper.assertBlockProperty(COMPUTER, ComputerBlock.POWERED, false));
        }
        sequence.thenSucceed();
    }

    /** It only uses power while it is on, and the dialog knows all of it. */
    static void powerButtonTurnsItOnAndOff(GameTestHelper helper) {
        helper.setBlock(COMPUTER, ModBlocks.COMPUTER.get());
        power(helper, COMPUTER);
        BlockPos outlet = helper.absolutePos(COMPUTER.south());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ComputerMenu menu = open(helper, COMPUTER, player);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    menu.broadcastChanges();
                    helper.assertTrue(menu.isPowered() && !menu.isOn() && !menu.isRunning(), "A new computer is on");
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 0L, "load while it is off");
                    helper.assertTrue(menu.clickMenuButton(player, ComputerMenu.POWER_BUTTON), "The button does not work");
                })
                .thenExecuteAfter(SETTLE, () -> {
                    menu.broadcastChanges();
                    helper.assertTrue(menu.isRunning(), "The computer is not on");
                    helper.assertBlockProperty(COMPUTER, ComputerBlock.ON, true);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 40L, "load while it is on");
                    helper.setBlock(COMPUTER.south(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    menu.broadcastChanges();
                    helper.assertTrue(menu.isOn() && !menu.isRunning(), "The computer runs without power");
                    menu.clickMenuButton(player, ComputerMenu.POWER_BUTTON);
                    helper.assertBlockProperty(COMPUTER, ComputerBlock.ON, false);
                    helper.assertFalse(menu.clickMenuButton(player, 3) || menu.clickMenuButton(player, -1), "There are more buttons");
                })
                .thenSucceed();
    }

    static void keepsThePaintingWhenSaved(GameTestHelper helper) {
        helper.setBlock(COMPUTER, ModBlocks.COMPUTER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        assertKeepsPainting(helper);
        paint(helper, COMPUTER, player, PaintColor.RED, 40, 50);
        helper.assertTrue(computer(helper, COMPUTER).canvas().get(50, 50) == PaintColor.RED.mapId(), "Nothing was painted");
        assertKeepsPainting(helper);
        open(helper, COMPUTER, player).paint(player, Optional.empty());
        helper.assertTrue(computer(helper, COMPUTER).canvas().isEmpty(), "The canvas is not empty");
        assertKeepsPainting(helper);
        helper.succeed();
    }

    private static void assertKeepsPainting(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ComputerBlockEntity computer = computer(helper, COMPUTER);
        BlockEntity loaded = BlockEntity.loadStatic(computer.getBlockPos(), computer.getBlockState(),
                computer.saveWithFullMetadata(registries), registries);
        helper.assertTrue(loaded instanceof ComputerBlockEntity copy
                && Arrays.equals(copy.canvas().copyColors(), computer.canvas().copyColors()), "The painting has changed");
    }

    /** The canvas and a map have to have the same number of pixels. */
    static void canvasIsAsBigAsAMap(GameTestHelper helper) {
        var map = MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, Level.OVERWORLD);
        helper.assertValueEqual(new Canvas().copyColors().length, map.colors.length, "pixels");
        helper.succeed();
    }

    static void closesWhenTheBlockIsGone(GameTestHelper helper) {
        helper.setBlock(COMPUTER, ModBlocks.COMPUTER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(COMPUTER.north())));
        ComputerMenu menu = open(helper, COMPUTER, player);
        helper.assertTrue(menu.stillValid(player), "The dialog closes again");
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(COMPUTER.north())).add(0, 40, 0));
        helper.assertFalse(menu.stillValid(player), "The dialog stays open far away");
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(COMPUTER.north())));
        helper.setBlock(COMPUTER, Blocks.AIR);
        helper.assertFalse(menu.stillValid(player), "The dialog stays open without the computer");
        helper.succeed();
    }

    /** Everybody who looks at the same Computer sees what the others paint. */
    static void findsTheOtherPlayers(GameTestHelper helper) {
        helper.setBlock(COMPUTER, ModBlocks.COMPUTER.get());
        helper.setBlock(COMPUTER.above(), ModBlocks.COMPUTER.get());
        List<ServerPlayer> players = List.of(helper.makeMockServerPlayerInLevel(), helper.makeMockServerPlayerInLevel(),
                helper.makeMockServerPlayerInLevel(), helper.makeMockServerPlayerInLevel());
        try {
            players.get(0).containerMenu = open(helper, COMPUTER, players.get(0));
            players.get(1).containerMenu = open(helper, COMPUTER, players.get(1));
            players.get(2).containerMenu = open(helper, COMPUTER.above(), players.get(2));
            helper.assertValueEqual(computer(helper, COMPUTER).otherViewers(players.get(0)), List.of(players.get(1)), "viewers");
            helper.assertValueEqual(computer(helper, COMPUTER.above()).otherViewers(players.get(2)), List.of(), "viewers above");
        } finally {
            players.forEach(helper.getLevel().getServer().getPlayerList()::remove);
        }
        helper.succeed();
    }

    /** Has to run alone, because it changes the weather. */
    static void knowsTheWeather(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(COMPUTER);
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether == null || WeatherReport.at(nether, pos) == WeatherReport.NONE, "There is weather in the Nether");
        WeatherReport expected = switch (level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel())) {
            case NONE -> WeatherReport.CLOUDY;
            case SNOW -> WeatherReport.SNOW;
            case RAIN -> WeatherReport.THUNDERSTORM;
        };
        level.setRainLevel(1);
        level.setThunderLevel(1);
        WeatherReport storm = WeatherReport.at(level, pos);
        level.setRainLevel(0);
        level.setThunderLevel(0);
        helper.assertTrue(storm == expected, "The report is " + storm + " instead of " + expected);
        helper.assertTrue(WeatherReport.at(level, pos) == WeatherReport.CLEAR, "It does not clear up");
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (var machine : List.of(ModBlocks.COMPUTER.get(), ModBlocks.PRINTER.get())) {
            WireTests.placeLooking(helper, new ItemStack(machine), COMPUTER, Direction.EAST);
            helper.assertBlockPresent(machine, COMPUTER);
            helper.assertBlockProperty(COMPUTER, ComputerBlock.FACING, Direction.WEST);
            helper.assertBlockProperty(COMPUTER, ComputerBlock.ON, false);
            helper.setBlock(COMPUTER, Blocks.AIR);
        }
        helper.succeed();
    }

    static void haveRecipes(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        ItemStack button = new ItemStack(Items.STONE_BUTTON);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron,
                new ItemStack(Items.GLASS), redstone, copper, button, wire, button)), ModItems.COMPUTER.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, new ItemStack(Items.PAPER), iron,
                copper, new ItemStack(Items.DYE.pick(DyeColor.BLACK)), redstone, iron, wire, iron)),
                ModItems.PRINTER.get());
        helper.succeed();
    }
}
