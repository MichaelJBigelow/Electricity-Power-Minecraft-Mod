package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DaylightSensorBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.menu.DaylightSensorMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The Daylight Sensor and its dialog. */
final class DaylightSensorTests {
    /** The sensor looks at the sky every 20 ticks, and then the network has to settle. */
    private static final int LOOK = 25;
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;
    private static final BlockPos SENSOR = new BlockPos(5, 3, 7);
    private static final BlockPos OUTLET = SENSOR.east(2);
    private static final BlockPos LAMP = OUTLET.north();

    private DaylightSensorTests() {
    }

    private static BlockState state(Direction front, boolean inverted) {
        return ModBlocks.DAYLIGHT_SENSOR.get().defaultBlockState().setValue(DaylightSensorBlock.FACING, front)
                .setValue(DaylightSensorBlock.INVERTED, inverted);
    }

    private static void line(GameTestHelper helper, boolean inverted) {
        NetworkTests.source(helper, SENSOR.west());
        helper.setBlock(SENSOR, state(Direction.NORTH, inverted));
        NetworkTests.wire(helper, SENSOR.east(), Direction.EAST);
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get());
        helper.setBlock(LAMP, ModBlocks.LAMP.get());
    }

    private static void assertWorks(GameTestHelper helper, boolean sunlight, boolean works) {
        helper.assertBlockProperty(SENSOR, DaylightSensorBlock.SUNLIGHT, sunlight);
        helper.assertBlockProperty(LAMP, LampBlock.LIT, works);
    }

    /** @param inverted whether the switch in the dialog is on the right */
    static void followsTheSun(GameTestHelper helper, boolean inverted) {
        helper.setTime(NOON);
        line(helper, inverted);
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, true, !inverted);
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, false, inverted);
                    helper.setTime(NOON);
                })
                .thenExecuteAfter(LOOK, () -> assertWorks(helper, true, !inverted))
                .thenSucceed();
    }

    /** Light spreads in a thread of its own, so this waits for it instead of counting ticks. */
    static void needsAClearSky(GameTestHelper helper) {
        helper.setTime(NOON);
        line(helper, false);
        helper.startSequence()
                .thenWaitUntil(() -> assertWorks(helper, true, true))
                .thenExecute(() -> helper.setBlock(SENSOR.above(), Blocks.STONE))
                .thenWaitUntil(() -> assertWorks(helper, false, false))
                .thenExecute(() -> helper.setBlock(SENSOR.above(), Blocks.GLASS))
                .thenWaitUntil(() -> assertWorks(helper, true, true))
                .thenSucceed();
    }

    /** Rain makes no difference, but a thunderstorm does. */
    static void isDarkInAThunderstorm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setTime(NOON);
        line(helper, false);
        helper.startSequence()
                .thenWaitUntil(() -> assertWorks(helper, true, true))
                .thenExecute(() -> level.setRainLevel(1))
                .thenExecuteAfter(LOOK, () -> {
                    boolean sunlight = helper.getBlockState(SENSOR).getValue(DaylightSensorBlock.SUNLIGHT);
                    level.setRainLevel(sunlight ? 1 : 0);
                    helper.assertTrue(sunlight, "no sunlight in the rain");
                    level.setThunderLevel(1);
                })
                .thenExecuteAfter(LOOK, () -> {
                    level.setRainLevel(0);
                    level.setThunderLevel(0);
                    assertWorks(helper, false, false);
                })
                .thenSucceed();
    }

    /** For every front, feeds an inverted sensor from every side at night. Power only passes from the left to the right and back. */
    static void connectsOnlyLeftAndRight(GameTestHelper helper) {
        helper.setTime(MIDNIGHT);
        var sequence = helper.startSequence();
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (Direction fed : Direction.values()) {
                boolean end = fed.getAxis() == front.getClockWise().getAxis();
                sequence.thenExecute(() -> WireTests.surround(helper, state(front, true), fed))
                        .thenExecuteAfter(LOOK, () -> WireTests.assertPowerLeaves(helper, fed,
                                end ? Set.of(fed.getOpposite()) : Set.of()));
            }
        }
        sequence.thenExecute(() -> helper.setTime(NOON)).thenSucceed();
    }

    static void dialogMovesTheSwitch(GameTestHelper helper) {
        helper.setTime(NOON);
        helper.setBlock(SENSOR, state(Direction.NORTH, false).setValue(DaylightSensorBlock.SUNLIGHT, true));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DaylightSensorMenu menu = (DaylightSensorMenu) ModBlocks.DAYLIGHT_SENSOR.get()
                .dialog(helper.getLevel(), helper.absolutePos(SENSOR)).createMenu(1, player.getInventory(), player);
        helper.assertFalse(menu.isInverted(), "the switch is on the right");
        helper.assertTrue(menu.hasSunlight(), "no sunlight");
        helper.assertFalse(menu.clickMenuButton(player, DaylightSensorMenu.SUNLIGHT_BUTTON), "it is already on the left");
        helper.assertTrue(menu.clickMenuButton(player, DaylightSensorMenu.NO_SUNLIGHT_BUTTON), "to the right");
        helper.assertBlockProperty(SENSOR, DaylightSensorBlock.INVERTED, true);
        menu.broadcastChanges();
        helper.assertTrue(menu.isInverted(), "the switch is on the left");
        helper.assertTrue(menu.clickMenuButton(player, DaylightSensorMenu.SUNLIGHT_BUTTON), "to the left");
        helper.assertBlockProperty(SENSOR, DaylightSensorBlock.INVERTED, false);
        for (int button : new int[] {-1, 2}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        helper.setBlock(SENSOR, Blocks.STONE);
        helper.assertFalse(menu.clickMenuButton(player, DaylightSensorMenu.NO_SUNLIGHT_BUTTON), "the block is gone");
        helper.succeed();
    }

    static void rightClickOpensTheDialog(GameTestHelper helper) {
        helper.setBlock(SENSOR, state(Direction.NORTH, false));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(SENSOR, player);
        helper.assertTrue(player.containerMenu instanceof DaylightSensorMenu, "no dialog");
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /** The front faces the player, unless the wire that they click would not be connected then. */
    static void turnsToTheWire(GameTestHelper helper) {
        BlockPos alone = new BlockPos(3, 2, 3);
        helper.setBlock(alone.below(), Blocks.STONE);
        ItemStack sensor = new ItemStack(ModItems.DAYLIGHT_SENSOR.get());
        PlacementTests.click(helper, sensor.copy(), alone.below(), Direction.UP, Direction.SOUTH.toYRot(), 0);
        helper.assertBlockProperty(alone, DaylightSensorBlock.FACING, Direction.NORTH);
        BlockPos wire = new BlockPos(10, 2, 8);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (Direction look : Direction.Plane.HORIZONTAL) {
                BlockPos pos = wire.relative(side);
                NetworkTests.wire(helper, wire, side);
                helper.setBlock(pos, Blocks.AIR);
                PlacementTests.click(helper, sensor.copy(), wire, side, look.toYRot(), 0);
                Direction front = helper.getBlockState(pos).getValue(DaylightSensorBlock.FACING);
                helper.assertTrue(front.getAxis() != side.getAxis(), "at " + side + " looking " + look + ": front " + front);
                helper.setBlock(pos, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        CraftingInput input = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, new ItemStack(Items.GLASS), ItemStack.EMPTY,
                wire, new ItemStack(Items.LAPIS_LAZULI), wire, iron, iron, iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.DAYLIGHT_SENSOR.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
