package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.SolarPanelBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The solar panel. */
final class SolarPanelTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    /** The panel looks at the sky once per second. */
    private static final int LOOK = 25;
    private static final int NOON = 6000;
    private static final int MIDNIGHT = 18000;
    private static final BlockPos PANEL = new BlockPos(8, 5, 8);
    private static final BlockPos OUTLET = PANEL.below(2);
    private static final BlockPos LAMP = OUTLET.south();

    private SolarPanelTests() {
    }

    /** A panel, a wire that leads down, and an outlet with a lamp. */
    private static void panelWithLamp(GameTestHelper helper) {
        helper.setTime(NOON);
        NetworkTests.wire(helper, PANEL.below(), Direction.DOWN);
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
        helper.setBlock(LAMP, ModBlocks.LAMP.get());
        helper.setBlock(PANEL, ModBlocks.SOLAR_PANEL.get());
    }

    private static void assertWorks(GameTestHelper helper, boolean works) {
        helper.assertBlockProperty(PANEL, SolarPanelBlock.SUNNY, works);
        NetworkTests.assertEnergized(helper, PANEL.below(), works);
        helper.assertBlockProperty(LAMP, LampBlock.LIT, works);
    }

    static void worksByDay(GameTestHelper helper) {
        panelWithLamp(helper);
        helper.startSequence()
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, true);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(OUTLET)),
                            new Circuit(40, 10, true), "circuit");
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(LOOK, () -> {
                    assertWorks(helper, false);
                    helper.setTime(NOON);
                })
                .thenExecuteAfter(LOOK, () -> assertWorks(helper, true))
                .thenSucceed();
    }

    /** Light spreads in a thread of its own, and tests do not run in real time. So this waits for it instead of counting ticks. */
    static void needsAClearSky(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        panelWithLamp(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertWorks(helper, true))
                .thenExecute(() -> helper.setBlock(PANEL.above(), Blocks.STONE))
                .thenWaitUntil(() -> assertWorks(helper, false))
                .thenExecute(() -> helper.setBlock(PANEL.above(), Blocks.GLASS))
                .thenWaitUntil(() -> assertWorks(helper, true))
                .thenExecute(() -> level.setRainLevel(1))
                .thenExecuteAfter(LOOK, () -> {
                    level.setRainLevel(0);
                    assertWorks(helper, false);
                })
                .thenWaitUntil(() -> assertWorks(helper, true))
                .thenSucceed();
    }

    static void chargesABankForTheNight(GameTestHelper helper) {
        panelWithLamp(helper);
        BlockPos bank = OUTLET.below();
        helper.setBlock(bank, ModBlocks.POWER_BANK.get());
        helper.startSequence()
                .thenExecuteAfter(LOOK + 100, () -> {
                    double stored = helper.getBlockEntity(bank, PowerBankBlockEntity.class).stored();
                    // 30 of the 40 watts are left over.
                    helper.assertTrue(stored > 30 * 95 / 1200.0 && stored < 30 * 130 / 1200.0, "stored " + stored);
                    helper.getBlockEntity(bank, PowerBankBlockEntity.class).setStored(20);
                    helper.setTime(MIDNIGHT);
                })
                .thenExecuteAfter(LOOK, () -> {
                    helper.setTime(NOON);
                    helper.assertBlockProperty(PANEL, SolarPanelBlock.SUNNY, false);
                    helper.assertBlockProperty(LAMP, LampBlock.LIT, true);
                })
                .thenSucceed();
    }

    static void powerComesOutAtTheBottom(GameTestHelper helper) {
        helper.setTime(NOON);
        helper.setBlock(PANEL, ModBlocks.SOLAR_PANEL.get());
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, PANEL.relative(side), side);
        }
        helper.runAfterDelay(LOOK, () -> {
            for (Direction side : Direction.values()) {
                NetworkTests.assertEnergized(helper, PANEL.relative(side), side == Direction.DOWN);
            }
            helper.succeed();
        });
    }

    static void powersOnlyWiresAndWiredBlocks(GameTestHelper helper) {
        helper.setTime(NOON);
        helper.setBlock(PANEL, ModBlocks.SOLAR_PANEL.get());
        WiredBlocks.Copies copies = WiredBlocks.ALL.getFirst();
        var sequence = helper.startSequence().thenIdle(LOOK);
        assertPowers(helper, sequence, ModBlocks.WIRE_JUNCTION.get().defaultBlockState(), true);
        assertPowers(helper, sequence, copies.junction().block().get().defaultBlockState(), true);
        assertPowers(helper, sequence, copies.outlet().block().get().defaultBlockState(), true);
        assertPowers(helper, sequence, ModBlocks.OUTLET.get().defaultBlockState(), false);
        assertPowers(helper, sequence, ModBlocks.POWER_BANK.get().defaultBlockState(), false);
        // A wire that lies on the floor has no end at the top.
        assertPowers(helper, sequence,
                ModBlocks.WIRE.get().defaultBlockState().setValue(StraightWiringBlock.FACING, Direction.EAST), false);
        sequence.thenSucceed();
    }

    private static void assertPowers(GameTestHelper helper, GameTestSequence sequence,
            BlockState below, boolean expected) {
        sequence.thenExecute(() -> helper.setBlock(PANEL.below(), below))
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertBlockProperty(PANEL, SolarPanelBlock.CONNECTED, expected);
                    NetworkTests.assertEnergized(helper, PANEL.below(), expected);
                });
    }

    static void isAsBigAsASlab(GameTestHelper helper) {
        helper.setBlock(PANEL, ModBlocks.SOLAR_PANEL.get());
        helper.setBlock(PANEL.east(), Blocks.STONE_SLAB);
        helper.assertValueEqual(
                helper.getBlockState(PANEL).getShape(helper.getLevel(), helper.absolutePos(PANEL)).bounds(),
                helper.getBlockState(PANEL.east()).getShape(helper.getLevel(), helper.absolutePos(PANEL.east())).bounds(), "shape");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack glass = new ItemStack(Items.GLASS);
        ItemStack lapis = new ItemStack(Items.LAPIS_LAZULI);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        CraftingInput input = CraftingInput.of(3, 3,
                List.of(glass, glass, glass, lapis, lapis, lapis, iron, new ItemStack(ModItems.WIRE.get()), iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.SOLAR_PANEL.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
