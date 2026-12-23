package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.menu.VintageTvMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.tv.TvChannels;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Vintage TV: its power, its channels and its dialog. */
final class VintageTvTests {
    private static final BlockPos TV = new BlockPos(8, 4, 8);
    /** Until the outlet and the TV have noticed a change. */
    private static final int SETTLE = 5;
    private static final TvChannels OTHER_CHANNELS =
            new TvChannels(Collections.nCopies(TvChannels.COUNT, "aaaaaaaaaaa"));

    private VintageTvTests() {
    }

    /** Places a TV whose front is in the north. */
    private static void tv(GameTestHelper helper, boolean on) {
        helper.setBlock(TV, ModBlocks.VINTAGE_TV.get().defaultBlockState().setValue(VintageTvBlock.ON, on));
    }

    /** A source and an outlet on one side of the TV. The front of the outlet faces the TV. */
    private static void outlet(GameTestHelper helper, Direction side) {
        NetworkTests.source(helper, TV.relative(side, 2));
        outletFacing(helper, side, side.getOpposite());
    }

    private static void outletFacing(GameTestHelper helper, Direction side, Direction front) {
        helper.setBlock(TV.relative(side), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, front));
    }

    private static void assertRunning(GameTestHelper helper, boolean running, String when) {
        helper.assertValueEqual(VintageTvBlock.isRunning(helper.getBlockState(TV)), running, "running " + when);
    }

    private static void assertChannel(GameTestHelper helper, boolean on, int channel) {
        helper.assertBlockProperty(TV, VintageTvBlock.ON, on);
        helper.assertBlockProperty(TV, VintageTvBlock.CHANNEL, channel);
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper) {
        tv(helper, true);
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            sequence.thenExecute(() -> outlet(helper, side))
                    .thenExecuteAfter(SETTLE, () -> {
                        assertRunning(helper, side == Direction.SOUTH, "with an outlet in the " + side);
                        helper.setBlock(TV.relative(side), Blocks.AIR);
                        helper.setBlock(TV.relative(side, 2), Blocks.AIR);
                    })
                    .thenExecuteAfter(SETTLE, () -> assertRunning(helper, false, "without the outlet in the " + side));
        }
        sequence.thenSucceed();
    }

    /** Neither the wrong side of an outlet nor any other block with power is enough. */
    static void needsTheFrontOfAnOutlet(GameTestHelper helper) {
        tv(helper, true);
        NetworkTests.source(helper, TV.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertRunning(helper, false, "at a source");
                    NetworkTests.source(helper, TV.south(2));
                    outletFacing(helper, Direction.SOUTH, Direction.EAST);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRunning(helper, false, "at the side of an outlet");
                    outletFacing(helper, Direction.SOUTH, Direction.NORTH);
                })
                .thenExecuteAfter(SETTLE, () -> assertRunning(helper, true, "at the front of an outlet"))
                .thenSucceed();
    }

    static void rightClickGoesThroughTheChannels(GameTestHelper helper) {
        tv(helper, false);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertChannel(helper, false, 1);
                    for (int round = 0; round < 2; round++) {
                        for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
                            helper.useBlock(TV, player);
                            assertChannel(helper, true, channel);
                            assertRunning(helper, true, "on channel " + channel);
                        }
                        helper.useBlock(TV, player);
                        assertChannel(helper, false, 1);
                    }
                })
                .thenSucceed();
    }

    /** Without power, a click only turns the TV on and off, and the channel stays. It comes back together with the power. */
    static void keepsTheChannelWithoutPower(GameTestHelper helper) {
        tv(helper, true);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.useBlock(TV, player);
                    helper.useBlock(TV, player);
                    assertChannel(helper, true, 3);
                    helper.setBlock(TV.south(2), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRunning(helper, false, "without power");
                    helper.useBlock(TV, player);
                    assertChannel(helper, false, 3);
                    helper.useBlock(TV, player);
                    assertChannel(helper, true, 3);
                    NetworkTests.source(helper, TV.south(2));
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertRunning(helper, true, "when the power is back");
                    assertChannel(helper, true, 3);
                })
                .thenSucceed();
    }

    static void playsTheVideoOnlyOnChannelTwo(GameTestHelper helper) {
        tv(helper, false);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertPlaying(helper, null, "while it is off");
                    for (int channel = 1; channel <= TvChannels.COUNT; channel++) {
                        helper.useBlock(TV, player);
                        assertPlaying(helper, channel == 2 ? TvVideo.POTATO_JETPACKS : null, "on channel " + channel);
                    }
                    helper.setBlock(TV, helper.getBlockState(TV).setValue(VintageTvBlock.CHANNEL, 2));
                    helper.setBlock(TV.south(2), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertPlaying(helper, null, "without power"))
                .thenSucceed();
    }

    private static void assertPlaying(GameTestHelper helper, @Nullable TvVideo video, String when) {
        helper.assertTrue(VintageTvBlock.playing(helper.getBlockState(TV)) == video, "wrong video " + when);
    }

    /** The video starts from the beginning after every change of the channel and when the power comes back, but not in between. */
    static void remembersWhenTheVideoStarted(GameTestHelper helper) {
        tv(helper, false);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VintageTvBlockEntity tv = helper.getBlockEntity(TV, VintageTvBlockEntity.class);
        long[] started = new long[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.useBlock(TV, player);
                    helper.useBlock(TV, player);
                    started[0] = helper.getLevel().getGameTime();
                    helper.assertValueEqual(tv.startedAt(), started[0], "start on channel 2");
                })
                .thenExecuteAfter(SETTLE, () -> {
                    tv.setChannels(OTHER_CHANNELS);
                    helper.assertValueEqual(tv.startedAt(), started[0], "start after a while");
                    helper.setBlock(TV.south(2), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> NetworkTests.source(helper, TV.south(2)))
                .thenExecuteAfter(SETTLE, () -> {
                    assertPlaying(helper, TvVideo.POTATO_JETPACKS, "when the power is back");
                    helper.assertTrue(tv.startedAt() >= started[0] + 2 * SETTLE, "The video goes on after a power cut");
                })
                .thenSucceed();
    }

    static void usesPowerOnlyWhileItIsOn(GameTestHelper helper) {
        tv(helper, false);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos outlet = helper.absolutePos(TV.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 0L, "load while it is off");
                    helper.useBlock(TV, player);
                })
                .thenExecuteAfter(SETTLE, () ->
                        helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 30L, "load while it is on"))
                .thenSucceed();
    }

    /** A Small Wind Turbine alone is too weak. The TV can still be turned off, which ends the overload. */
    static void overloadTurnsTheScreenOff(GameTestHelper helper) {
        BlockPos turbine = TV.south().above();
        helper.setBlock(turbine, ModBlocks.SMALL_WIND_TURBINE.get());
        outletFacing(helper, Direction.SOUTH, Direction.NORTH);
        tv(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertRunning(helper, false, "with 20 W");
                    helper.assertBlockProperty(TV.south(), OutletBlock.OVERLOADED, true);
                    helper.useBlock(TV, player);
                    assertChannel(helper, false, 1);
                })
                .thenExecuteAfter(SETTLE, () -> helper.assertBlockProperty(TV.south(), OutletBlock.OVERLOADED, false))
                .thenSucceed();
    }

    /** Sneaking and right-clicking is for the dialog, so it leaves the channel alone. */
    static void sneakingDoesNotChangeTheChannel(GameTestHelper helper) {
        tv(helper, true);
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.useBlock(TV, player);
                    assertChannel(helper, true, 1);
                })
                .thenSucceed();
    }

    /** The mock players of the tests cannot get the channels that are sent along with the dialog, so it is opened directly. */
    static void dialogSavesTheChannels(GameTestHelper helper) {
        tv(helper, false);
        VintageTvBlockEntity tv = helper.getBlockEntity(TV, VintageTvBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(TV.north(2))));
        VintageTvMenu menu = (VintageTvMenu) tv.createMenu(1, player.getInventory(), player);
        helper.assertValueEqual(menu.channels(), TvChannels.DEFAULT, "channels of a new TV");
        helper.assertTrue(menu.stillValid(player), "the dialog closes right away");
        menu.save(player, OTHER_CHANNELS);
        helper.assertValueEqual(tv.channels(), OTHER_CHANNELS, "channels after saving");

        player.setPos(Vec3.atCenterOf(helper.absolutePos(TV.north(2))).add(0, 40, 0));
        helper.assertFalse(menu.stillValid(player), "the dialog works from far away");
        helper.succeed();
    }

    static void keepsItsChannelsWhenSaved(GameTestHelper helper) {
        tv(helper, true);
        outlet(helper, Direction.SOUTH);
        helper.runAfterDelay(SETTLE, () -> checkSavedData(helper));
    }

    private static void checkSavedData(GameTestHelper helper) {
        VintageTvBlockEntity tv = helper.getBlockEntity(TV, VintageTvBlockEntity.class);
        tv.setChannels(OTHER_CHANNELS);
        var registries = helper.getLevel().registryAccess();
        // The same data is sent to the players nearby.
        var loaded = new VintageTvBlockEntity(tv.getBlockPos(), tv.getBlockState());
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, tv.getUpdateTag(registries)));
        helper.assertValueEqual(loaded.channels(), OTHER_CHANNELS, "channels");
        helper.assertTrue(tv.startedAt() > 0, "The TV did not notice that it was turned on");
        helper.assertValueEqual(loaded.startedAt(), tv.startedAt(), "start");
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.VINTAGE_TV.get()), TV, Direction.EAST);
        helper.assertBlockProperty(TV, VintageTvBlock.FACING, Direction.WEST);
        assertChannel(helper, false, 1);
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        for (ItemStack planks : List.of(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.CHERRY_PLANKS))) {
            CraftingInput input = CraftingInput.of(3, 3, List.of(planks, planks, planks, new ItemStack(Items.GLASS),
                    new ItemStack(Items.REDSTONE), new ItemStack(Items.COPPER_INGOT), planks, new ItemStack(ModItems.WIRE.get()),
                    planks));
            ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .orElseThrow().value().assemble(input);
            helper.assertTrue(result.is(ModItems.VINTAGE_TV.get()), "The recipe makes " + result);
        }
        helper.succeed();
    }
}
