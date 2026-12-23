package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/** The Power Bank. How much it stores and supplies in which circuit is covered by the unit tests of the network model. */
final class PowerBankTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int CAPACITY = 1000;
    private static final BlockPos GENERATOR = new BlockPos(3, 3, 8);
    private static final BlockPos BANK = GENERATOR.east(2);
    private static final BlockPos OUTLET = BANK.east(2);

    private PowerBankTests() {
    }

    /** A generator, a wire, a bank, a wire and a row of outlets with lamps on top of them, from west to east. */
    private static void line(GameTestHelper helper, int lamps) {
        PowerLimitTests.burningGenerator(helper, GENERATOR);
        NetworkTests.wire(helper, GENERATOR.east(), Direction.EAST);
        bank(helper);
        NetworkTests.wire(helper, BANK.east(), Direction.EAST);
        for (int i = 0; i < lamps; i++) {
            // Two rows, because one is not long enough.
            BlockPos outlet = OUTLET.east(i / 2).south(i % 2);
            helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
            helper.setBlock(outlet.above(), ModBlocks.LAMP.get());
        }
    }

    private static void bank(GameTestHelper helper) {
        helper.setBlock(BANK, ModBlocks.POWER_BANK.get().defaultBlockState().setValue(PowerBankBlock.FACING, Direction.NORTH));
    }

    private static PowerBankBlockEntity stored(GameTestHelper helper) {
        return helper.getBlockEntity(BANK, PowerBankBlockEntity.class);
    }

    private static void assertDisplay(GameTestHelper helper, int percent, int bars, Status status) {
        helper.assertValueEqual(stored(helper).percent(), percent, "percent");
        helper.assertBlockProperty(BANK, PowerBankBlock.BARS, bars);
        helper.assertValueEqual(stored(helper).status(), status, "status");
    }

    private static void assertLamp(GameTestHelper helper, boolean lit) {
        helper.assertBlockProperty(OUTLET.above(), LampBlock.LIT, lit);
    }

    /** Checks how much the bank stores or gives away while nothing else changes, in watts. */
    private static void assertWatts(GameTestHelper helper, double before, int ticks, int watts) {
        double measured = (stored(helper).stored() - before) * TICKS_PER_MINUTE / ticks;
        helper.assertTrue(Math.abs(measured - watts) < 0.01, "stores " + measured + " W instead of " + watts + " W");
    }

    static void takesOverFromTheGenerator(GameTestHelper helper) {
        line(helper, 3);
        stored(helper).setStored(500);
        double[] before = new double[1];
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, true);
                    assertDisplay(helper, 50, 5, Status.CHARGING);
                    helper.setBlock(GENERATOR, Blocks.AIR);
                })
                .thenExecuteFor(SETTLE, () -> assertLamp(helper, true))
                .thenExecuteAfter(SETTLE, () -> {
                    assertLamp(helper, true);
                    helper.assertValueEqual(stored(helper).status(), Status.IN_USE, "status");
                    before[0] = stored(helper).stored();
                })
                .thenExecuteAfter(20, () -> {
                    assertWatts(helper, before[0], 20, -30);
                    assertLamp(helper, true);
                })
                .thenSucceed();
    }

    static void helpsAWeakGenerator(GameTestHelper helper) {
        line(helper, 12);
        double[] before = new double[1];
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, false);
                    stored(helper).setStored(500);
                })
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, true);
                    before[0] = stored(helper).stored();
                })
                .thenExecuteAfter(20, () -> assertWatts(helper, before[0], 20, -20))
                .thenSucceed();
    }

    static void storesWhatIsLeftOver(GameTestHelper helper) {
        line(helper, 3);
        double[] before = new double[1];
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertDisplay(helper, 0, PowerBankBlock.EMPTY, Status.CHARGING);
                    before[0] = stored(helper).stored();
                })
                .thenExecuteAfter(100, () -> assertWatts(helper, before[0], 100, 70))
                .thenSucceed();
    }

    static void fillsUpAndStops(GameTestHelper helper) {
        line(helper, 0);
        stored(helper).setStored(CAPACITY - 1);
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> assertDisplay(helper, 99, 9, Status.CHARGING))
                .thenExecuteAfter(20, () -> {
                    assertDisplay(helper, 100, PowerBankBlock.FULL, Status.FULL);
                    helper.assertValueEqual(stored(helper).stored(), (double) CAPACITY, "stored");
                    // Nothing uses the power, so nothing is lost.
                    helper.setBlock(GENERATOR, Blocks.AIR);
                })
                .thenExecuteAfter(20, () -> assertDisplay(helper, 100, PowerBankBlock.FULL, Status.FULL))
                .thenSucceed();
    }

    static void runsOutOfPower(GameTestHelper helper) {
        line(helper, 10);
        helper.setBlock(GENERATOR, Blocks.AIR);
        // It starts with more than one percent, and then has enough for 24 ticks with 100 W.
        stored(helper).setStored(15);
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, true);
                    assertDisplay(helper, 1, 1, Status.IN_USE);
                    stored(helper).setStored(2);
                })
                .thenExecuteAfter(15, () -> assertLamp(helper, true))
                .thenExecuteAfter(15, () -> {
                    assertLamp(helper, false);
                    assertDisplay(helper, 0, PowerBankBlock.EMPTY, Status.EMPTY);
                    helper.assertValueEqual(stored(helper).stored(), 0.0, "stored");
                    NetworkTests.assertEnergized(helper, BANK.east(), false);
                })
                .thenSucceed();
    }

    /** It has to store one percent before it supplies anything. */
    static void emptyOneStartsLate(GameTestHelper helper) {
        line(helper, 1);
        helper.setBlock(GENERATOR, Blocks.AIR);
        stored(helper).setStored(9);
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, false);
                    assertDisplay(helper, 0, PowerBankBlock.EMPTY, Status.EMPTY);
                    stored(helper).setStored(10);
                })
                .thenExecuteAfter(2 * SETTLE, () -> assertLamp(helper, true))
                .thenSucceed();
    }

    static void canBeOverloaded(GameTestHelper helper) {
        line(helper, 11);
        helper.setBlock(GENERATOR, Blocks.AIR);
        stored(helper).setStored(500);
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> {
                    assertLamp(helper, false);
                    helper.assertBlockProperty(OUTLET, OutletBlock.OVERLOADED, true);
                    helper.assertValueEqual(stored(helper).stored(), 500.0, "stored");
                    helper.setBlock(OUTLET.above(), Blocks.AIR);
                })
                .thenExecuteAfter(2 * SETTLE, () -> helper.assertBlockProperty(OUTLET.south().above(), LampBlock.LIT, true))
                .thenSucceed();
    }

    /** Has to run alone, because it changes the settings of the dimension. */
    static void worksWithoutLimits(GameTestHelper helper) {
        NetworkTests.network(helper).useSettings(PowerSettings.defaults().withoutLimits());
        line(helper, 3);
        stored(helper).setStored(500);
        double[] before = new double[1];
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> before[0] = stored(helper).stored())
                .thenExecuteAfter(20, () -> {
                    assertWatts(helper, before[0], 20, 70);
                    helper.setBlock(GENERATOR, Blocks.AIR);
                })
                .thenExecuteAfter(2 * SETTLE, () -> before[0] = stored(helper).stored())
                .thenExecuteAfter(20, () -> {
                    assertWatts(helper, before[0], 20, -30);
                    assertLamp(helper, true);
                })
                .thenSucceed();
    }

    static void connectsOnAllSidesButTheFront(GameTestHelper helper) {
        bank(helper);
        stored(helper).setStored(500);
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, BANK.relative(side), side);
        }
        helper.runAfterDelay(2 * SETTLE, () -> {
            for (Direction side : Direction.values()) {
                NetworkTests.assertEnergized(helper, BANK.relative(side), side != Direction.NORTH);
            }
            helper.assertValueEqual(ModBlocks.POWER_BANK.get().describeNode(helper.getBlockState(BANK)).inputs(),
                    ModBlocks.POWER_BANK.get().describeNode(helper.getBlockState(BANK)).outputs(), "inputs");
            helper.succeed();
        });
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.Plane.HORIZONTAL) {
            helper.setBlock(BANK, Blocks.AIR);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.POWER_BANK.get()), BANK, look);
            helper.assertBlockProperty(BANK, PowerBankBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }

    static void keepsItsPowerWhenSaved(GameTestHelper helper) {
        bank(helper);
        stored(helper).setStored(425);
        helper.runAfterDelay(SETTLE, () -> {
            PowerBankBlockEntity bank = stored(helper);
            assertDisplay(helper, 42, 4, Status.STANDBY);
            var registries = helper.getLevel().registryAccess();
            // The same data is sent to the players nearby.
            var loaded = new PowerBankBlockEntity(bank.getBlockPos(), bank.getBlockState());
            loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, bank.getUpdateTag(registries)));
            helper.assertValueEqual(loaded.stored(), 425.0, "stored");
            helper.assertValueEqual(loaded.percent(), 42, "percent");
            helper.assertValueEqual(loaded.status(), Status.STANDBY, "status");
            helper.succeed();
        });
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, new ItemStack(ModItems.WIRE.get()), iron,
                copper, new ItemStack(Items.REDSTONE_BLOCK), copper, iron, iron, iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.POWER_BANK.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
