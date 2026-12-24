package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBend;
import io.github.michaeljbigelow.electricitypower.item.PaintbrushItem;
import io.github.michaeljbigelow.electricitypower.menu.PaintbrushMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The paintbrush: which blocks it paints, that nothing but the look changes, and its dialog. */
final class PaintbrushTests {
    private static final BlockPos POS = new BlockPos(7, 4, 7);
    private static final WiredBlocks.Copies STONE = facade("stone");
    private static final WiredBlocks.Copies BRICKS = facade("bricks");
    private static final WiredBlocks.Copies GLASS = facade("glass");

    private PaintbrushTests() {
    }

    private static WiredBlocks.Copies facade(String vanillaBlock) {
        return WiredBlocks.of(Identifier.withDefaultNamespace(vanillaBlock));
    }

    private static ItemStack brush(WiredBlocks.Copies facade) {
        ItemStack stack = new ItemStack(ModItems.PAINTBRUSH.get());
        if (facade != null) {
            stack.set(ModDataComponents.FACADE.get(), facade.entry().source());
        }
        return stack;
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return new BlockHitResult(Vec3.atCenterOf(absolute).relative(Direction.UP, 0.5), Direction.UP, absolute, false);
    }

    /** Right-clicks a block with a brush that has the given facade, or none. */
    private static BlockState paint(GameTestHelper helper, BlockPos pos, WiredBlocks.Copies facade, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        // Mock players do not get this from their mode.
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, brush(facade));
        // The game calls this before the block gets the click. If it has a result, the block does not get it.
        boolean isDone = player.getMainHandItem()
                .onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, pos))).consumesAction();
        if (!isDone) {
            helper.useBlock(pos, player, hit(helper, pos));
        }
        return helper.getBlockState(pos);
    }

    private static BlockState paint(GameTestHelper helper, BlockPos pos, WiredBlocks.Copies facade) {
        return paint(helper, pos, facade, GameType.SURVIVAL);
    }

    /** Every kind of block in every state: it stays the same kind, and every property keeps its value. */
    static void keepsKindAndState(GameTestHelper helper) {
        for (WiredBlocks.Kind kind : WiredBlocks.Kind.values()) {
            for (BlockState before : STONE.get(kind).block().get().getStateDefinition().getPossibleStates()) {
                helper.setBlock(POS, before);
                BlockState after = paint(helper, POS, BRICKS);
                helper.assertTrue(after.is(BRICKS.get(kind).block().get()), before + " became " + after);
                for (Property<?> property : before.getProperties()) {
                    helper.assertValueEqual(after.getValue(property), before.getValue(property), property + " of " + before);
                }
                helper.assertTrue(paint(helper, POS, STONE) == before, before + " cannot be painted back");
            }
        }
        helper.succeed();
    }

    /** All facades of the catalog work on all kinds of blocks. */
    static void everyFacadeWorks(GameTestHelper helper) {
        for (WiredBlocks.Kind kind : WiredBlocks.Kind.values()) {
            BlockState state = STONE.get(kind).block().get().defaultBlockState();
            for (WiredBlocks.Copies facade : WiredBlocks.ALL) {
                BlockState painted = facade.applyTo(state);
                helper.assertTrue(painted != null && painted.is(facade.get(kind).block().get()), kind + " became " + painted);
                helper.assertValueEqual(facade.get(kind).block().get().original().getBlock(), facade.original(), "original of " + painted);
                state = painted;
            }
        }
        helper.succeed();
    }

    /** An Outlet, a Switch and a Doorbell from the crafting table can be painted too, and turn in the same direction. */
    static void paintsPlainBlocks(GameTestHelper helper) {
        for (Direction front : Direction.values()) {
            helper.setBlock(POS, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, front));
            helper.assertTrue(paint(helper, POS, BRICKS) == BRICKS.outlet().block().get().defaultBlockState()
                    .setValue(OutletBlock.FACING, front), "outlet to the " + front);
            helper.setBlock(POS, ModBlocks.SWITCH.get().defaultBlockState().setValue(SwitchBlock.FACING, front)
                    .setValue(SwitchBlock.ON, true));
            helper.assertTrue(paint(helper, POS, BRICKS) == BRICKS.toggle().block().get().defaultBlockState()
                    .setValue(SwitchBlock.FACING, front).setValue(SwitchBlock.ON, true), "switch to the " + front);
        }
        for (Direction front : Direction.Plane.HORIZONTAL) {
            helper.setBlock(POS, ModBlocks.DOORBELL.get().defaultBlockState().setValue(DoorbellBlock.FACING, front));
            helper.assertTrue(paint(helper, POS, BRICKS) == BRICKS.doorbell().block().get().defaultBlockState()
                    .setValue(DoorbellBlock.FACING, front), "doorbell to the " + front);
        }
        helper.succeed();
    }

    /** Thin wires would become full blocks, and all other blocks have no copies. */
    static void leavesOtherBlocksAlone(GameTestHelper helper) {
        for (Block block : List.of(ModBlocks.WIRE.get(), ModBlocks.WIRE_CORNER.get(), ModBlocks.WIRE_JUNCTION.get(),
                ModBlocks.BOOSTER.get(), ModBlocks.REDSTONE_RELAY.get(), ModBlocks.POWER_METER.get(), Blocks.STONE)) {
            helper.setBlock(POS, block);
            BlockState before = helper.getBlockState(POS);
            helper.assertTrue(paint(helper, POS, BRICKS) == before, before + " was changed");
        }
        helper.succeed();
    }

    /** Neither a brush without a facade nor one with the same facade turns a switch on. In adventure mode, nothing is painted. */
    static void sometimesPaintsNothing(GameTestHelper helper) {
        for (Block block : List.of(ModBlocks.SWITCH.get(), STONE.toggle().block().get(), STONE.outlet().block().get(),
                STONE.doorbell().block().get(), STONE.straight().block().get())) {
            helper.setBlock(POS, block);
            BlockState before = helper.getBlockState(POS);
            helper.assertTrue(paint(helper, POS, null) == before, before + " was changed without a facade");
            if (!before.is(ModBlocks.SWITCH.get())) {
                helper.assertTrue(paint(helper, POS, STONE) == before, before + " was changed by the same facade");
            }
        }
        helper.setBlock(POS, STONE.straight().block().get());
        helper.assertTrue(paint(helper, POS, BRICKS, GameType.ADVENTURE).is(STONE.straight().block().get()), "painted in adventure mode");
        // The facade of a different version of the mod, for example.
        ItemStack unknown = new ItemStack(ModItems.PAINTBRUSH.get());
        unknown.set(ModDataComponents.FACADE.get(), Identifier.withDefaultNamespace("no_such_block"));
        helper.assertTrue(PaintbrushItem.facade(unknown) == null, "facade of an unknown block");
        helper.succeed();
    }

    /** Paints a line from the source to a lamp while it is in use. The switch and the outlet work like those without a facade. */
    static void paintedLineKeepsWorking(GameTestHelper helper) {
        BlockPos source = new BlockPos(2, 4, 8);
        BlockPos wire = source.east();
        BlockPos toggle = wire.east();
        BlockPos corner = toggle.east();
        BlockPos outlet = corner.south();
        BlockPos lamp = outlet.south();
        NetworkTests.source(helper, source);
        helper.setBlock(wire, STONE.straight().block().get().defaultBlockState().setValue(StraightWiringBlock.FACING, Direction.EAST));
        helper.setBlock(toggle, STONE.toggle().block().get().defaultBlockState().setValue(SwitchBlock.FACING, Direction.UP));
        helper.setBlock(corner, STONE.corner().block().get().defaultBlockState()
                .setValue(CornerWiringBlock.BEND, WireBend.of(Direction.WEST, Direction.SOUTH)));
        helper.setBlock(outlet, STONE.outlet().block().get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
        helper.setBlock(lamp, ModBlocks.LAMP.get());
        helper.startSequence().thenExecuteAfter(NetworkTests.SETTLE, () -> {
            helper.assertBlockProperty(outlet, OutletBlock.POWERED, false);
            helper.useBlock(toggle);
            helper.assertBlockProperty(toggle, SwitchBlock.ON, true);
        }).thenExecuteAfter(NetworkTests.SETTLE, () -> {
            helper.assertBlockProperty(outlet, OutletBlock.POWERED, true);
            helper.assertBlockProperty(lamp, LampBlock.LIT, true);
            for (BlockPos pos : List.of(wire, toggle, corner, outlet)) {
                paint(helper, pos, GLASS);
            }
        }).thenExecuteFor(5 * NetworkTests.SETTLE, () -> {
            helper.assertBlockPresent(GLASS.outlet().block().get(), outlet);
            helper.assertBlockProperty(outlet, OutletBlock.POWERED, true);
            helper.assertBlockProperty(lamp, LampBlock.LIT, true);
        }).thenExecute(() -> helper.useBlock(toggle)).thenExecuteAfter(NetworkTests.SETTLE, () -> {
            // The network still knows where the outlet is.
            helper.assertBlockProperty(outlet, OutletBlock.POWERED, false);
            helper.assertBlockProperty(lamp, LampBlock.LIT, false);
        }).thenSucceed();
    }

    /** Sneaking and right-clicking opens the dialog, in the air and on every block. A button there chooses the facade. */
    static void dialogChoosesTheFacade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(POS, STONE.toggle().block().get());
        BlockState before = helper.getBlockState(POS);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.above())));
            player.setShiftKeyDown(true);
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = brush(null);
                player.setItemInHand(hand, stack);
                player.gameMode.useItemOn(player, level, stack, hand, hit(helper, POS));
                PaintbrushMenu menu = menu(helper, player);
                helper.assertTrue(menu.facade() < 0, "a new brush has a facade");
                helper.assertFalse(menu.clickMenuButton(player, -1), "button -1");
                helper.assertFalse(menu.clickMenuButton(player, WiredBlocks.ALL.size()), "button after the last one");
                helper.assertTrue(PaintbrushItem.facade(stack) == null, "a wrong button chooses a facade");
                helper.assertTrue(menu.clickMenuButton(player, WiredBlocks.ALL.indexOf(BRICKS)), "button for bricks");
                helper.assertTrue(PaintbrushItem.facade(stack) == BRICKS, "the brush does not remember the facade");
                player.closeContainer();

                player.gameMode.useItem(player, level, stack, hand);
                menu = menu(helper, player);
                helper.assertValueEqual(menu.facade(), WiredBlocks.ALL.indexOf(BRICKS), "facade in the dialog");
                player.setItemInHand(hand, ItemStack.EMPTY);
                helper.assertFalse(menu.stillValid(player), "the dialog stays open without a brush");
                helper.assertFalse(menu.clickMenuButton(player, 0), "button without a brush");
                player.closeContainer();
            }
            helper.assertTrue(helper.getBlockState(POS) == before, "opening the dialog has changed the block");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    private static PaintbrushMenu menu(GameTestHelper helper, Player player) {
        helper.assertTrue(player.containerMenu instanceof PaintbrushMenu, "the dialog is not open");
        return (PaintbrushMenu) player.containerMenu;
    }

    static void hasRecipe(GameTestHelper helper) {
        for (ItemStack wool : Stream.of(Items.WOOL.white(), Items.WOOL.blue()).map(ItemStack::new).toList()) {
            CraftingInput input = CraftingInput.of(1, 3, List.of(wool, new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.STICK)));
            ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .orElseThrow().value().assemble(input);
            helper.assertTrue(result.is(ModItems.PAINTBRUSH.get()), "The recipe makes " + result);
        }
        helper.succeed();
    }
}
