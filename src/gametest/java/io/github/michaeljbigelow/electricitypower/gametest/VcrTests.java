package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.VcrBlock;
import io.github.michaeljbigelow.electricitypower.block.VcrBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.tv.TvProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

/** The VCR and its tapes, and the TV next to it. */
final class VcrTests {
    private static final BlockPos TV = new BlockPos(8, 4, 8);
    /** On the left of the TV, for somebody who stands in front of it in the north. */
    private static final BlockPos VCR = TV.east();
    /** Until the outlets and the machines have noticed a change. */
    private static final int SETTLE = 5;

    private VcrTests() {
    }

    private static ItemStack tape(TvVideo video) {
        return new ItemStack(ModItems.VHS_TAPES.get(video).get());
    }

    private static Player holding(GameTestHelper helper, GameType mode, ItemStack stack) {
        Player player = helper.makeMockPlayer(mode);
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** A source and an outlet in the south, which is behind the machine. */
    private static void power(GameTestHelper helper, BlockPos machine) {
        NetworkTests.source(helper, machine.south(2));
        helper.setBlock(machine.south(), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
    }

    /** A TV on channel 2 and an empty VCR next to it. Both have power, and their fronts are in the north. */
    private static void tvAndVcr(GameTestHelper helper) {
        helper.setBlock(TV, ModBlocks.VINTAGE_TV.get().defaultBlockState().setValue(VintageTvBlock.ON, true)
                .setValue(VintageTvBlock.CHANNEL, 2));
        helper.setBlock(VCR, ModBlocks.VCR.get());
        power(helper, TV);
        power(helper, VCR);
    }

    private static VcrBlockEntity vcr(GameTestHelper helper) {
        return helper.getBlockEntity(VCR, VcrBlockEntity.class);
    }

    private static void assertShows(GameTestHelper helper, @Nullable TvVideo video, String when) {
        TvProgram program = helper.getBlockEntity(TV, VintageTvBlockEntity.class).program();
        helper.assertTrue((program == null ? null : program.video()) == video, "The TV shows " + program + " " + when);
    }

    private static void assertHolds(GameTestHelper helper, Player player, @Nullable Item item, String when) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(item == null ? held.isEmpty() : held.is(item), "The player holds " + held + " " + when);
    }

    /** Only the left, the top and the right of the TV, wherever its front is. The front of the VCR does not matter. */
    static void playsOnlyOnTheLeftTopAndRight(GameTestHelper helper) {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            helper.setBlock(TV, ModBlocks.VINTAGE_TV.get().defaultBlockState().setValue(VintageTvBlock.FACING, front));
            Set<Direction> connected = Set.of(Direction.UP, front.getClockWise(), front.getCounterClockWise());
            for (Direction side : Direction.values()) {
                for (Direction vcrFront : Direction.Plane.HORIZONTAL) {
                    BlockPos pos = TV.relative(side);
                    helper.setBlock(pos, ModBlocks.VCR.get().defaultBlockState().setValue(VcrBlock.FACING, vcrFront)
                            .setValue(VcrBlock.POWERED, true));
                    VcrBlockEntity vcr = helper.getBlockEntity(pos, VcrBlockEntity.class);
                    vcr.exchange(tape(TvVideo.BALLOON_LAND));
                    helper.assertTrue(vcr.playing() == TvVideo.BALLOON_LAND, "The VCR does not play");
                    boolean plays = helper.getBlockEntity(TV, VintageTvBlockEntity.class).tape() != null;
                    helper.assertValueEqual(plays, connected.contains(side),
                            "tape on a TV that faces " + front + " with the VCR in the " + side);
                    vcr.exchange(ItemStack.EMPTY);
                    helper.setBlock(pos, Blocks.AIR);
                }
            }
        }
        helper.succeed();
    }

    /** Two blocks away is too far, also with another VCR in between. */
    static void hasToTouchTheTv(GameTestHelper helper) {
        helper.setBlock(TV, ModBlocks.VINTAGE_TV.get());
        helper.setBlock(TV.above(), ModBlocks.VCR.get());
        helper.setBlock(TV.above(2), ModBlocks.VCR.get().defaultBlockState().setValue(VcrBlock.POWERED, true));
        VcrBlockEntity far = helper.getBlockEntity(TV.above(2), VcrBlockEntity.class);
        far.exchange(tape(TvVideo.PLAY_SAFE));
        helper.assertTrue(far.playing() == TvVideo.PLAY_SAFE, "The VCR does not play");
        helper.assertTrue(helper.getBlockEntity(TV, VintageTvBlockEntity.class).tape() == null, "The VCR is too far away");
        helper.succeed();
    }

    static void rightClickPutsTheTapeInAndTakesItOut(GameTestHelper helper) {
        tvAndVcr(helper);
        Player player = holding(helper, GameType.SURVIVAL, tape(TvVideo.BALLOON_LAND));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, TvVideo.POTATO_JETPACKS, "while the VCR is empty");
                    helper.useBlock(VCR, player);
                    assertHolds(helper, player, null, "after putting in the tape");
                    helper.assertBlockProperty(VCR, VcrBlock.ON, true);
                    assertShows(helper, TvVideo.BALLOON_LAND, "with the tape");
                    helper.useBlock(VCR, player);
                    assertHolds(helper, player, ModItems.VHS_TAPES.get(TvVideo.BALLOON_LAND).get(), "after taking out the tape");
                    helper.assertBlockProperty(VCR, VcrBlock.ON, false);
                    assertShows(helper, TvVideo.POTATO_JETPACKS, "after taking out the tape");
                })
                .thenSucceed();
    }

    static void anotherTapeReplacesTheFirst(GameTestHelper helper) {
        tvAndVcr(helper);
        Player player = holding(helper, GameType.SURVIVAL, tape(TvVideo.BALLOON_LAND));
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> helper.useBlock(VCR, player))
                .thenExecuteAfter(SETTLE, () -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, tape(TvVideo.DOGGONE_TIRED));
                    helper.useBlock(VCR, player);
                    assertHolds(helper, player, ModItems.VHS_TAPES.get(TvVideo.BALLOON_LAND).get(), "after changing the tape");
                    assertShows(helper, TvVideo.DOGGONE_TIRED, "with the second tape");
                    helper.assertValueEqual(vcr(helper).startedAt(), helper.getLevel().getGameTime(), "start of the second tape");
                })
                .thenSucceed();
    }

    /** With something else in the hand, the tape goes to another slot. */
    static void otherItemsTakeTheTapeOut(GameTestHelper helper) {
        tvAndVcr(helper);
        vcr(helper).exchange(tape(TvVideo.PLAY_SAFE));
        Player player = holding(helper, GameType.SURVIVAL, new ItemStack(Items.STICK));
        helper.useBlock(VCR, player);
        assertHolds(helper, player, Items.STICK, "after taking out the tape");
        helper.assertTrue(player.getInventory().contains(tape(TvVideo.PLAY_SAFE)), "The tape is lost");
        helper.assertTrue(vcr(helper).tape().isEmpty(), "The tape is still in the VCR");
        helper.useBlock(VCR, player);
        assertHolds(helper, player, Items.STICK, "after a click on the empty VCR");
        helper.succeed();
    }

    static void creativePlayersKeepOneTape(GameTestHelper helper) {
        tvAndVcr(helper);
        Player player = holding(helper, GameType.CREATIVE, tape(TvVideo.PLAY_SAFE));
        helper.useBlock(VCR, player);
        assertHolds(helper, player, ModItems.VHS_TAPES.get(TvVideo.PLAY_SAFE).get(), "after putting in the tape");
        vcr(helper).exchange(tape(TvVideo.PLAY_SAFE));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().setItem(5, tape(TvVideo.PLAY_SAFE));
        helper.useBlock(VCR, player);
        assertHolds(helper, player, null, "although there is already such a tape");
        vcr(helper).exchange(tape(TvVideo.BALLOON_LAND));
        helper.useBlock(VCR, player);
        assertHolds(helper, player, ModItems.VHS_TAPES.get(TvVideo.BALLOON_LAND).get(), "after taking out a new tape");
        helper.succeed();
    }

    /** The tape stays in the VCR during a power cut and starts from its beginning afterwards. */
    static void needsPower(GameTestHelper helper) {
        tvAndVcr(helper);
        long[] started = new long[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    vcr(helper).exchange(tape(TvVideo.PIGS_IN_A_POLKA));
                    started[0] = vcr(helper).startedAt();
                    helper.assertValueEqual(started[0], helper.getLevel().getGameTime(), "start");
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(vcr(helper).startedAt(), started[0], "start after a while");
                    // Not the source, because the two outlets are next to each other and pass on power.
                    helper.setBlock(VCR.south(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(VCR, VcrBlock.ON, true);
                    assertShows(helper, TvVideo.POTATO_JETPACKS, "without power for the VCR");
                    power(helper, VCR);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    assertShows(helper, TvVideo.PIGS_IN_A_POLKA, "when the power is back");
                    helper.assertTrue(vcr(helper).startedAt() > started[0] + SETTLE, "The tape goes on after a power cut");
                    helper.setBlock(TV.south(), Blocks.AIR);
                })
                .thenExecuteAfter(SETTLE, () -> assertShows(helper, null, "without power for the TV"))
                .thenSucceed();
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper) {
        helper.setBlock(VCR, ModBlocks.VCR.get());
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            sequence.thenExecute(() -> {
                        NetworkTests.source(helper, VCR.relative(side, 2));
                        helper.setBlock(VCR.relative(side), ModBlocks.OUTLET.get().defaultBlockState()
                                .setValue(OutletBlock.FACING, side.getOpposite()));
                    })
                    .thenExecuteAfter(SETTLE, () -> {
                        helper.assertBlockProperty(VCR, VcrBlock.POWERED, side == Direction.SOUTH);
                        helper.setBlock(VCR.relative(side), Blocks.AIR);
                        helper.setBlock(VCR.relative(side, 2), Blocks.AIR);
                    })
                    .thenExecuteAfter(SETTLE, () -> helper.assertBlockProperty(VCR, VcrBlock.POWERED, false));
        }
        sequence.thenSucceed();
    }

    static void usesPowerOnlyWithATape(GameTestHelper helper) {
        helper.setBlock(VCR, ModBlocks.VCR.get());
        power(helper, VCR);
        BlockPos outlet = helper.absolutePos(VCR.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 0L, "load of the empty VCR");
                    vcr(helper).exchange(tape(TvVideo.A_IS_FOR_ATOM));
                })
                .thenExecuteAfter(SETTLE, () ->
                        helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 15L, "load with a tape"))
                .thenSucceed();
    }

    /** Nobody would notice another channel while the tape plays. The TV comes back on the channel that it had before. */
    static void clickOnTheTvOnlyTurnsItOffDuringATape(GameTestHelper helper) {
        tvAndVcr(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    vcr(helper).exchange(tape(TvVideo.THE_COBWEB_HOTEL));
                    long started = vcr(helper).startedAt();
                    helper.useBlock(TV, player);
                    helper.assertBlockProperty(TV, VintageTvBlock.ON, false);
                    assertShows(helper, null, "while it is off");
                    helper.useBlock(TV, player);
                    helper.assertBlockProperty(TV, VintageTvBlock.ON, true);
                    helper.assertBlockProperty(TV, VintageTvBlock.CHANNEL, 2);
                    assertShows(helper, TvVideo.THE_COBWEB_HOTEL, "after turning it on again");
                    helper.assertValueEqual(vcr(helper).startedAt(), started, "start of the tape");
                    vcr(helper).exchange(ItemStack.EMPTY);
                    helper.useBlock(TV, player);
                    helper.assertBlockProperty(TV, VintageTvBlock.CHANNEL, 3);
                })
                .thenSucceed();
    }

    static void dropsTheTapeWhenItBreaks(GameTestHelper helper) {
        helper.setBlock(VCR, ModBlocks.VCR.get());
        vcr(helper).exchange(tape(TvVideo.THE_GOLDEN_EGG));
        helper.destroyBlock(VCR);
        helper.succeedWhen(() -> helper.assertItemEntityPresent(ModItems.VHS_TAPES.get(TvVideo.THE_GOLDEN_EGG).get(), VCR, 2));
    }

    static void keepsTheTapeWhenSaved(GameTestHelper helper) {
        helper.setBlock(VCR, ModBlocks.VCR.get());
        VcrBlockEntity vcr = vcr(helper);
        vcr.exchange(tape(TvVideo.THE_FRIENDLY_GHOST));
        var registries = helper.getLevel().registryAccess();
        // The same data is sent to the players nearby. Their TVs have to know which tape it is.
        var loaded = new VcrBlockEntity(vcr.getBlockPos(), vcr.getBlockState());
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, vcr.getUpdateTag(registries)));
        helper.assertTrue(loaded.video() == TvVideo.THE_FRIENDLY_GHOST, "The tape is now " + loaded.tape());
        helper.assertTrue(vcr.startedAt() > 0, "The VCR did not notice the tape");
        helper.assertValueEqual(loaded.startedAt(), vcr.startedAt(), "start");
        vcr.exchange(ItemStack.EMPTY);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, vcr.getUpdateTag(registries)));
        helper.assertTrue(loaded.tape().isEmpty(), "The VCR is not empty after taking out the tape");
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.VCR.get()), VCR, Direction.EAST);
        helper.assertBlockProperty(VCR, VcrBlock.FACING, Direction.WEST);
        helper.assertBlockProperty(VCR, VcrBlock.ON, false);
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        assertCrafts(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron, new ItemStack(Items.GLASS),
                new ItemStack(Items.REDSTONE), new ItemStack(Items.COPPER_INGOT), iron, new ItemStack(ModItems.WIRE.get()), iron)),
                ModItems.VCR.get());
        helper.succeed();
    }

    static void everyTapeHasRecipe(GameTestHelper helper) {
        ItemStack nugget = new ItemStack(Items.IRON_NUGGET);
        ItemStack kelp = new ItemStack(Items.DRIED_KELP);
        helper.assertValueEqual(ModItems.VHS_TAPES.size(), 10, "tapes");
        ModItems.VHS_TAPES.forEach((video, tape) -> assertCrafts(helper, CraftingInput.of(3, 2, List.of(nugget,
                new ItemStack(Items.DYE.pick(video.label())), nugget, kelp, new ItemStack(Items.PAPER), kelp)), tape.get()));
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, CraftingInput input, Item item) {
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(item) && result.getCount() == 1, "The recipe makes " + result);
    }
}
