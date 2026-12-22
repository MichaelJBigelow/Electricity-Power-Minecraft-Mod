package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.LogicGateBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.menu.RedstoneConverterMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Redstone Converter: both directions, all sides, and the dialog that the wrench opens. */
final class RedstoneConverterTests {
    private static final BlockPos CONVERTER = new BlockPos(7, 4, 7);
    /** Enough for the network, the converter and the network again. */
    private static final int SETTLE = 2 * NetworkTests.SETTLE;

    private RedstoneConverterTests() {
    }

    private static BlockState converter(Direction electricity, Direction redstone, boolean electricityInput) {
        return ModBlocks.REDSTONE_CONVERTER.get().defaultBlockState()
                .setValue(RedstoneConverterBlock.ELECTRICITY, electricity)
                .setValue(RedstoneConverterBlock.REDSTONE, redstone)
                .setValue(RedstoneConverterBlock.ELECTRICITY_INPUT, electricityInput);
    }

    /** The signal that a block on the given side of the converter gets from it. */
    private static int signalAt(GameTestHelper helper, Direction side) {
        return helper.getLevel().getSignal(helper.absolutePos(CONVERTER), side.getOpposite());
    }

    private static void assertPowered(GameTestHelper helper, boolean expected) {
        helper.assertBlockProperty(CONVERTER, RedstoneConverterBlock.POWERED, expected);
    }

    private static void clear(GameTestHelper helper) {
        helper.setBlock(CONVERTER, Blocks.AIR);
        for (Direction side : Direction.values()) {
            helper.setBlock(CONVERTER.relative(side), Blocks.AIR);
        }
    }

    /** For every pair of sides: power at the electricity side gives a signal at the redstone side and nowhere else. */
    static void electricityToRedstone(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction electricity : Direction.values()) {
            for (Direction redstone : Direction.values()) {
                if (electricity == redstone) {
                    continue;
                }
                sequence.thenExecute(() -> {
                    helper.setBlock(CONVERTER, converter(electricity, redstone, true));
                    NetworkTests.source(helper, CONVERTER.relative(electricity));
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    for (Direction side : Direction.values()) {
                        helper.assertValueEqual(signalAt(helper, side), side == redstone ? 15 : 0,
                                "signal at " + side + " from " + electricity + " to " + redstone);
                    }
                    helper.setBlock(CONVERTER.relative(electricity), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    helper.assertValueEqual(signalAt(helper, redstone), 0, "signal without power");
                    clear(helper);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** For every pair of sides: a signal at the redstone side gives power at the electricity side and nowhere else. */
    static void redstoneToElectricity(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction electricity : Direction.values()) {
            for (Direction redstone : Direction.values()) {
                if (electricity == redstone) {
                    continue;
                }
                sequence.thenExecute(() -> {
                    helper.setBlock(CONVERTER, converter(electricity, redstone, false));
                    for (Direction side : Direction.values()) {
                        if (side != redstone) {
                            NetworkTests.wire(helper, CONVERTER.relative(side), side);
                        }
                    }
                    helper.setBlock(CONVERTER.relative(redstone), Blocks.REDSTONE_BLOCK);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    for (Direction side : Direction.values()) {
                        helper.assertValueEqual(signalAt(helper, side), 0, "signal at " + side);
                        if (side != redstone) {
                            NetworkTests.assertEnergized(helper, CONVERTER.relative(side), side == electricity);
                        }
                    }
                    helper.setBlock(CONVERTER.relative(redstone), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    NetworkTests.assertEnergized(helper, CONVERTER.relative(electricity), false);
                    clear(helper);
                });
            }
        }
        sequence.thenSucceed();
    }

    /** Redstone at the other sides does nothing, and does not get through to the redstone side either. */
    static void ignoresRedstoneAtOtherSides(GameTestHelper helper) {
        BlockPos other = CONVERTER.above(2);
        helper.setBlock(CONVERTER, converter(Direction.SOUTH, Direction.NORTH, false));
        helper.setBlock(CONVERTER.east(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(CONVERTER.west(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(other, converter(Direction.SOUTH, Direction.NORTH, true));
        helper.setBlock(other.north(), Blocks.REDSTONE_LAMP);
        helper.setBlock(other.above(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(SETTLE, () -> {
            assertPowered(helper, false);
            helper.assertBlockProperty(other.north(), RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    /** The signal goes through a block of stone to the lamp behind it, and ends when the converter is broken. */
    static void signalGoesThroughASolidBlock(GameTestHelper helper) {
        BlockPos lamp = CONVERTER.north(2);
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
        helper.setBlock(CONVERTER.north(), Blocks.STONE);
        helper.setBlock(CONVERTER, converter(Direction.SOUTH, Direction.NORTH, true));
        NetworkTests.source(helper, CONVERTER.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
                    helper.setBlock(CONVERTER.south(), Blocks.AIR);
                })
                // The lamp of the game waits for four ticks before it turns off.
                .thenExecuteAfter(SETTLE + 6, () -> {
                    helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
                    NetworkTests.source(helper, CONVERTER.south());
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
                    helper.setBlock(CONVERTER, Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE + 6, () ->
                        helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false))
                .thenSucceed();
    }

    /** Redstone dust turns towards the redstone side only, and works as output and as input. */
    static void connectsToRedstoneDust(GameTestHelper helper) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CONVERTER.relative(side).below(), Blocks.STONE);
        }
        helper.setBlock(CONVERTER, converter(Direction.UP, Direction.NORTH, true));
        helper.setBlock(CONVERTER.north(), Blocks.REDSTONE_WIRE);
        helper.setBlock(CONVERTER.east(), Blocks.REDSTONE_WIRE);
        NetworkTests.source(helper, CONVERTER.above());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(CONVERTER.north(), RedstoneWireBlock.POWER, 15);
                    helper.assertBlockProperty(CONVERTER.north(), RedstoneWireBlock.SOUTH, RedstoneSide.SIDE);
                    helper.assertBlockProperty(CONVERTER.east(), RedstoneWireBlock.POWER, 0);
                    helper.setBlock(CONVERTER, converter(Direction.UP, Direction.EAST, false));
                    NetworkTests.wire(helper, CONVERTER.above(), Direction.UP);
                    helper.setBlock(CONVERTER.east(2), Blocks.REDSTONE_BLOCK);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, true);
                    NetworkTests.assertEnergized(helper, CONVERTER.above(), true);
                    helper.assertBlockProperty(CONVERTER.north(), RedstoneWireBlock.POWER, 0);
                })
                .thenSucceed();
    }

    /** The electricity is only a signal, so it cannot run a lamp. It can switch a gate that has a supply of its own. */
    static void addsNoSupply(GameTestHelper helper) {
        BlockPos outlet = CONVERTER.south();
        helper.setBlock(CONVERTER, converter(Direction.SOUTH, Direction.NORTH, false));
        helper.setBlock(CONVERTER.north(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
        helper.setBlock(outlet.above(), ModBlocks.LAMP.get());

        BlockPos second = CONVERTER.east(4);
        BlockPos gate = second.south();
        helper.setBlock(second, converter(Direction.SOUTH, Direction.NORTH, false));
        helper.setBlock(second.north(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(gate, ModBlocks.OR_GATE.get().defaultBlockState().setValue(LogicGateBlock.FACING, Direction.EAST));
        NetworkTests.source(helper, gate.west());
        helper.setBlock(gate.east(), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
        helper.setBlock(gate.east().above(), ModBlocks.LAMP.get());
        helper.startSequence()
                .thenExecuteAfter(3 * SETTLE, () -> {
                    helper.assertBlockProperty(outlet, OutletBlock.OVERLOADED, true);
                    helper.assertBlockProperty(outlet.above(), LampBlock.LIT, false);
                    helper.assertBlockProperty(gate.east().above(), LampBlock.LIT, true);
                    helper.setBlock(second.north(), Blocks.AIR);
                })
                .thenExecuteAfter(3 * SETTLE, () -> helper.assertBlockProperty(gate.east().above(), LampBlock.LIT, false))
                .thenSucceed();
    }

    static void electricityFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.Plane.HORIZONTAL) {
            BlockPos pos = new BlockPos(2 + 2 * look.get2DDataValue(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.REDSTONE_CONVERTER.get()), pos, look);
            helper.assertTrue(helper.getBlockState(pos) == converter(look.getOpposite(), look, true),
                    "looking " + look + " gives " + helper.getBlockState(pos));
        }
        helper.succeed();
    }

    static void correctsAWrongState(GameTestHelper helper) {
        BlockPos second = CONVERTER.east(3);
        BlockState wrong = converter(Direction.SOUTH, Direction.NORTH, true).setValue(RedstoneConverterBlock.POWERED, true);
        BlockState alsoWrong = wrong.setValue(RedstoneConverterBlock.ELECTRICITY_INPUT, false);
        Runnable check = () -> {
            assertPowered(helper, false);
            helper.assertBlockProperty(second, RedstoneConverterBlock.POWERED, false);
        };
        helper.setBlock(CONVERTER, wrong);
        helper.setBlock(second, alsoWrong);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    check.run();
                    helper.setBlock(CONVERTER, wrong);
                    helper.setBlock(second, alsoWrong);
                })
                .thenExecuteAfter(SETTLE, check)
                .thenSucceed();
    }

    private static RedstoneConverterMenu open(GameTestHelper helper, Player player) {
        return (RedstoneConverterMenu) ModBlocks.REDSTONE_CONVERTER.get()
                .dialog(helper.getLevel(), helper.absolutePos(CONVERTER)).createMenu(1, player.getInventory(), player);
    }

    private static void assertMenu(GameTestHelper helper, RedstoneConverterMenu menu, Direction electricity, Direction redstone,
            boolean electricityInput) {
        helper.assertTrue(helper.getBlockState(CONVERTER).setValue(RedstoneConverterBlock.POWERED, false)
                == converter(electricity, redstone, electricityInput), "the block is " + helper.getBlockState(CONVERTER));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.electricitySide(), electricity, "electricity side in the dialog");
        helper.assertValueEqual(menu.redstoneSide(), redstone, "redstone side in the dialog");
        helper.assertValueEqual(menu.isElectricityInput(), electricityInput, "direction in the dialog");
    }

    static void dialogChangesTheSides(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(CONVERTER.south(2))));
        helper.setBlock(CONVERTER, converter(Direction.SOUTH, Direction.NORTH, true));
        RedstoneConverterMenu menu = open(helper, player);
        assertMenu(helper, menu, Direction.SOUTH, Direction.NORTH, true);
        helper.assertTrue(menu.stillValid(player), "the dialog closes at once");

        helper.assertTrue(menu.clickMenuButton(player, RedstoneConverterMenu.electricityButton(Direction.UP)), "electricity to the top");
        assertMenu(helper, menu, Direction.UP, Direction.NORTH, true);
        helper.assertTrue(menu.clickMenuButton(player, RedstoneConverterMenu.redstoneButton(Direction.WEST)), "redstone to the west");
        assertMenu(helper, menu, Direction.UP, Direction.WEST, true);
        // Both cannot be on the same side, so they change places.
        helper.assertTrue(menu.clickMenuButton(player, RedstoneConverterMenu.redstoneButton(Direction.UP)), "redstone to the top");
        assertMenu(helper, menu, Direction.WEST, Direction.UP, true);
        helper.assertTrue(menu.clickMenuButton(player, RedstoneConverterMenu.electricityButton(Direction.UP)), "electricity to the top");
        assertMenu(helper, menu, Direction.UP, Direction.WEST, true);
        helper.assertTrue(menu.clickMenuButton(player, RedstoneConverterMenu.SWAP_BUTTON), "other direction");
        assertMenu(helper, menu, Direction.UP, Direction.WEST, false);

        helper.assertTrue(!menu.clickMenuButton(player, RedstoneConverterMenu.electricityButton(Direction.UP)), "nothing to change");
        helper.assertTrue(!menu.clickMenuButton(player, -1), "there is no button -1");
        helper.assertTrue(!menu.clickMenuButton(player, RedstoneConverterMenu.SWAP_BUTTON + 1), "there is no such button");
        assertMenu(helper, menu, Direction.UP, Direction.WEST, false);

        helper.setBlock(CONVERTER, Blocks.STONE);
        helper.assertTrue(!menu.stillValid(player), "the dialog stays open without the block");
        helper.assertTrue(!menu.clickMenuButton(player, RedstoneConverterMenu.SWAP_BUTTON), "the block is gone");
        menu.broadcastChanges();
        helper.assertBlockPresent(Blocks.STONE, CONVERTER);
        helper.succeed();
    }

    /** The signal moves with the side, and turning the converter around cuts it off. */
    static void outputFollowsTheDialog(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(CONVERTER, converter(Direction.SOUTH, Direction.NORTH, true));
        NetworkTests.source(helper, CONVERTER.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(signalAt(helper, Direction.NORTH), 15, "signal in the north");
                    open(helper, player).clickMenuButton(player, RedstoneConverterMenu.redstoneButton(Direction.EAST));
                    helper.assertValueEqual(signalAt(helper, Direction.NORTH), 0, "signal in the north right after the click");
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(signalAt(helper, Direction.NORTH), 0, "signal in the north");
                    helper.assertValueEqual(signalAt(helper, Direction.EAST), 15, "signal in the east");
                    helper.setBlock(CONVERTER.south(), Blocks.AIR);
                    NetworkTests.wire(helper, CONVERTER.south(), Direction.SOUTH);
                    helper.setBlock(CONVERTER.east(), Blocks.REDSTONE_BLOCK);
                    open(helper, player).clickMenuButton(player, RedstoneConverterMenu.SWAP_BUTTON);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(signalAt(helper, Direction.EAST), 0, "signal at the input");
                    NetworkTests.assertEnergized(helper, CONVERTER.south(), true);
                })
                .thenSucceed();
    }

    /** The wrench opens the dialog and changes nothing by itself. An empty hand does not open it. */
    static void wrenchOpensTheDialog(GameTestHelper helper) {
        BlockState state = converter(Direction.SOUTH, Direction.NORTH, true);
        helper.setBlock(CONVERTER, state);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CONVERTER);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setPos(Vec3.atCenterOf(pos.above()));
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "an empty hand opens the dialog");
            for (boolean sneaking : List.of(false, true)) {
                ItemStack wrench = new ItemStack(ModItems.WRENCH.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                player.setShiftKeyDown(sneaking);
                player.gameMode.useItemOn(player, level, wrench, InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(player.containerMenu instanceof RedstoneConverterMenu, "the wrench does not open the dialog");
                helper.assertTrue(helper.getBlockState(CONVERTER) == state, "the wrench has changed the block");
                player.closeContainer();
            }
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, iron, iron, new ItemStack(ModItems.WIRE.get()),
                new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.REDSTONE), iron, iron, iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.REDSTONE_CONVERTER.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
