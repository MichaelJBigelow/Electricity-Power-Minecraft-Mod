package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DimmableLight;
import io.github.michaeljbigelow.electricitypower.block.DimmerSwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.MicrowaveBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.UvLightBlock;
import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.EnumSet;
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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The Dimmer Switch, its dialog, and the lamps behind it. */
final class DimmerTests {
    private static final BlockPos SOURCE = new BlockPos(3, 3, 7);
    private static final BlockPos DIMMER = SOURCE.east(2);
    private static final BlockPos OUTLET = DIMMER.east(2);
    private static final BlockPos LAMP = OUTLET.north();
    private static final int SETTLE = NetworkTests.SETTLE;

    private DimmerTests() {
    }

    static BlockState state(Direction front, int dial) {
        return ModBlocks.DIMMER_SWITCH.get().defaultBlockState().setValue(DimmerSwitchBlock.FACING, front)
                .setValue(DimmerSwitchBlock.DIAL, dial);
    }

    /** A source, a wire, the dimmer, a wire and an outlet that faces north. */
    private static void line(GameTestHelper helper) {
        NetworkTests.source(helper, SOURCE);
        NetworkTests.wire(helper, SOURCE.east(), Direction.EAST);
        helper.setBlock(DIMMER, state(Direction.NORTH, 10));
        NetworkTests.wire(helper, DIMMER.east(), Direction.EAST);
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get());
    }

    private static void turn(GameTestHelper helper, int dial) {
        helper.setBlock(DIMMER, state(Direction.NORTH, dial));
    }

    private static void assertLight(GameTestHelper helper, BlockPos pos, int expected) {
        BlockState state = helper.getBlockState(pos);
        helper.assertValueEqual(state.getLightEmission(helper.getLevel(), helper.absolutePos(pos)), expected, "light of " + state);
    }

    private static void assertLoad(GameTestHelper helper, long expected) {
        helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)).load(), expected, "load");
    }

    /** Turns the knob down and up again. The outlet stays on all the time, so the lamp has to notice the level itself. */
    static void lampFollowsTheDial(GameTestHelper helper) {
        line(helper);
        helper.setBlock(LAMP, ModBlocks.LAMP.get());
        int[] light = {0, 2, 3, 5, 6, 8, 9, 11, 12, 14, 15};
        var sequence = helper.startSequence();
        for (int dial : new int[] {10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0, 1, 5, 10}) {
            sequence.thenExecute(() -> turn(helper, dial)).thenExecuteAfter(SETTLE, () -> {
                helper.assertBlockProperty(OUTLET, OutletBlock.POWERED, dial > 0);
                helper.assertBlockProperty(LAMP, LampBlock.LIT, dial > 0);
                helper.assertBlockProperty(LAMP, DimmableLight.POWER, dial > 0 ? dial : 10);
                assertLight(helper, LAMP, light[dial]);
                if (dial > 0) {
                    assertLoad(helper, dial);
                }
            });
        }
        sequence.thenSucceed();
    }

    /** A lamp that is placed while the knob is already turned down. */
    static void newLampIsDimmed(GameTestHelper helper) {
        line(helper);
        turn(helper, 4);
        helper.setBlock(LAMP.below(), Blocks.STONE);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> PlacementTests.click(helper, new ItemStack(ModItems.LAMP.get()), LAMP.below(), Direction.UP, 0, 0))
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
                    helper.assertBlockProperty(LAMP, DimmableLight.POWER, 4);
                    assertLoad(helper, 4);
                })
                .thenSucceed();
    }

    /** A generator can supply ten lamps, or twelve that are dimmed to 80 %. */
    static void dimmingEndsAnOverload(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 3, 7);
        PowerLimitTests.burningGenerator(helper, generator);
        helper.setBlock(generator.east(), state(Direction.UP, 10));
        for (int i = 2; i <= 13; i++) {
            helper.setBlock(generator.east(i), ModBlocks.OUTLET.get());
            helper.setBlock(generator.east(i).north(), ModBlocks.LAMP.get());
        }
        BlockPos last = generator.east(13).north();
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(last, LampBlock.LIT, false);
                    helper.setBlock(generator.east(), state(Direction.UP, 8));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    // 12 lamps with 8 W each
                    helper.assertBlockProperty(last, LampBlock.LIT, true);
                    helper.assertBlockProperty(last, DimmableLight.POWER, 8);
                })
                .thenSucceed();
    }

    /** Only lamps can be dimmed. A machine runs at every position but 0, and uses its full power. */
    static void machinesAreNotDimmed(GameTestHelper helper) {
        line(helper);
        turn(helper, 1);
        helper.setBlock(LAMP, ModBlocks.MICROWAVE.get().defaultBlockState()
                .setValue(MicrowaveBlock.FACING, Direction.NORTH).setValue(MicrowaveBlock.ON, true));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(LAMP, MicrowaveBlock.POWERED, true);
                    turn(helper, 0);
                })
                .thenExecuteAfter(SETTLE, () -> helper.assertBlockProperty(LAMP, MicrowaveBlock.POWERED, false))
                .thenSucceed();
    }

    /** For every front, feeds a dimmer from every side. */
    static void connectsAllSidesButTheFront(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            for (Direction fed : Direction.values()) {
                Set<Direction> expected = EnumSet.noneOf(Direction.class);
                if (fed != front) {
                    expected.addAll(Faces.directions(Faces.allExcept(front)));
                    expected.remove(fed);
                }
                sequence.thenExecute(() -> WireTests.surround(helper, state(front, 3), fed))
                        .thenExecuteAfter(SETTLE, () -> WireTests.assertPowerLeaves(helper, fed, expected));
            }
        }
        sequence.thenSucceed();
    }

    static void uvLightHelpsLess(GameTestHelper helper) {
        BlockPos light = OUTLET.below();
        BlockPos crop = light.below();
        line(helper);
        turn(helper, 2);
        helper.setBlock(OUTLET, ModBlocks.WIRE_JUNCTION.get());
        helper.setBlock(light, ModBlocks.UV_LIGHT.get());
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
        // Wheat needs light to grow at all.
        helper.setBlock(crop.north(), Blocks.GLOWSTONE);
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertBlockProperty(light, UvLightBlock.LIT, true);
                    assertLight(helper, light, 1);
                    ServerLevel level = helper.getLevel();
                    int[] growth = new int[2];
                    for (int row = 0; row < 2; row++) {
                        BlockState state = helper.getBlockState(light).setValue(DimmableLight.POWER, row == 0 ? 2 : 10);
                        for (int i = 0; i < 30_000; i++) {
                            helper.setBlock(crop, Blocks.WHEAT);
                            state.randomTick(level, helper.absolutePos(light), level.getRandom());
                            growth[row] += helper.getBlockState(crop).getValue(CropBlock.AGE);
                        }
                    }
                    double ratio = (double) growth[0] / growth[1];
                    helper.assertTrue(growth[1] > 500 && ratio > 0.13 && ratio < 0.27,
                            "Wheat grew " + growth[0] + " times with 20 % and " + growth[1] + " times with 100 %");
                })
                .thenSucceed();
    }

    private static DimmerSwitchMenu open(GameTestHelper helper, Player player) {
        return (DimmerSwitchMenu) ModBlocks.DIMMER_SWITCH.get().dialog(helper.getLevel(), helper.absolutePos(DIMMER))
                .createMenu(1, player.getInventory(), player);
    }

    /** Only whole tick marks can be chosen, no matter what a client sends. */
    static void dialogTurnsTheKnob(GameTestHelper helper) {
        helper.setBlock(DIMMER, state(Direction.NORTH, 10));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DimmerSwitchMenu menu = open(helper, player);
        helper.assertValueEqual(menu.dial(), 10, "dial");
        for (int dial : new int[] {0, 7, 10, 3}) {
            helper.assertTrue(menu.clickMenuButton(player, dial), "turning to " + dial);
            helper.assertBlockProperty(DIMMER, DimmerSwitchBlock.DIAL, dial);
            menu.broadcastChanges();
            helper.assertValueEqual(menu.dial(), dial, "dial");
        }
        for (int button : new int[] {-1, 3, 11, 30}) {
            helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " changes something");
        }
        // Somebody else turns it.
        helper.setBlock(DIMMER, state(Direction.NORTH, 6));
        menu.broadcastChanges();
        helper.assertValueEqual(menu.dial(), 6, "dial");
        helper.setBlock(DIMMER, Blocks.STONE);
        helper.assertFalse(menu.clickMenuButton(player, 1), "the block is gone");
        helper.succeed();
    }

    static void rightClickOpensTheDialog(GameTestHelper helper) {
        helper.setBlock(DIMMER, state(Direction.NORTH, 10));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.useBlock(DIMMER, player);
        helper.assertTrue(player.containerMenu instanceof DimmerSwitchMenu, "no dialog");
        helper.assertBlockProperty(DIMMER, DimmerSwitchBlock.DIAL, 10);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModItems.DIMMER_SWITCH.get()), pos, look);
            helper.assertBlockProperty(pos, DimmerSwitchBlock.FACING, look.getOpposite());
            helper.assertBlockProperty(pos, DimmerSwitchBlock.DIAL, 10);
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(1, 3, List.of(new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.REDSTONE),
                new ItemStack(ModItems.WIRE_JUNCTION.get())));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.DIMMER_SWITCH.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
