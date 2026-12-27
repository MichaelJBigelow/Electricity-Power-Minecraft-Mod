package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity.Status;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.menu.EnergyConverterMenu;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

/** The Energy Converter. With the default settings, 1 W is 1 FE per tick, and it converts and stores up to 1000 W and 20,000 FE. */
final class EnergyConverterTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final int LIMIT = 1000;
    private static final int CAPACITY = 20 * LIMIT;
    private static final BlockPos GENERATOR = new BlockPos(3, 3, 8);
    private static final BlockPos CONVERTER = GENERATOR.east(2);
    private static final BlockPos OUTLET = CONVERTER.east(2);

    private EnergyConverterTests() {
    }

    private static void place(GameTestHelper helper, BlockPos pos, Direction front, boolean makesFe) {
        helper.setBlock(pos, ModBlocks.ENERGY_CONVERTER.get().defaultBlockState()
                .setValue(EnergyConverterBlock.FACING, front).setValue(EnergyConverterBlock.MAKES_FE, makesFe));
    }

    /** A burning generator, a wire, the converter with its front to the north, a wire and lamps, from west to east. */
    private static void line(GameTestHelper helper, boolean makesFe, int lamps) {
        PowerLimitTests.burningGenerator(helper, GENERATOR);
        NetworkTests.wire(helper, GENERATOR.east(), Direction.EAST);
        place(helper, CONVERTER, Direction.NORTH, makesFe);
        NetworkTests.wire(helper, CONVERTER.east(), Direction.EAST);
        lamps(helper, OUTLET, lamps);
    }

    private static void lamps(GameTestHelper helper, BlockPos first, int lamps) {
        for (int i = 0; i < lamps; i++) {
            BlockPos outlet = first.east(i / 2).south(i % 2);
            helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
            helper.setBlock(outlet.above(), ModBlocks.LAMP.get());
        }
    }

    private static EnergyConverterBlockEntity converter(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, EnergyConverterBlockEntity.class);
    }

    private static EnergyConverterBlockEntity converter(GameTestHelper helper) {
        return converter(helper, CONVERTER);
    }

    /** What another mod finds. */
    private static @Nullable EnergyHandler handler(GameTestHelper helper, @Nullable Direction side) {
        return helper.getLevel().getCapability(Capabilities.Energy.BLOCK, helper.absolutePos(CONVERTER), side);
    }

    private static void assertLamp(GameTestHelper helper, boolean lit) {
        helper.assertBlockProperty(OUTLET.above(), LampBlock.LIT, lit);
    }

    /** Checks what the stored FE changes by in 20 ticks after everything has settled. */
    private static void assertChange(GameTestHelper helper, int perTick, Status status) {
        int[] before = new int[1];
        helper.startSequence()
                .thenExecuteAfter(4 * SETTLE, () -> before[0] = converter(helper).energy())
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(converter(helper).energy() - before[0], 20 * perTick, "FE in 20 ticks");
                    helper.assertValueEqual(converter(helper).watts(), Math.abs(perTick), "watts");
                    helper.assertValueEqual(converter(helper).status(), status, "status");
                    assertLamp(helper, true);
                })
                .thenSucceed();
    }

    static void makesFeOfWhatIsLeftOver(GameTestHelper helper) {
        line(helper, true, 3);
        assertChange(helper, 70, Status.CONVERTING);
    }

    /** The lamps come first, so the converter never overloads a circuit. */
    static void takesNothingFromTheLamps(GameTestHelper helper) {
        line(helper, true, 10);
        assertChange(helper, 0, Status.NO_WATTS);
    }

    static void helpsAWeakGenerator(GameTestHelper helper) {
        line(helper, false, 12);
        converter(helper).setEnergy(5000);
        assertChange(helper, -20, Status.CONVERTING);
    }

    static void keepsItsFeWhileTheGeneratorIsStrongEnough(GameTestHelper helper) {
        line(helper, false, 3);
        converter(helper).setEnergy(5000);
        assertChange(helper, 0, Status.STANDBY);
    }

    /** Alone, and until there is nothing left. It starts again when it has 5 percent. */
    static void suppliesUntilItIsEmpty(GameTestHelper helper) {
        line(helper, false, 5);
        helper.setBlock(GENERATOR, Blocks.AIR);
        converter(helper).setEnergy(CAPACITY / 20);
        helper.startSequence()
                .thenExecuteAfter(3 * SETTLE, () -> {
                    assertLamp(helper, true);
                    helper.assertValueEqual(converter(helper).watts(), 50, "watts");
                })
                .thenExecuteAfter(25, () -> {
                    assertLamp(helper, false);
                    helper.assertValueEqual(converter(helper).energy(), 0, "FE");
                    helper.assertValueEqual(converter(helper).status(), Status.NO_FE, "status");
                    converter(helper).setEnergy(CAPACITY / 20 - 1);
                })
                .thenExecuteAfter(3 * SETTLE, () -> {
                    assertLamp(helper, false);
                    converter(helper).setEnergy(CAPACITY / 20);
                })
                .thenExecuteAfter(3 * SETTLE, () -> assertLamp(helper, true))
                .thenSucceed();
    }

    /** More than its limit is an overload, which uses no FE. */
    static void canBeOverloaded(GameTestHelper helper) {
        place(helper, CONVERTER, Direction.NORTH, false);
        converter(helper).setEnergy(CAPACITY);
        // Five teleporters with 200 W each, and a lamp.
        for (BlockPos pos : List.of(CONVERTER.west(), CONVERTER.east(), CONVERTER.south(), CONVERTER.above(), CONVERTER.below())) {
            helper.setBlock(pos, ModBlocks.WIRE_JUNCTION.get());
        }
        for (BlockPos pos : List.of(CONVERTER.west(2), CONVERTER.east(2), CONVERTER.south(2), CONVERTER.west().south(),
                CONVERTER.east().south())) {
            helper.setBlock(pos, ModBlocks.TELEPORTER.get());
        }
        int[] before = new int[1];
        helper.startSequence()
                .thenExecuteAfter(4 * SETTLE, () -> {
                    helper.assertValueEqual(converter(helper).watts(), LIMIT, "watts");
                    helper.setBlock(CONVERTER.above(2), ModBlocks.UV_LIGHT.get());
                    helper.setBlock(CONVERTER.above().east(), ModBlocks.OUTLET.get().defaultBlockState()
                            .setValue(OutletBlock.FACING, Direction.UP));
                    helper.setBlock(CONVERTER.above(2).east(), ModBlocks.LAMP.get());
                })
                .thenExecuteAfter(2 * SETTLE, () -> before[0] = converter(helper).energy())
                .thenExecuteAfter(10, () -> {
                    helper.assertValueEqual(converter(helper).status(), Status.OVERLOADED, "status");
                    helper.assertValueEqual(converter(helper).energy(), before[0], "FE");
                })
                .thenSucceed();
    }

    static void fillsUpAndStops(GameTestHelper helper) {
        line(helper, true, 1);
        helper.startSequence()
                .thenExecuteAfter(2 * SETTLE, () -> converter(helper).setEnergy(CAPACITY - 500))
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(converter(helper).energy(), CAPACITY, "FE");
                    helper.assertValueEqual(converter(helper).percent(), 100, "percent");
                    helper.assertValueEqual(converter(helper).status(), Status.FULL, "status");
                    converter(helper).setEnergy(CAPACITY / 2 + 1);
                })
                .thenExecuteAfter(2 * SETTLE, () -> {
                    helper.assertValueEqual(converter(helper).energy(), CAPACITY / 2 + 1, "FE");
                    converter(helper).setEnergy(CAPACITY / 2);
                })
                .thenExecuteAfter(3 * SETTLE, () -> helper.assertTrue(converter(helper).energy() > CAPACITY / 2, "It does not go on"))
                .thenSucceed();
    }

    /** A second converter in front of the first one stands for a machine of another mod. Nothing gets lost between them. */
    static void givesFeToTheBlockInFront(GameTestHelper helper) {
        line(helper, true, 0);
        BlockPos machine = CONVERTER.north();
        place(helper, machine, Direction.SOUTH, false);
        NetworkTests.wire(helper, machine.north(), Direction.NORTH);
        BlockPos outlet = machine.north(2);
        lamps(helper, outlet, 1);
        helper.startSequence()
                .thenExecuteAfter(3 * SETTLE, () -> helper.assertBlockProperty(outlet.above(), LampBlock.LIT, false))
                .thenExecuteAfter(30, () -> {
                    helper.assertBlockProperty(outlet.above(), LampBlock.LIT, true);
                    helper.assertValueEqual(converter(helper).energy(), 0, "FE that was not passed on");
                    helper.assertValueEqual(converter(helper, machine).watts(), 10, "watts");
                    int fe = converter(helper, machine).energy();
                    helper.assertTrue(fe > 2000 && fe <= 100 * (3 * SETTLE + 30), "stores " + fe + " FE");
                })
                .thenSucceed();
    }

    static void otherModsUseOnlyTheFront(GameTestHelper helper) {
        place(helper, CONVERTER, Direction.NORTH, false);
        helper.startSequence()
                .thenExecuteAfter(SETTLE, () -> {
                    for (Direction side : Direction.values()) {
                        helper.assertValueEqual(handler(helper, side) != null, side == Direction.NORTH, "whether FE gets through at " + side);
                    }
                    helper.assertTrue(handler(helper, null) == null, "FE without a side");
                    EnergyHandler front = handler(helper, Direction.NORTH);
                    try (Transaction cancelled = Transaction.openRoot()) {
                        helper.assertValueEqual(front.insert(300, cancelled), 300, "FE that goes in");
                    }
                    helper.assertValueEqual(converter(helper).energy(), 0, "FE after a cancelled transaction");
                    try (Transaction transaction = Transaction.openRoot()) {
                        helper.assertValueEqual(front.insert(5000, transaction), LIMIT, "FE that goes in at once");
                        helper.assertValueEqual(front.extract(100, transaction), 0, "FE that comes out");
                        transaction.commit();
                    }
                    helper.assertValueEqual(converter(helper).energy(), LIMIT, "FE");
                    converter(helper).setMakesFe(helper.getLevel(), true);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    EnergyHandler front = handler(helper, Direction.NORTH);
                    try (Transaction transaction = Transaction.openRoot()) {
                        helper.assertValueEqual(front.insert(100, transaction), 0, "FE that goes in the wrong way");
                        helper.assertValueEqual(front.extract(100, transaction), 100, "FE that comes out");
                        transaction.commit();
                    }
                    helper.assertValueEqual(converter(helper).energy(), LIMIT - 100, "FE");
                    place(helper, CONVERTER, Direction.UP, true);
                })
                .thenExecuteAfter(SETTLE, () -> {
                    helper.assertTrue(handler(helper, Direction.NORTH) == null, "The old front still works");
                    helper.assertTrue(handler(helper, Direction.UP) != null, "The new front does not work");
                })
                .thenSucceed();
    }

    static void wiresConnectOnAllSidesButTheFront(GameTestHelper helper) {
        place(helper, CONVERTER, Direction.UP, false);
        converter(helper).setEnergy(CAPACITY);
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, CONVERTER.relative(side), side);
        }
        helper.runAfterDelay(3 * SETTLE, () -> {
            for (Direction side : Direction.values()) {
                NetworkTests.assertEnergized(helper, CONVERTER.relative(side), side != Direction.UP);
            }
            helper.succeed();
        });
    }

    static void switchChangesTheDirection(GameTestHelper helper) {
        line(helper, true, 1);
        converter(helper).setEnergy(5000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        EnergyConverterMenu menu = (EnergyConverterMenu) ModBlocks.ENERGY_CONVERTER.get()
                .dialog(helper.getLevel(), helper.absolutePos(CONVERTER)).createMenu(1, player.getInventory(), player);
        helper.startSequence()
                .thenExecuteAfter(4 * SETTLE, () -> {
                    menu.broadcastChanges();
                    helper.assertTrue(menu.makesFe(), "It does not make FE at first");
                    helper.assertValueEqual(menu.watts(), 90, "watts");
                    helper.assertValueEqual(menu.status(), Status.CONVERTING, "status");
                    for (int button : new int[] {-1, EnergyConverterMenu.MAKE_FE_BUTTON, 2}) {
                        helper.assertFalse(menu.clickMenuButton(player, button), "button " + button + " does something");
                    }
                    helper.assertTrue(menu.clickMenuButton(player, EnergyConverterMenu.MAKE_WATTS_BUTTON), "the switch does nothing");
                    helper.assertBlockProperty(CONVERTER, EnergyConverterBlock.MAKES_FE, false);
                    helper.assertTrue(converter(helper).energy() >= 5000, "The FE is gone");
                    helper.setBlock(GENERATOR, Blocks.AIR);
                })
                .thenExecuteAfter(4 * SETTLE, () -> {
                    assertLamp(helper, true);
                    menu.broadcastChanges();
                    helper.assertFalse(menu.makesFe(), "The dialog still shows the old direction");
                    helper.assertValueEqual(menu.watts(), 10, "watts");
                    helper.assertTrue(menu.clickMenuButton(player, EnergyConverterMenu.MAKE_FE_BUTTON), "the switch does not go back");
                    helper.assertBlockProperty(CONVERTER, EnergyConverterBlock.MAKES_FE, true);
                })
                .thenExecuteAfter(3 * SETTLE, () -> assertLamp(helper, false))
                .thenSucceed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CONVERTER, Blocks.AIR);
            WireTests.placeLooking(helper, new ItemStack(ModBlocks.ENERGY_CONVERTER.get()), CONVERTER, look);
            helper.assertBlockProperty(CONVERTER, EnergyConverterBlock.FACING, look.getOpposite());
        }
        helper.succeed();
    }

    static void keepsItsFeWhenSaved(GameTestHelper helper) {
        place(helper, CONVERTER, Direction.NORTH, false);
        converter(helper).setEnergy(4321);
        EnergyConverterBlockEntity saved = converter(helper);
        var registries = helper.getLevel().registryAccess();
        var loaded = new EnergyConverterBlockEntity(saved.getBlockPos(), saved.getBlockState());
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved.saveWithoutMetadata(registries)));
        helper.assertValueEqual(loaded.energy(), 4321, "FE");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        CraftingInput input = CraftingInput.of(3, 3, List.of(iron, new ItemStack(ModItems.WIRE.get()), iron,
                copper, new ItemStack(Items.GOLD_INGOT), copper, iron, new ItemStack(Items.REDSTONE), iron));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.ENERGY_CONVERTER.get()), "The recipe makes " + result);
        helper.succeed();
    }
}
