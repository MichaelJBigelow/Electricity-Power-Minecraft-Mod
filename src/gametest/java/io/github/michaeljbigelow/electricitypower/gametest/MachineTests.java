package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlock;
import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.FacingMachineBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.MachineBlock;
import io.github.michaeljbigelow.electricitypower.block.MicrowaveBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PortableReactorBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WashingMachineBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.item.FlashlightItem;
import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import io.github.michaeljbigelow.electricitypower.menu.MachineMenu;
import io.github.michaeljbigelow.electricitypower.menu.WashingMachineMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The washing machine, the microwave oven and the charging station. */
final class MachineTests {
    private static final BlockPos MACHINE = new BlockPos(8, 4, 8);
    /** The outlet needs a moment, the machine notices the power, turns on, and starts in the tick after that. */
    private static final int START_UP = 6;

    private MachineTests() {
    }

    /** Places a source and an outlet in a line, so that the outlet is on the given side of the position. */
    private static void outletAt(GameTestHelper helper, BlockPos machine, Direction side) {
        NetworkTests.source(helper, machine.relative(side, 2));
        helper.setBlock(machine.relative(side),
                ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, side.getOpposite()));
    }

    /** Places a machine whose front is in the north, with an outlet at its back, or with a wire below a charging station. */
    private static <T extends BlockEntity> T poweredMachine(GameTestHelper helper, Block block, Class<T> type) {
        if (block instanceof ChargingStationBlock) {
            wireBelow(helper);
        } else {
            outletAt(helper, MACHINE, Direction.SOUTH);
        }
        helper.setBlock(MACHINE, block);
        return helper.getBlockEntity(MACHINE, type);
    }

    /** A source and a wire that leads up to the machine. */
    private static void wireBelow(GameTestHelper helper) {
        NetworkTests.source(helper, MACHINE.below(2));
        NetworkTests.wire(helper, MACHINE.below(), Direction.UP);
    }

    private static ItemStack damaged(Item item, int damage) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(damage);
        return stack;
    }

    private static ItemStack flashlight(int charge) {
        ItemStack stack = new ItemStack(ModItems.FLASHLIGHT.get());
        stack.set(ModDataComponents.BATTERY.get(), Battery.full(FlashlightItem.CAPACITY).withCharge(charge));
        return stack;
    }

    private static int charge(ItemStack stack) {
        return stack.get(ModDataComponents.BATTERY.get()).charge();
    }

    private static AbstractContainerMenu open(GameTestHelper helper, MenuProvider machine, Player player) {
        AbstractContainerMenu menu = machine.createMenu(1, player.getInventory(), player);
        helper.assertTrue(menu != null, "the dialog does not open");
        return menu;
    }

    /** Presses the start button in the dialog. */
    private static boolean pressStart(GameTestHelper helper, WashingMachineBlockEntity machine) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        return open(helper, machine, player).clickMenuButton(player, WashingMachineMenu.START_BUTTON);
    }

    private static WashingMachineBlockEntity washer(GameTestHelper helper, ItemStack armor, int detergent) {
        WashingMachineBlockEntity washer =
                poweredMachine(helper, ModBlocks.WASHING_MACHINE.get(), WashingMachineBlockEntity.class);
        washer.setItem(WashingMachineBlockEntity.ARMOR_SLOT, armor);
        washer.setItem(WashingMachineBlockEntity.DETERGENT_SLOT, new ItemStack(ModItems.WASHING_DETERGENT.get(), detergent));
        return washer;
    }

    static void washingNeedsTheStartButton(GameTestHelper helper) {
        ItemStack boots = damaged(Items.IRON_BOOTS, 10);
        WashingMachineBlockEntity washer = washer(helper, boots, 3);
        ItemStack detergent = washer.getItem(WashingMachineBlockEntity.DETERGENT_SLOT);
        helper.startSequence()
                .thenExecuteAfter(40, () -> {
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, true);
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                    helper.assertValueEqual(boots.getDamageValue(), 10, "damage before the start");
                    helper.assertValueEqual(detergent.getCount(), 3, "detergent before the start");
                    helper.assertTrue(pressStart(helper, washer), "the machine does not start");
                    helper.assertFalse(pressStart(helper, washer), "the machine starts twice");
                    helper.assertValueEqual(detergent.getCount(), 2, "detergent after the start");
                })
                .thenExecuteAfter(10, () -> helper.assertBlockProperty(MACHINE, MachineBlock.ON, true))
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(boots.getDamageValue(), 0, "damage after the wash");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                    helper.assertFalse(pressStart(helper, washer), "clean armor can be washed");
                    helper.assertValueEqual(detergent.getCount(), 2, "detergent after the wash");
                })
                .thenSucceed();
    }

    static void washingTakesTimePerDurability(GameTestHelper helper) {
        ItemStack chestplate = damaged(Items.DIAMOND_CHESTPLATE, 100);
        WashingMachineBlockEntity washer = washer(helper, chestplate, 1);
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> helper.assertTrue(pressStart(helper, washer), "the machine does not start"))
                .thenExecuteAfter(100, () ->
                        helper.assertValueInBetween(50, chestplate.getDamageValue(), 55, "damage after 100 ticks"))
                .thenExecuteAfter(90, () -> helper.assertTrue(chestplate.isDamaged(), "finished too early"))
                .thenExecuteAfter(20, () -> helper.assertFalse(chestplate.isDamaged(), "not finished"))
                .thenSucceed();
    }

    static void washingNeedsPowerAndDetergent(GameTestHelper helper) {
        ItemStack helmet = damaged(Items.GOLDEN_HELMET, 60);
        WashingMachineBlockEntity washer = washer(helper, helmet, 0);
        BlockPos source = MACHINE.south(2);
        int[] damage = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertFalse(pressStart(helper, washer), "washes without detergent");
                    washer.setItem(WashingMachineBlockEntity.DETERGENT_SLOT, new ItemStack(ModItems.WASHING_DETERGENT.get()));
                    helper.assertTrue(pressStart(helper, washer), "the machine does not start");
                })
                .thenExecuteAfter(30, () -> helper.destroyBlock(source))
                .thenExecuteAfter(START_UP, () -> {
                    damage[0] = helmet.getDamageValue();
                    helper.assertValueInBetween(35, damage[0], 55, "damage when the power goes out");
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, false);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertValueEqual(helmet.getDamageValue(), damage[0], "damage without power");
                    // The machine continues where it was, without another detergent.
                    NetworkTests.source(helper, source);
                })
                .thenExecuteAfter(120, () -> {
                    helper.assertFalse(helmet.isDamaged(), "the wash did not go on");
                    helper.setBlock(source, Blocks.AIR);
                    washer.setItem(WashingMachineBlockEntity.ARMOR_SLOT, damaged(Items.GOLDEN_HELMET, 5));
                    washer.setItem(WashingMachineBlockEntity.DETERGENT_SLOT, new ItemStack(ModItems.WASHING_DETERGENT.get()));
                })
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertFalse(pressStart(helper, washer), "starts without power");
                    helper.assertValueEqual(washer.getItem(WashingMachineBlockEntity.DETERGENT_SLOT).getCount(), 1, "detergent");
                })
                .thenSucceed();
    }

    static void washingStopsWhenTheArmorIsTakenOut(GameTestHelper helper) {
        ItemStack first = damaged(Items.IRON_LEGGINGS, 80);
        ItemStack second = damaged(Items.IRON_LEGGINGS, 80);
        WashingMachineBlockEntity washer = washer(helper, first, 2);
        int[] damage = new int[1];
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> pressStart(helper, washer))
                .thenExecuteAfter(20, () -> {
                    damage[0] = first.getDamageValue();
                    helper.assertTrue(damage[0] < 80, "nothing was repaired");
                    washer.removeItemNoUpdate(WashingMachineBlockEntity.ARMOR_SLOT);
                    washer.setItem(WashingMachineBlockEntity.ARMOR_SLOT, second);
                })
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(first.getDamageValue(), damage[0], "damage of the armor that was taken out");
                    helper.assertValueEqual(second.getDamageValue(), 80, "damage of the armor that was put in");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                })
                .thenSucceed();
    }

    static void washingContinuesAfterLoading(GameTestHelper helper) {
        WashingMachineBlockEntity washer = washer(helper, damaged(Items.IRON_BOOTS, 100), 1);
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> pressStart(helper, washer))
                .thenExecuteAfter(40, () -> {
                    BlockEntity copy = reload(helper, washer);
                    helper.assertTrue(copy instanceof WashingMachineBlockEntity loaded && loaded.isWashing()
                            && loaded.getItem(WashingMachineBlockEntity.ARMOR_SLOT).getDamageValue()
                                    == washer.getItem(WashingMachineBlockEntity.ARMOR_SLOT).getDamageValue(), "the wash was forgotten");
                })
                .thenSucceed();
    }

    private static BlockEntity reload(GameTestHelper helper, BlockEntity blockEntity) {
        CompoundTag tag = blockEntity.saveWithFullMetadata(helper.getLevel().registryAccess());
        return BlockEntity.loadStatic(blockEntity.getBlockPos(), blockEntity.getBlockState(), tag, helper.getLevel().registryAccess());
    }

    static void haveRecipes(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack glass = new ItemStack(Items.GLASS);
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron,
                glass, new ItemStack(Items.BUCKET), copper, iron, wire, iron)), ModItems.WASHING_MACHINE.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, iron, iron,
                glass, new ItemStack(Items.GLOWSTONE_DUST), redstone, iron, wire, iron)), ModItems.MICROWAVE.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 2, List.of(copper, redstone, copper, iron, wire, iron)),
                ModItems.CHARGING_STATION.get());
        FloorLampTests.assertRecipe(helper, CraftingInput.of(2, 2, List.of(new ItemStack(Items.BONE_MEAL),
                new ItemStack(Items.DYE.pick(DyeColor.BLUE)), new ItemStack(Items.SLIME_BALL), new ItemStack(Items.GLASS_BOTTLE))),
                ModItems.WASHING_DETERGENT.get());
        helper.succeed();
    }

    static void washingMachineTakesOnlyArmorAndDetergent(GameTestHelper helper) {
        for (Item armor : List.of(Items.LEATHER_HELMET, Items.IRON_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.NETHERITE_BOOTS,
                Items.TURTLE_HELMET, Items.CHAINMAIL_BOOTS, ModItems.HAZMAT_JACKET.get())) {
            helper.assertTrue(WashingMachineBlockEntity.accepts(WashingMachineBlockEntity.ARMOR_SLOT, new ItemStack(armor)),
                    armor + " is not accepted");
        }
        for (Item other : List.of(Items.IRON_SWORD, Items.DIAMOND_PICKAXE, Items.SHIELD, Items.DIRT, Items.CARVED_PUMPKIN,
                ModItems.WASHING_DETERGENT.get())) {
            helper.assertFalse(WashingMachineBlockEntity.accepts(WashingMachineBlockEntity.ARMOR_SLOT, new ItemStack(other)),
                    other + " is accepted");
        }
        helper.assertFalse(WashingMachineBlockEntity.accepts(WashingMachineBlockEntity.DETERGENT_SLOT, new ItemStack(Items.SUGAR)),
                "sugar is accepted as detergent");
        helper.succeed();
    }

    static void washingMachinePlugsInAtTheBack(GameTestHelper helper) {
        plugsIn(helper, ModBlocks.WASHING_MACHINE.get(), side -> side == Direction.SOUTH);
    }

    static void microwavePlugsInEverywhereButTheFront(GameTestHelper helper) {
        plugsIn(helper, ModBlocks.MICROWAVE.get(), side -> side != Direction.NORTH);
    }

    static void chargingStationRunsOnAnOutletBelow(GameTestHelper helper) {
        plugsIn(helper, ModBlocks.CHARGING_STATION.get(), side -> side == Direction.DOWN);
    }

    /** Tries everything that can be below the station while it wants to charge. */
    static void chargingStationNeedsAnOutputBelow(GameTestHelper helper) {
        BlockPos below = MACHINE.below();
        BlockPos source = below.west();
        BlockState wireUp = ModBlocks.WIRE_CORNER.get().defaultBlockState()
                .setValue(CornerWiringBlock.BEND, WireBend.of(Direction.WEST, Direction.UP));
        BlockState junction = ModBlocks.WIRE_JUNCTION.get().defaultBlockState();
        BlockState wiredStone = ((WiringBlock) WiredBlocks.ALL.getFirst().all().stream()
                .filter(copy -> copy.block().get() instanceof JunctionWiringBlock).findFirst().orElseThrow().block().get())
                .withPropertiesOf(junction);
        Map<BlockState, Boolean> blocks = new LinkedHashMap<>();
        blocks.put(wireUp, true);
        // Each of these comes after a block that worked, and the other way round.
        blocks.put(ModBlocks.WIRE.get().defaultBlockState().setValue(StraightWiringBlock.FACING, Direction.EAST), false);
        blocks.put(junction, true);
        blocks.put(ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP), true);
        // An outlet that faces the source gets no power.
        blocks.put(ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.WEST), false);
        blocks.put(ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH), true);
        blocks.put(wiredStone, true);
        BlockState toggle = ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.NORTH);
        blocks.put(toggle.setValue(SwitchBlock.ON, false), false);
        blocks.put(toggle.setValue(SwitchBlock.ON, true), true);
        // The front of a switch and of a generator is no output.
        blocks.put(toggle.setValue(SwitchBlock.FACING, Direction.UP).setValue(SwitchBlock.ON, true), false);
        blocks.put(ModBlocks.CREATIVE_POWER_SOURCE.get().defaultBlockState(), true);
        blocks.put(ModBlocks.COAL_GENERATOR.get().defaultBlockState(), false);
        blocks.put(ModBlocks.PORTABLE_REACTOR.get().defaultBlockState(), false);
        blocks.put(ModBlocks.PORTABLE_REACTOR.get().defaultBlockState().setValue(PortableReactorBlock.LIT, true), true);
        blocks.put(ModBlocks.SMALL_WIND_TURBINE.get().defaultBlockState(), false);
        blocks.put(Blocks.STONE.defaultBlockState(), false);
        NetworkTests.source(helper, source);
        helper.setBlock(MACHINE, ModBlocks.CHARGING_STATION.get());
        giveWork(helper);
        var sequence = helper.startSequence();
        for (var entry : blocks.entrySet()) {
            sequence = sequence.thenExecute(() -> helper.setBlock(below, entry.getKey())).thenExecuteAfter(START_UP, () -> {
                helper.assertTrue(helper.getBlockState(MACHINE).getValue(MachineBlock.POWERED) == entry.getValue(),
                        "wrong power above " + entry.getKey());
                // Without power, the station must not count in the circuit of the source either.
                BlockPos inCircuit = entry.getValue() ? MACHINE : source;
                Circuit circuit = NetworkTests.network(helper).circuit(helper.absolutePos(inCircuit));
                helper.assertValueEqual(circuit.load(), entry.getValue() ? 10L : 0L, "load above " + entry.getKey());
            });
        }
        sequence.thenSucceed();
    }

    /** Directly on top of a generator, without a wire. It only gets power while the generator burns. */
    static void chargingStationRunsOnAGenerator(GameTestHelper helper) {
        BlockPos generator = MACHINE.below();
        helper.setBlock(generator, ModBlocks.COAL_GENERATOR.get());
        helper.setBlock(MACHINE, ModBlocks.CHARGING_STATION.get());
        ItemStack flashlight = flashlight(0);
        helper.getBlockEntity(MACHINE, ChargingStationBlockEntity.class).setItem(0, flashlight);
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, false);
                    helper.assertValueEqual(charge(flashlight), 0, "charge above a cold generator");
                    helper.getBlockEntity(generator, CoalGeneratorBlockEntity.class)
                            .addFuel(new ItemStack(Items.COAL), helper.makeMockPlayer(GameType.SURVIVAL));
                })
                .thenExecuteAfter(START_UP + 20, () -> {
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, true);
                    helper.assertTrue(charge(flashlight) >= 8, "does not charge: " + charge(flashlight));
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(MACHINE)),
                            new Circuit(100, 10, true), "circuit of the generator");
                    // Remove the generator first, or the new one would take over its fuel.
                    helper.setBlock(generator, Blocks.AIR);
                    helper.setBlock(generator, ModBlocks.COAL_GENERATOR.get());
                })
                .thenExecuteAfter(START_UP, () -> helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, false))
                .thenSucceed();
    }

    /** A generator supplies 100 W. The station and nine lamps are just enough. */
    static void chargingStationCanOverloadItsCircuit(GameTestHelper helper) {
        BlockPos generator = MACHINE.below(2);
        helper.setBlock(generator, ModBlocks.COAL_GENERATOR.get().defaultBlockState()
                .setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        helper.getBlockEntity(generator, CoalGeneratorBlockEntity.class)
                .addFuel(new ItemStack(Items.COAL), helper.makeMockPlayer(GameType.SURVIVAL));
        NetworkTests.wire(helper, MACHINE.below(), Direction.UP);
        helper.setBlock(MACHINE, ModBlocks.CHARGING_STATION.get());
        for (Direction side : List.of(Direction.EAST, Direction.WEST)) {
            for (int i = 1; i <= 5; i++) {
                BlockPos outlet = generator.relative(side, i);
                helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.DOWN));
                helper.setBlock(outlet.below(), ModBlocks.LAMP.get());
            }
        }
        BlockPos tenthLamp = generator.west(5).below();
        // A lamp next to the station gets no power from it.
        helper.setBlock(MACHINE.north(), ModBlocks.LAMP.get());
        ChargingStationBlockEntity station = helper.getBlockEntity(MACHINE, ChargingStationBlockEntity.class);
        ItemStack flashlight = flashlight(0);
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(MACHINE)),
                            new Circuit(100, 100, true), "circuit without a tool");
                    helper.assertBlockProperty(tenthLamp, LampBlock.LIT, true);
                    helper.assertBlockProperty(MACHINE.north(), LampBlock.LIT, false);
                    station.setItem(0, flashlight);
                })
                .thenIdle(START_UP)
                .thenExecuteFor(30, () -> {
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, false);
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, true);
                    helper.assertBlockProperty(tenthLamp, LampBlock.LIT, false);
                })
                .thenExecute(() -> {
                    helper.assertValueInBetween(0, charge(flashlight), 1, "charge while the circuit is overloaded");
                    helper.setBlock(tenthLamp, Blocks.AIR);
                })
                .thenExecuteAfter(START_UP + 20, () -> {
                    helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, true);
                    helper.assertTrue(charge(flashlight) >= 8, "does not charge: " + charge(flashlight));
                    station.setItem(0, ItemStack.EMPTY);
                })
                .thenExecuteAfter(START_UP, () -> helper.assertValueEqual(
                        NetworkTests.network(helper).circuit(helper.absolutePos(MACHINE)).load(), 90L, "load without a tool"))
                .thenSucceed();
    }

    /** Tries an outlet on every side of a machine whose front is in the north. Only the right ones may count its load. */
    private static void plugsIn(GameTestHelper helper, Block machine, Predicate<Direction> isRight) {
        var sequence = helper.startSequence();
        for (Direction side : Direction.values()) {
            BlockPos outlet = MACHINE.relative(side);
            sequence = sequence.thenExecute(() -> {
                outletAt(helper, MACHINE, side);
                helper.setBlock(MACHINE, machine.defaultBlockState().setValue(MachineBlock.ON, true));
                giveWork(helper);
            }).thenExecuteAfter(START_UP, () -> {
                helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, isRight.test(side));
                Circuit circuit = NetworkTests.network(helper).circuit(helper.absolutePos(outlet));
                helper.assertTrue(circuit != null && (circuit.load() > 0) == isRight.test(side), "wrong load at " + side);
                helper.setBlock(MACHINE, Blocks.AIR);
                helper.setBlock(outlet, Blocks.AIR);
                helper.setBlock(outlet.relative(side), Blocks.AIR);
            }).thenIdle(NetworkTests.SETTLE);
        }
        sequence.thenSucceed();
    }

    /** Puts something in the machine that keeps it busy, as if a wash had been started before. */
    private static void giveWork(GameTestHelper helper) {
        BlockEntity machine = helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE));
        if (machine instanceof WashingMachineBlockEntity washer) {
            washer.setItem(WashingMachineBlockEntity.ARMOR_SLOT, damaged(Items.DIAMOND_BOOTS, 200));
            washer.setItem(WashingMachineBlockEntity.DETERGENT_SLOT, new ItemStack(ModItems.WASHING_DETERGENT.get()));
            BlockState state = helper.getBlockState(MACHINE);
            helper.setBlock(MACHINE, state.setValue(MachineBlock.POWERED, true));
            helper.assertTrue(washer.start(), "the machine does not start");
            helper.setBlock(MACHINE, state);
        } else if (machine instanceof MicrowaveBlockEntity microwave) {
            microwave.setItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(Items.BEEF, 16));
        } else if (machine instanceof ChargingStationBlockEntity station) {
            station.setItem(0, flashlight(0));
        }
    }

    /** Compares the oven with the furnace recipes. An item counts as food if it can be eaten before or after cooking. */
    static void microwaveCooksWhatAFurnaceCooks(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.MICROWAVE.get());
        MicrowaveBlockEntity microwave = helper.getBlockEntity(MACHINE, MicrowaveBlockEntity.class);
        var furnace = RecipeManager.createCheck(RecipeType.SMELTING);
        int food = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty() || item == Items.ROTTEN_FLESH) {
                continue;
            }
            SingleRecipeInput input = new SingleRecipeInput(stack);
            ItemStack smelted = furnace.getRecipeFor(input, helper.getLevel())
                    .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
            boolean isFood = !smelted.isEmpty() && (stack.has(DataComponents.FOOD) || smelted.has(DataComponents.FOOD));
            food += isFood ? 1 : 0;
            ItemStack cooked = microwave.cook(helper.getLevel(), stack);
            helper.assertTrue(ItemStack.matches(cooked, isFood ? smelted : ItemStack.EMPTY),
                    item + " becomes " + cooked + ", in a furnace " + smelted);
        }
        // Beef, porkchop, mutton, chicken, rabbit, cod, salmon, potato, kelp and chorus fruit
        helper.assertValueEqual(food, 10, "kinds of food");
        for (Item item : List.of(Items.BEEF, Items.POTATO, Items.KELP)) {
            helper.assertTrue(microwave.canPlaceItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(item)), item + " does not fit");
        }
        for (Item item : List.of(Items.RAW_IRON, Items.SAND, Items.OAK_LOG, Items.APPLE, Items.COOKED_BEEF)) {
            helper.assertFalse(microwave.canPlaceItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(item)), item + " fits");
        }
        helper.succeed();
    }

    static void microwaveMakesZombieJerky(GameTestHelper helper) {
        MicrowaveBlockEntity microwave = poweredMachine(helper, ModBlocks.MICROWAVE.get(), MicrowaveBlockEntity.class);
        microwave.setItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(Items.ROTTEN_FLESH, 2));
        FoodProperties steak = new ItemStack(Items.COOKED_BEEF).get(DataComponents.FOOD);
        FoodProperties jerky = new ItemStack(ModItems.ZOMBIE_JERKY.get()).get(DataComponents.FOOD);
        helper.assertValueEqual(jerky.nutrition() * 2, steak.nutrition(), "twice the hunger");
        helper.assertValueEqual(jerky.saturation() * 2, steak.saturation(), "twice the saturation");
        helper.startSequence()
                .thenExecuteAfter(90, () -> helper.assertTrue(
                        microwave.getItem(MicrowaveBlockEntity.RESULT_SLOT).isEmpty(), "finished too early"))
                .thenExecuteAfter(20, () -> {
                    helper.assertValueEqual(microwave.getItem(MicrowaveBlockEntity.INPUT_SLOT).getCount(), 1, "rotten flesh");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, true);
                })
                .thenExecuteAfter(100, () -> {
                    ItemStack result = microwave.getItem(MicrowaveBlockEntity.RESULT_SLOT);
                    helper.assertTrue(result.is(ModItems.ZOMBIE_JERKY.get()) && result.getCount() == 2, "wrong result: " + result);
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                })
                .thenSucceed();
    }

    static void microwaveWaitsForPowerAndRoom(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.MICROWAVE.get());
        MicrowaveBlockEntity microwave = helper.getBlockEntity(MACHINE, MicrowaveBlockEntity.class);
        microwave.setItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(Items.CHICKEN));
        helper.startSequence()
                .thenExecuteAfter(120, () -> {
                    helper.assertTrue(microwave.getItem(MicrowaveBlockEntity.RESULT_SLOT).isEmpty(), "cooks without power");
                    microwave.setItem(MicrowaveBlockEntity.RESULT_SLOT, new ItemStack(Items.COOKED_BEEF));
                    outletAt(helper, MACHINE, Direction.UP);
                })
                .thenExecuteAfter(120, () -> {
                    helper.assertValueEqual(microwave.getItem(MicrowaveBlockEntity.INPUT_SLOT).getCount(), 1, "chicken");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                    microwave.setItem(MicrowaveBlockEntity.RESULT_SLOT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(110, () -> helper.assertTrue(
                        microwave.getItem(MicrowaveBlockEntity.RESULT_SLOT).is(Items.COOKED_CHICKEN), "nothing was cooked"))
                .thenSucceed();
    }

    /** The outlet is always behind the oven, but only one of its sides is the front. */
    static void microwaveNeedsTheFrontOfTheOutlet(GameTestHelper helper) {
        BlockPos outlet = MACHINE.south();
        helper.setBlock(MACHINE, ModBlocks.MICROWAVE.get());
        giveWork(helper);
        var sequence = helper.startSequence();
        for (Direction front : Direction.values()) {
            BlockPos source = outlet.relative(front == Direction.UP ? Direction.DOWN : Direction.UP);
            sequence = sequence.thenExecute(() -> {
                helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, front));
                NetworkTests.source(helper, source);
            }).thenExecuteAfter(START_UP, () -> {
                helper.assertBlockProperty(outlet, OutletBlock.POWERED, true);
                helper.assertBlockProperty(MACHINE, MachineBlock.POWERED, front == Direction.NORTH);
                helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(outlet)).load(),
                        front == Direction.NORTH ? 50L : 0L, "load with the front to " + front);
                helper.setBlock(source, Blocks.AIR);
            });
        }
        sequence.thenSucceed();
    }

    /** A turbine supplies 20 W, but the oven needs 50 W. The dialog says so, and not that there is no outlet. */
    static void microwaveTellsAboutAnOverload(GameTestHelper helper) {
        BlockPos outlet = MACHINE.south();
        helper.setBlock(MACHINE, ModBlocks.MICROWAVE.get());
        MicrowaveBlockEntity microwave = helper.getBlockEntity(MACHINE, MicrowaveBlockEntity.class);
        MachineMenu menu = (MachineMenu) open(helper, microwave, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertFalse(menu.isPowered() || menu.isOverloaded(), "power without an outlet");
        helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.NORTH));
        helper.setBlock(outlet.above(), ModBlocks.SMALL_WIND_TURBINE.get());
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertTrue(menu.isPowered() && !menu.isOverloaded(), "an empty oven needs no power");
                    microwave.setItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(Items.BEEF));
                })
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertTrue(!menu.isPowered() && menu.isOverloaded(), "the dialog does not show the overload");
                    burningGenerator(helper, outlet.west());
                })
                .thenExecuteAfter(START_UP + 110, () -> {
                    helper.assertTrue(menu.isPowered() && !menu.isOverloaded(), "the dialog still shows an overload");
                    helper.assertTrue(microwave.getItem(MicrowaveBlockEntity.RESULT_SLOT).is(Items.COOKED_BEEF), "nothing was cooked");
                })
                .thenSucceed();
    }

    private static void burningGenerator(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.COAL_GENERATOR.get().defaultBlockState()
                .setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        helper.getBlockEntity(pos, CoalGeneratorBlockEntity.class)
                .addFuel(new ItemStack(Items.COAL), helper.makeMockPlayer(GameType.SURVIVAL));
    }

    /** Two ovens and a lamp need 110 W, the generator supplies 100 W. A machine that waits still counts. */
    static void tooManyMachinesDoNotFlicker(GameTestHelper helper) {
        BlockPos outlet = MACHINE;
        List<BlockPos> ovens = List.of(outlet.above(), outlet.east().above());
        BlockPos lamp = outlet.east(2).above();
        burningGenerator(helper, outlet.west());
        for (int i = 0; i < 3; i++) {
            helper.setBlock(outlet.east(i), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.UP));
        }
        helper.setBlock(lamp, ModBlocks.LAMP.get());
        ovens.forEach(oven -> helper.setBlock(oven, ModBlocks.MICROWAVE.get()));
        helper.startSequence()
                .thenExecuteAfter(START_UP, () -> {
                    helper.assertBlockProperty(lamp, LampBlock.LIT, true);
                    ovens.forEach(oven -> helper.getBlockEntity(oven, MicrowaveBlockEntity.class)
                            .setItem(MicrowaveBlockEntity.INPUT_SLOT, new ItemStack(Items.COD)));
                })
                .thenIdle(START_UP)
                .thenExecuteFor(60, () -> {
                    helper.assertBlockProperty(outlet, OutletBlock.OVERLOADED, true);
                    helper.assertBlockProperty(lamp, LampBlock.LIT, false);
                    ovens.forEach(oven -> helper.assertBlockProperty(oven, MachineBlock.ON, true));
                })
                .thenExecute(() -> helper.setBlock(lamp, Blocks.AIR))
                .thenExecuteAfter(115, () -> ovens.forEach(oven -> {
                    helper.assertTrue(helper.getBlockEntity(oven, MicrowaveBlockEntity.class)
                            .getItem(MicrowaveBlockEntity.RESULT_SLOT).is(Items.COOKED_COD), "nothing was cooked");
                    helper.assertBlockProperty(outlet, OutletBlock.OVERLOADED, false);
                }))
                .thenSucceed();
    }

    static void chargingStationCharges(GameTestHelper helper) {
        ChargingStationBlockEntity station =
                poweredMachine(helper, ModBlocks.CHARGING_STATION.get(), ChargingStationBlockEntity.class);
        ItemStack flashlight = flashlight(FlashlightItem.CAPACITY - 30);
        station.setItem(0, flashlight);
        helper.startSequence()
                .thenExecuteAfter(START_UP + 20, () -> {
                    helper.assertValueInBetween(FlashlightItem.CAPACITY - 25, charge(flashlight), FlashlightItem.CAPACITY - 15, "charge");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, true);
                    // The dialog shows the charge of the tool.
                    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                    float shown = ((ChargingStationMenu) open(helper, station, player)).progress();
                    helper.assertTrue(Math.abs(shown - (float) charge(flashlight) / FlashlightItem.CAPACITY) < 0.002F, "shows " + shown);
                    helper.destroyBlock(MACHINE.below(2));
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(charge(flashlight) < FlashlightItem.CAPACITY, "charges without power");
                    NetworkTests.source(helper, MACHINE.below(2));
                })
                .thenExecuteAfter(60, () -> {
                    helper.assertValueEqual(charge(flashlight), FlashlightItem.CAPACITY, "charge at the end");
                    helper.assertBlockProperty(MACHINE, MachineBlock.ON, false);
                })
                .thenSucceed();
    }

    static void chargingStationHoldsOneTool(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.CHARGING_STATION.get());
        ChargingStationBlockEntity station = helper.getBlockEntity(MACHINE, ChargingStationBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu menu = open(helper, station, player);
        helper.assertValueEqual(menu.slots.size(), ChargingStationBlockEntity.SLOTS + 36, "slots of the station and the player");
        for (int slot = 0; slot < 2; slot++) {
            player.getInventory().setItem(slot, flashlight(slot));
        }
        player.getInventory().setItem(2, new ItemStack(Items.TORCH));
        // Shift-click on the first three slots of the hotbar, which come after the 27 of the inventory
        for (int slot = 0; slot < 3; slot++) {
            menu.quickMoveStack(player, ChargingStationBlockEntity.SLOTS + 27 + slot);
        }
        helper.assertValueEqual(charge(station.getItem(0)), 0, "charge of the tool in the station");
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "the first tool was copied");
        helper.assertTrue(player.getInventory().getItem(1).is(ModItems.FLASHLIGHT.get()), "the second tool is gone");
        helper.assertTrue(player.getInventory().getItem(2).is(Items.TORCH), "the torch is gone");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(station.isEmpty(), "the tool cannot be taken out");
        BlockState state = helper.getBlockState(MACHINE);
        helper.assertValueEqual(state.getShape(helper.getLevel(), helper.absolutePos(MACHINE)).bounds(),
                Blocks.STONE_SLAB.defaultBlockState().getShape(helper.getLevel(), helper.absolutePos(MACHINE)).bounds(), "size");
        helper.succeed();
    }

    /** By a player and by a hopper, but nothing except a vacuum can fill it. The tool stays until it is charged. */
    static void chargingStationDustBinCanOnlyBeEmptied(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.CHARGING_STATION.get());
        ChargingStationBlockEntity station = helper.getBlockEntity(MACHINE, ChargingStationBlockEntity.class);
        int first = ChargingStationBlockEntity.FIRST_DUST_SLOT;
        station.setItem(ChargingStationBlockEntity.TOOL_SLOT, flashlight(3));
        station.setItem(first, new ItemStack(Items.STRING, 10));
        station.setItem(first + 26, new ItemStack(Items.BONE, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(Items.STRING, 7));
        AbstractContainerMenu menu = open(helper, station, player);
        menu.quickMoveStack(player, ChargingStationBlockEntity.SLOTS + 27);
        helper.assertValueEqual(station.getItem(first).getCount(), 10, "string after a shift-click");
        helper.assertFalse(menu.getSlot(first + 1).mayPlace(new ItemStack(Items.STRING)), "a player can fill the bin");
        helper.assertFalse(station.canPlaceItem(first + 1, new ItemStack(Items.STRING)), "a hopper can fill the bin");
        menu.quickMoveStack(player, first);
        helper.assertValueEqual(player.getInventory().countItem(Items.STRING), 17, "string of the player");
        helper.setBlock(MACHINE.below(), Blocks.HOPPER);
        helper.startSequence()
                .thenExecuteAfter(60, () -> {
                    helper.assertValueEqual(helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class).countItem(Items.BONE), 5,
                            "bones in the hopper");
                    helper.assertTrue(station.getItem(ChargingStationBlockEntity.TOOL_SLOT).is(ModItems.FLASHLIGHT.get()),
                            "the hopper took the flashlight");
                })
                .thenSucceed();
    }

    /** A hopper below the oven takes the result, but not the raw food. */
    static void hoppersFillAndEmptyMachines(GameTestHelper helper) {
        MicrowaveBlockEntity microwave = poweredMachine(helper, ModBlocks.MICROWAVE.get(), MicrowaveBlockEntity.class);
        helper.setBlock(MACHINE.below(), Blocks.HOPPER);
        helper.setBlock(MACHINE.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity above = helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class);
        above.setItem(0, new ItemStack(Items.RAW_IRON));
        above.setItem(1, new ItemStack(Items.SALMON));
        helper.startSequence()
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(microwave.getItem(MicrowaveBlockEntity.INPUT_SLOT).is(Items.SALMON), "the salmon is not in the oven");
                    helper.assertTrue(above.getItem(0).is(Items.RAW_IRON), "the iron is gone");
                })
                .thenExecuteAfter(80, () -> helper.assertContainerContains(MACHINE.below(), Items.COOKED_SALMON))
                .thenSucceed();
    }

    static void machinesDropTheirItems(GameTestHelper helper) {
        List<Consumer<BlockPos>> fill = List.of(
                pos -> {
                    helper.setBlock(pos, ModBlocks.WASHING_MACHINE.get());
                    helper.getBlockEntity(pos, WashingMachineBlockEntity.class).setItem(0, damaged(Items.IRON_HELMET, 3));
                },
                pos -> {
                    helper.setBlock(pos, ModBlocks.MICROWAVE.get());
                    helper.getBlockEntity(pos, MicrowaveBlockEntity.class).setItem(0, new ItemStack(Items.RABBIT, 3));
                },
                pos -> {
                    helper.setBlock(pos, ModBlocks.CHARGING_STATION.get());
                    helper.getBlockEntity(pos, ChargingStationBlockEntity.class).setItem(0, flashlight(7));
                });
        List<Block> machines = List.of(ModBlocks.WASHING_MACHINE.get(), ModBlocks.MICROWAVE.get(), ModBlocks.CHARGING_STATION.get());
        List<Item> contents = List.of(Items.IRON_HELMET, Items.RABBIT, ModItems.FLASHLIGHT.get());
        List<Integer> counts = List.of(1, 3, 1);
        for (int i = 0; i < machines.size(); i++) {
            fill.get(i).accept(MACHINE);
            helper.getLevel().destroyBlock(helper.absolutePos(MACHINE), true);
            helper.assertItemEntityCountIs(machines.get(i).asItem(), MACHINE, 3, 1);
            helper.assertItemEntityCountIs(contents.get(i), MACHINE, 3, counts.get(i));
        }
        helper.succeed();
    }

    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Block machine : List.of(ModBlocks.WASHING_MACHINE.get(), ModBlocks.MICROWAVE.get())) {
            WireTests.placeLooking(helper, new ItemStack(machine), MACHINE, Direction.EAST);
            helper.assertBlockProperty(MACHINE, FacingMachineBlock.FACING, Direction.WEST);
            helper.setBlock(MACHINE, Blocks.AIR);
        }
        helper.succeed();
    }
}
