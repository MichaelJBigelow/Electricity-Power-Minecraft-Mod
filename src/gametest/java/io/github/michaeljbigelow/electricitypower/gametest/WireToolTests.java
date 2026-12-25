package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.wiring.WireEnd;
import io.github.michaeljbigelow.electricitypower.wiring.WirePlan;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/** The Wire Tool: which way its lines go, what they connect, and when it refuses to build. */
final class WireToolTests {
    /** A generator with its front to the west, and an outlet further to the east and to the south. */
    private static final BlockPos GENERATOR = new BlockPos(3, 2, 4);
    private static final BlockPos OUTLET = new BlockPos(9, 2, 8);
    private static final BlockPos CENTER = new BlockPos(7, 3, 7);

    private WireToolTests() {
    }

    private static Player player(GameTestHelper helper, int wires, int corners) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WIRE_TOOL.get()));
        player.getInventory().setItem(10, new ItemStack(ModItems.WIRE.get(), wires));
        player.getInventory().setItem(11, new ItemStack(ModItems.WIRE_CORNER.get(), corners));
        return player;
    }

    private static int count(Player player, Item item) {
        return player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), true, 0, player.inventoryMenu.getCraftSlots());
    }

    private static InteractionResult click(GameTestHelper helper, Player player, BlockPos pos, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        return click(player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
    }

    /** The game asks the item first and the block only after that. */
    private static InteractionResult click(Player player, BlockHitResult hit) {
        return player.getMainHandItem().onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static boolean hasStart(Player player) {
        return player.getMainHandItem().has(ModDataComponents.WIRE_START.get());
    }

    private static void placeGeneratorAndOutlet(GameTestHelper helper) {
        helper.setBlock(GENERATOR, ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.WEST));
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.EAST));
    }

    private static void assertWire(GameTestHelper helper, BlockPos pos, Direction end, Direction otherEnd) {
        BlockState state = helper.getBlockState(pos);
        helper.assertTrue(state.is(end == otherEnd.getOpposite() ? ModBlocks.WIRE.get() : ModBlocks.WIRE_CORNER.get()),
                "wire at " + pos.toShortString() + ": " + state);
        helper.assertValueEqual(Faces.directions(((WiringBlock) state.getBlock()).describeNode(state).inputs()),
                Set.of(end, otherEnd), "ends of the wire at " + pos.toShortString());
    }

    private static int countWires(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, ModGameTests.WIDTH - 1, ModGameTests.HEIGHT - 1, ModGameTests.WIDTH - 1)) {
            BlockState state = helper.getBlockState(pos);
            count += state.is(ModBlocks.WIRE.get()) || state.is(ModBlocks.WIRE_CORNER.get()) ? 1 : 0;
        }
        return count;
    }

    private static void assertProblem(GameTestHelper helper, Player player, BlockPos first, Direction firstSide, BlockPos second,
            Direction secondSide, WirePlan.Problem expected) {
        int before = countWires(helper);
        WirePlan plan = WirePlan.create(helper.getLevel(), player, end(helper, first, firstSide), end(helper, second, secondSide));
        helper.assertValueEqual(plan.problem(), expected, "problem");
        player.getMainHandItem().set(ModDataComponents.WIRE_START.get(), end(helper, first, firstSide));
        click(helper, player, second, secondSide);
        helper.assertValueEqual(countWires(helper), before, "wires after " + expected);
        helper.assertTrue(hasStart(player), "The first side is not picked any more after " + expected);
    }

    private static WireEnd end(GameTestHelper helper, BlockPos pos, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        return WireEnd.clicked(helper.getLevel(), absolute, side, Vec3.atCenterOf(absolute).relative(side, 0.5));
    }

    /** It makes no difference which one is clicked first. */
    static void leadsFromTheGeneratorToTheOutlet(GameTestHelper helper) {
        for (boolean isOutletFirst : List.of(false, true)) {
            BlockPos.betweenClosed(4, 2, 4, 9, 2, 8).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            placeGeneratorAndOutlet(helper);
            Player player = player(helper, 20, 0);
            click(helper, player, isOutletFirst ? OUTLET : GENERATOR, isOutletFirst ? Direction.WEST : Direction.EAST);
            helper.assertTrue(hasStart(player), "The first click picks nothing");
            helper.assertValueEqual(countWires(helper), 0, "wires after the first click");
            click(helper, player, isOutletFirst ? GENERATOR : OUTLET, isOutletFirst ? Direction.EAST : Direction.WEST);
            helper.assertFalse(hasStart(player), "The first side is still picked");
            // Five to the east and four to the south, with as few corners as possible.
            helper.assertValueEqual(countWires(helper), 9, "wires");
            helper.assertValueEqual(count(player, ModItems.WIRE.get()), 11, "wires that are left");
            helper.assertValueEqual(corners(helper), 2, "corners");
        }
        helper.setBlock(GENERATOR, ModBlocks.CREATIVE_POWER_SOURCE.get());
        helper.runAfterDelay(NetworkTests.SETTLE + 1, () -> {
            helper.assertBlockProperty(OUTLET, OutletBlock.POWERED, true);
            helper.succeed();
        });
    }

    private static int corners(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, ModGameTests.WIDTH - 1, ModGameTests.HEIGHT - 1, ModGameTests.WIDTH - 1)) {
            count += helper.getBlockState(pos).is(ModBlocks.WIRE_CORNER.get()) ? 1 : 0;
        }
        return count;
    }

    /** Fills a gap of one block. The sides that are clicked decide what is not clear from the blocks. */
    static void fillsASingleGap(GameTestHelper helper) {
        for (Direction first : Direction.values()) {
            for (Direction second : Direction.values()) {
                if (first == second) {
                    continue;
                }
                helper.setBlock(CENTER.relative(first), Blocks.STONE);
                helper.setBlock(CENTER.relative(second), Blocks.STONE);
                helper.setBlock(CENTER, Blocks.AIR);
                Player player = player(helper, 0, 1);
                click(helper, player, CENTER.relative(first), first.getOpposite());
                click(helper, player, CENTER.relative(second), second.getOpposite());
                assertWire(helper, CENTER, first, second);
                helper.assertValueEqual(count(player, ModItems.WIRE_CORNER.get()), 0, "corners that are left");
                helper.setBlock(CENTER.relative(first), Blocks.AIR);
                helper.setBlock(CENTER.relative(second), Blocks.AIR);
            }
        }
        helper.succeed();
    }

    /** A click on the floor in front of a block connects to it, and a click on the ground elsewhere goes straight on. */
    static void connectsToWhatIsNextToTheFloor(GameTestHelper helper) {
        BlockPos.betweenClosed(1, 1, 1, 12, 1, 12).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        placeGeneratorAndOutlet(helper);
        helper.setBlock(OUTLET, Blocks.AIR);
        Player player = player(helper, 20, 0);
        // Nothing is at the far end, so the line goes straight on there.
        click(helper, player, new BlockPos(8, 1, 4), Direction.UP);
        click(helper, player, GENERATOR.east().below(), Direction.UP);
        for (int x = 4; x <= 8; x++) {
            assertWire(helper, new BlockPos(x, 2, 4), Direction.WEST, Direction.EAST);
        }
        // A click on the side of a thin wire means its open end.
        BlockPos last = new BlockPos(8, 2, 4);
        helper.setBlock(OUTLET, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.EAST));
        click(helper, player, last, Direction.UP);
        helper.assertValueEqual(player.getMainHandItem().get(ModDataComponents.WIRE_START.get()).side(), Direction.EAST, "open end");
        click(helper, player, OUTLET, Direction.NORTH);
        assertWire(helper, last.east(), Direction.WEST, Direction.SOUTH);
        for (int z = 5; z <= 7; z++) {
            assertWire(helper, new BlockPos(9, 2, z), Direction.NORTH, Direction.SOUTH);
        }
        helper.succeed();
    }

    /** The tool gets the click and not the block. */
    static void doesNotUseTheClickedBlock(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.UP));
        helper.setBlock(CENTER.east(3), ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.UP));
        Player player = player(helper, 5, 0);
        helper.assertTrue(click(helper, player, CENTER, Direction.EAST).consumesAction(), "The switch would get the click");
        helper.assertTrue(click(helper, player, CENTER.east(3), Direction.WEST).consumesAction(), "The switch would get the click");
        assertWire(helper, CENTER.east(), Direction.WEST, Direction.EAST);
        assertWire(helper, CENTER.east(2), Direction.WEST, Direction.EAST);
        helper.assertBlockProperty(CENTER, SwitchBlock.ON, false);
        helper.succeed();
    }

    static void goesAroundObstacles(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        BlockPos.betweenClosed(6, 1, 1, 6, 4, 12).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(new BlockPos(6, 3, 6), Blocks.AIR);
        Player player = player(helper, 20, 0);
        click(helper, player, GENERATOR, Direction.EAST);
        click(helper, player, OUTLET, Direction.WEST);
        assertWire(helper, new BlockPos(6, 3, 6), Direction.WEST, Direction.EAST);
        helper.assertValueEqual(countWires(helper), 11, "wires");
        helper.succeed();
    }

    static void takesBothKindsOfWire(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        // Seven straight wires and two corners are needed.
        Player player = player(helper, 3, 7);
        player.getInventory().setItem(20, new ItemStack(ModItems.WIRE_JUNCTION.get(), 5));
        click(helper, player, GENERATOR, Direction.EAST);
        click(helper, player, OUTLET, Direction.WEST);
        helper.assertValueEqual(countWires(helper), 9, "wires");
        helper.assertValueEqual(count(player, ModItems.WIRE.get()), 0, "wires that are left");
        helper.assertValueEqual(count(player, ModItems.WIRE_CORNER.get()), 1, "corners that are left");
        helper.assertValueEqual(count(player, ModItems.WIRE_JUNCTION.get()), 5, "junctions that are left");
        helper.succeed();
    }

    /** Their supply adds up, so it makes sense to connect them. */
    static void joinsTwoGenerators(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        BlockPos other = GENERATOR.east(4);
        helper.setBlock(other, ModBlocks.COAL_GENERATOR.get().defaultBlockState().setValue(CoalGeneratorBlock.FACING, Direction.EAST));
        Player player = player(helper, 3, 0);
        click(helper, player, GENERATOR, Direction.EAST);
        click(helper, player, other, Direction.WEST);
        for (int i = 1; i <= 3; i++) {
            assertWire(helper, GENERATOR.east(i), Direction.WEST, Direction.EAST);
        }
        helper.succeed();
    }

    static void refusesWhatCannotWork(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        BlockPos station = new BlockPos(3, 5, 10);
        helper.setBlock(station, ModBlocks.CHARGING_STATION.get());
        Player player = player(helper, 8, 0);
        assertProblem(helper, player, GENERATOR, Direction.EAST, OUTLET, Direction.WEST, WirePlan.Problem.NOT_ENOUGH_WIRES);
        assertProblem(helper, player, GENERATOR, Direction.EAST, GENERATOR, Direction.EAST, WirePlan.Problem.SAME_SIDE);
        assertProblem(helper, player, GENERATOR, Direction.EAST, station, Direction.UP, WirePlan.Problem.NO_CONNECTION);

        // The place next to the outlet is walled in.
        BlockPos closed = OUTLET.west();
        for (Direction side : Direction.values()) {
            if (side != Direction.EAST) {
                helper.setBlock(closed.relative(side), Blocks.STONE);
            }
        }
        assertProblem(helper, player, GENERATOR, Direction.EAST, OUTLET, Direction.WEST, WirePlan.Problem.NO_WAY);
        helper.setBlock(closed, Blocks.STONE);
        assertProblem(helper, player, GENERATOR, Direction.EAST, OUTLET, Direction.WEST, WirePlan.Problem.NO_ROOM);
        helper.succeed();
    }

    /** The player picks one side, travels far away and clicks again. The first block must not be loaded because of that. */
    static void doesNotLoadTheChunkOfAFarAwayStart(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        Player player = player(helper, 20, 0);
        BlockPos far = helper.absolutePos(GENERATOR).east(20_000);
        helper.assertFalse(helper.getLevel().isLoaded(far), "The chunk is loaded before the click");
        WireEnd start = new WireEnd(GlobalPos.of(helper.getLevel().dimension(), far), Direction.EAST);
        player.getMainHandItem().set(ModDataComponents.WIRE_START.get(), start);
        click(helper, player, OUTLET, Direction.WEST);
        helper.assertFalse(helper.getLevel().isLoaded(far), "The click loads the chunk");
        helper.assertTrue(hasStart(player), "The first side is not picked any more");
        helper.assertValueEqual(WirePlan.create(helper.getLevel(), player, start, end(helper, OUTLET, Direction.WEST)).problem(),
                WirePlan.Problem.TOO_FAR, "problem");
        helper.succeed();
    }

    static void picksNothingWhereNoWireConnects(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        helper.setBlock(CENTER, ModBlocks.LAMP.get());
        Player player = player(helper, 8, 0);
        click(helper, player, GENERATOR, Direction.WEST);
        helper.assertFalse(hasStart(player), "The front of a generator can be picked");
        click(helper, player, CENTER, Direction.NORTH);
        helper.assertFalse(hasStart(player), "A lamp can be picked");
        helper.succeed();
    }

    static void sneakingCancels(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        Player player = player(helper, 8, 0);
        click(helper, player, GENERATOR, Direction.EAST);
        helper.assertTrue(hasStart(player), "The first click picks nothing");
        player.setShiftKeyDown(true);
        click(helper, player, OUTLET, Direction.WEST);
        helper.assertFalse(hasStart(player), "The first side is still picked");
        helper.assertValueEqual(countWires(helper), 0, "wires");
        helper.succeed();
    }

    /** This is what the server does when a player presses Esc. */
    static void escCancels(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        Player player = player(helper, 8, 0);
        WireToolItem.cancel(player);
        click(helper, player, GENERATOR, Direction.EAST);
        helper.assertTrue(hasStart(player), "The first click picks nothing");
        WireToolItem.cancel(player);
        helper.assertFalse(hasStart(player), "The first side is still picked");
        helper.assertTrue(player.getMainHandItem().is(ModItems.WIRE_TOOL.get()), "The tool is gone");

        // The next click is a first one again, also if the tool is in the other hand after that.
        click(helper, player, OUTLET, Direction.WEST);
        helper.assertValueEqual(countWires(helper), 0, "wires");
        ItemStack tool = player.getMainHandItem();
        player.setItemInHand(InteractionHand.OFF_HAND, tool);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(WireToolItem.findStarted(player) == tool, "The tool in the other hand has no line");
        WireToolItem.cancel(player);
        helper.assertFalse(tool.has(ModDataComponents.WIRE_START.get()), "The first side is still picked in the other hand");
        helper.succeed();
    }

    static void doesNotBuildIntoAnimals(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        helper.setBlock(GENERATOR.east(3).below(), Blocks.STONE);
        helper.setBlock(OUTLET, Blocks.AIR);
        helper.setBlock(GENERATOR.east(6), ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.EAST));
        helper.spawnWithNoFreeWill(EntityTypes.PIG, GENERATOR.east(3));
        assertProblem(helper, player(helper, 20, 0), GENERATOR, Direction.EAST, GENERATOR.east(6), Direction.WEST,
                WirePlan.Problem.OBSTRUCTED);
        helper.succeed();
    }

    /** If another mod protects one of the places, nothing is built and nothing is used up. */
    static void respectsProtectedLand(GameTestHelper helper) {
        placeGeneratorAndOutlet(helper);
        Player player = player(helper, 20, 0);
        Consumer<BlockEvent.EntityPlaceEvent> protection = event -> {
            if (event.getEntity() == player) {
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, protection);
        try {
            click(helper, player, GENERATOR, Direction.EAST);
            click(helper, player, OUTLET, Direction.WEST);
        } finally {
            NeoForge.EVENT_BUS.unregister(protection);
        }
        helper.assertValueEqual(countWires(helper), 0, "wires");
        helper.assertValueEqual(count(player, ModItems.WIRE.get()), 20, "wires that are left");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack wire = new ItemStack(ModItems.WIRE.get());
        ItemStack none = ItemStack.EMPTY;
        CraftingInput input = CraftingInput.of(3, 3, List.of(wire, none, wire, none, new ItemStack(Items.IRON_INGOT), none,
                none, new ItemStack(Items.COPPER_INGOT), none));
        ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .orElseThrow().value().assemble(input);
        helper.assertTrue(result.is(ModItems.WIRE_TOOL.get()), "The recipe makes " + result);
        helper.assertValueEqual(result.getMaxStackSize(), 1, "stack size");
        helper.succeed();
    }
}
