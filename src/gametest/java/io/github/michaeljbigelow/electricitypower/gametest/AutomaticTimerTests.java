package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.menu.AutomaticTimerMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.timer.TimerSchedule;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Automatic Timer and its dialog. */
final class AutomaticTimerTests {
    /** The timer looks at the clock every 20 ticks, and then the network has to settle. */
    private static final int LOOK = 25;
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;
    private static final BlockPos TIMER = new BlockPos(5, 3, 7);
    private static final BlockPos OUTLET = TIMER.east();
    private static final BlockPos LAMP = OUTLET.north();

    private AutomaticTimerTests() {
    }

    private static BlockState state(Direction front) {
        return ModBlocks.AUTOMATIC_TIMER.get().defaultBlockState().setValue(AutomaticTimerBlock.FACING, front);
    }

    private static AutomaticTimerBlockEntity timer(GameTestHelper helper) {
        return helper.getBlockEntity(TIMER, AutomaticTimerBlockEntity.class);
    }

    private static void line(GameTestHelper helper) {
        NetworkTests.source(helper, TIMER.west());
        helper.setBlock(TIMER, state(Direction.NORTH));
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get());
        helper.setBlock(LAMP, ModBlocks.LAMP.get());
    }

    private static void assertWorks(GameTestHelper helper, boolean works) {
        helper.assertBlockProperty(TIMER, AutomaticTimerBlock.ON, works);
        helper.assertBlockProperty(LAMP, LampBlock.LIT, works);
    }

    /** A new timer is on at night. */
    static void followsTheClock(GameTestHelper helper) {
        helper.setTime(NOON);
        line(helper);
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, false);
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, true);
                    helper.setTime(NOON);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, false);
                    // From 11 to 1 o'clock
                    timer(helper).setSchedule(new TimerSchedule(44, 52));
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    assertWorks(helper, true);
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, false);
                    helper.setTime(NOON);
                })
                .thenSucceed();
    }

    /** For every front, feeds a timer from every side. */
    static void connectsAllSidesButTheFront(GameTestHelper helper) {
        helper.setTime(MIDNIGHT);
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            for (Direction fed : Direction.values()) {
                Set<Direction> expected = EnumSet.noneOf(Direction.class);
                if (fed != front) {
                    expected.addAll(Faces.directions(Faces.allExcept(front)));
                    expected.remove(fed);
                }
                sequence.thenExecute(() -> WireTests.surround(helper, state(front), fed))
                        .thenExecuteAfter(LOOK, () -> WireTests.assertPowerLeaves(helper, fed, expected));
            }
        }
        sequence.thenExecute(() -> helper.setTime(NOON)).thenSucceed();
    }

    static void dialogSetsTheTimes(GameTestHelper helper) {
        helper.setTime(NOON);
        helper.setBlock(TIMER, state(Direction.NORTH));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AutomaticTimerMenu menu = (AutomaticTimerMenu) ModBlocks.AUTOMATIC_TIMER.get()
                .dialog(helper.getLevel(), helper.absolutePos(TIMER)).createMenu(1, player.getInventory(), player);
        helper.assertValueEqual(menu.schedule(), TimerSchedule.DEFAULT, "schedule");
        helper.assertValueEqual(menu.minuteOfDay() / 60, 12, "hour");
        helper.assertTrue(menu.clickMenuButton(player, AutomaticTimerMenu.onButton(0)), "on at midnight");
        helper.assertTrue(menu.clickMenuButton(player, AutomaticTimerMenu.offButton(95)), "off a quarter before midnight");
        menu.broadcastChanges();
        helper.assertValueEqual(menu.schedule(), new TimerSchedule(0, 95), "schedule");
        helper.assertValueEqual(timer(helper).schedule(), new TimerSchedule(0, 95), "schedule of the block");
        // It does not have to wait until it looks at the clock again.
        helper.assertBlockProperty(TIMER, AutomaticTimerBlock.ON, true);
        for (int button : new int[] {-1, 192, 1000}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        // Somebody else changes it.
        timer(helper).setSchedule(new TimerSchedule(3, 4));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.schedule(), new TimerSchedule(3, 4), "schedule");
        helper.setBlock(TIMER, Blocks.STONE);
        helper.assertFalse(menu.clickMenuButton(player, 1), "the block is gone");
        helper.succeed();
    }

    static void keepsItsTimes(GameTestHelper helper) {
        helper.setBlock(TIMER, state(Direction.NORTH));
        timer(helper).setSchedule(new TimerSchedule(5, 17));
        var saved = timer(helper).saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertValueEqual(saved.getIntOr("turns_on", -1), 5, "saved time");
        helper.assertValueEqual(saved.getIntOr("turns_off", -1), 17, "saved time");
        // Turning the block does not reset it.
        helper.setBlock(TIMER, state(Direction.UP));
        helper.assertValueEqual(timer(helper).schedule(), new TimerSchedule(5, 17), "schedule");
        helper.succeed();
    }

    static void rightClickOpensTheDialog(GameTestHelper helper) {
        helper.setBlock(TIMER, state(Direction.NORTH));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(TIMER, player);
        helper.assertTrue(player.containerMenu instanceof AutomaticTimerMenu, "no dialog");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModItems.AUTOMATIC_TIMER.get()), pos, look);
            helper.assertBlockProperty(pos, AutomaticTimerBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(1, 3, List.of(new ItemStack(Items.CLOCK), new ItemStack(Items.REDSTONE),
                new ItemStack(ModItems.WIRE_JUNCTION.get())));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.AUTOMATIC_TIMER.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
