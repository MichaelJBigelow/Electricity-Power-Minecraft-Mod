package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageRadioBlockEntity;
import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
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
import org.jspecify.annotations.Nullable;

/** The Vintage Radio: its power, its channels and its programs. */
final class VintageRadioTests {
    private static final BlockPos RADIO = new BlockPos(8, 4, 8);
    /** Until the outlet and the radio have noticed a change. */
    private static final int SETTLE = 5;

    private VintageRadioTests() {
    }

    /** Places a radio whose front is in the north. */
    private static void radio(GameTestHelper helper, boolean on) {
        helper.setBlock(RADIO, ModBlocks.VINTAGE_RADIO.get().defaultBlockState().setValue(VintageRadioBlock.ON, on));
    }

    /** An outlet on one side of the radio. Its front faces the radio. */
    private static void outlet(GameTestHelper helper, Direction side) {
        helper.setBlock(RADIO.relative(side),
                ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, side.getOpposite()));
    }

    private static void assertPlaying(GameTestHelper helper, @Nullable RadioProgram program, String when) {
        helper.assertTrue(VintageRadioBlock.playing(helper.getBlockState(RADIO)) == program, "wrong program " + when);
    }

    static void takesPowerOnlyAtTheBack(GameTestHelper helper) {
        radio(helper, true);
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            sequence.thenExecute(() -> {
                NetworkTests.source(helper, RADIO.relative(side, 2));
                outlet(helper, side);
            }).thenExecuteAfter(SETTLE, () -> {
                assertPlaying(helper, side == Direction.SOUTH ? RadioProgram.onChannel(1) : null, "with an outlet in the " + side);
                helper.setBlock(RADIO.relative(side), Blocks.AIR);
                helper.setBlock(RADIO.relative(side, 2), Blocks.AIR);
            }).thenExecuteAfter(SETTLE, () -> assertPlaying(helper, null, "without the outlet in the " + side));
        }
        sequence.thenSucceed();
    }

    static void rightClickGoesThroughThePrograms(GameTestHelper helper) {
        radio(helper, false);
        NetworkTests.source(helper, RADIO.south(2));
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (int round = 0; round < 2; round++) {
                        assertPlaying(helper, null, "while it is off");
                        for (RadioProgram program : RadioProgram.values()) {
                            helper.useBlock(RADIO, player);
                            assertPlaying(helper, program, "instead of " + program);
                        }
                        helper.useBlock(RADIO, player);
                    }
                    helper.assertBlockProperty(RADIO, VintageRadioBlock.ON, false);
                    helper.assertBlockProperty(RADIO, VintageRadioBlock.CHANNEL, 1);
                })
                .thenSucceed();
    }

    /** Every program starts from the beginning. The time is saved, and players nearby get the same data. */
    static void remembersWhenTheProgramStarted(GameTestHelper helper) {
        radio(helper, false);
        NetworkTests.source(helper, RADIO.south(2));
        outlet(helper, Direction.SOUTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VintageRadioBlockEntity radio = helper.getBlockEntity(RADIO, VintageRadioBlockEntity.class);
        long[] started = new long[1];
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.useBlock(RADIO, player);
                    started[0] = helper.getLevel().getGameTime();
                    helper.assertValueEqual(radio.startedAt(), started[0], "start on channel 1");
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(radio.startedAt(), started[0], "start after a while");
                    helper.assertValueEqual(radio.secondsSinceStart(), 1.0, "seconds after 20 ticks");
                    var registries = helper.getLevel().registryAccess();
                    var loaded = new VintageRadioBlockEntity(radio.getBlockPos(), radio.getBlockState());
                    loaded.loadWithComponents(
                            TagValueInput.create(ProblemReporter.DISCARDING, registries, radio.getUpdateTag(registries)));
                    helper.assertValueEqual(loaded.startedAt(), started[0], "saved start");
                    helper.useBlock(RADIO, player);
                    helper.assertValueEqual(radio.startedAt(), helper.getLevel().getGameTime(), "start on channel 2");
                })
                .thenSucceed();
    }

    /** It uses 20 W, which is just what one Small Wind Turbine supplies. */
    static void runsOnOneSmallWindTurbine(GameTestHelper helper) {
        helper.setBlock(RADIO.south().above(), ModBlocks.SMALL_WIND_TURBINE.get());
        outlet(helper, Direction.SOUTH);
        radio(helper, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos outlet = helper.absolutePos(RADIO.south());
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 0L, "load while it is off");
                    helper.useBlock(RADIO, player);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(outlet).load(), 20L, "load while it is on");
                    assertPlaying(helper, RadioProgram.onChannel(1), "with one turbine");
                })
                .thenSucceed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        WireTests.placeLooking(helper, new ItemStack(ModBlocks.VINTAGE_RADIO.get()), RADIO, Direction.EAST);
        helper.assertBlockProperty(RADIO, VintageRadioBlock.FACING, Direction.WEST);
        helper.assertBlockProperty(RADIO, VintageRadioBlock.ON, false);
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack planks = new ItemStack(Items.DARK_OAK_PLANKS);
        for (ItemStack wool : List.of(new ItemStack(Items.WOOL.white()), new ItemStack(Items.WOOL.blue()))) {
            CraftingInput input = CraftingInput.of(3, 3, List.of(planks, planks, planks, wool, new ItemStack(Items.REDSTONE),
                    new ItemStack(Items.COPPER_INGOT), planks, new ItemStack(ModItems.WIRE.get()), planks));
            ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .orElseThrow().value().assemble(input);
            helper.assertTrue(result.is(ModItems.VINTAGE_RADIO.get()), "The recipe makes " + result);
        }
        helper.succeed();
    }
}
