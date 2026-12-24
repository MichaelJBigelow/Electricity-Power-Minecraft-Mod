package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.DoorbellChime;
import io.github.michaeljbigelow.electricitypower.menu.DoorbellMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** The doorbell: where it takes its power, when it rings, its chimes, and that a painted one is still a doorbell. */
final class DoorbellTests {
    private static final BlockPos BELL = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final WiredBlocks.Copies BRICKS = WiredBlocks.of(Identifier.withDefaultNamespace("bricks"));
    private static final List<DoorbellChime> ONCE = List.of(DoorbellChime.DING_DONG);
    private static final List<DoorbellChime> TWICE = List.of(DoorbellChime.DING_DONG, DoorbellChime.DING_DONG);

    private DoorbellTests() {
    }

    /** The front is in the north. */
    private static void bell(GameTestHelper helper) {
        helper.setBlock(BELL, ModBlocks.DOORBELL.get());
    }

    private static void bellWithPower(GameTestHelper helper) {
        bell(helper);
        NetworkTests.source(helper, BELL.above());
    }

    private static void click(GameTestHelper helper, Direction side, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(BELL);
        helper.useBlock(BELL, player, new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
    }

    private static void press(GameTestHelper helper) {
        click(helper, Direction.NORTH, ItemStack.EMPTY);
    }

    private static DoorbellBlockEntity blockEntity(GameTestHelper helper) {
        return helper.getBlockEntity(BELL, DoorbellBlockEntity.class);
    }

    /** Every chime that the bell plays from now on. */
    private static List<DoorbellChime> listen(GameTestHelper helper) {
        List<DoorbellChime> chimes = new ArrayList<>();
        Vec3 bell = Vec3.atCenterOf(helper.absolutePos(BELL));
        // Stays until the server stops, but only hears this one place.
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, event -> {
            if (event.getSound() != null && event.getPosition().distanceTo(bell) < 1) {
                ModSounds.DOORBELL.forEach((chime, sound) -> {
                    if (event.getSound().value() == sound.get()) {
                        chimes.add(chime);
                    }
                });
            }
        });
        return chimes;
    }

    private static void assertPowered(GameTestHelper helper, boolean expected) {
        helper.assertBlockProperty(BELL, DoorbellBlock.POWERED, expected);
    }

    private static void assertPressed(GameTestHelper helper, boolean expected) {
        helper.assertBlockProperty(BELL, DoorbellBlock.PRESSED, expected);
    }

    /** A plain one and a painted one, with a wire at each side after the other. */
    static void takesPowerOnlyAtTheTopAndTheBottom(GameTestHelper helper) {
        var sequence = helper.startSequence();
        for (Block kind : List.of(ModBlocks.DOORBELL.get(), BRICKS.doorbell().block().get())) {
            for (Direction side : Direction.values()) {
                boolean works = side.getAxis().isVertical();
                BlockPos wire = BELL.relative(side);
                sequence.thenExecute(() -> {
                    helper.setBlock(BELL, kind);
                    NetworkTests.wire(helper, wire, side);
                    NetworkTests.source(helper, wire.relative(side));
                }).thenExecuteAfter(SETTLE, () -> {
                    NetworkTests.assertEnergized(helper, wire, true);
                    assertPowered(helper, works);
                    helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(wire)).load(),
                            works ? 5L : 0L, "load with a wire at the side " + side);
                    helper.setBlock(wire.relative(side), Blocks.AIR);
                }).thenExecuteAfter(SETTLE, () -> {
                    assertPowered(helper, false);
                    helper.setBlock(wire, Blocks.AIR);
                });
            }
        }
        sequence.thenSucceed();
    }

    static void doesNotPassPowerOn(GameTestHelper helper) {
        bellWithPower(helper);
        for (Direction side : Direction.values()) {
            if (side != Direction.UP) {
                NetworkTests.wire(helper, BELL.relative(side), side);
            }
        }
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, true);
            for (Direction side : Direction.values()) {
                if (side != Direction.UP) {
                    NetworkTests.assertEnergized(helper, BELL.relative(side), false);
                }
            }
        }).thenSucceed();
    }

    /** A press while the chime still plays only moves the button. After that, it can ring again. */
    static void ringsOnceForEveryPress(GameTestHelper helper) {
        bellWithPower(helper);
        List<DoorbellChime> chimes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            assertPressed(helper, true);
            helper.assertValueEqual(chimes, ONCE, "chimes after the press");
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPressed(helper, false);
            press(helper);
            assertPressed(helper, true);
            helper.assertValueEqual(chimes, ONCE, "chimes after a second press");
        }).thenExecuteAfter(DoorbellChime.DING_DONG.ticks(), () -> {
            assertPressed(helper, false);
            press(helper);
            helper.assertValueEqual(chimes, TWICE, "chimes after a press in the end");
        }).thenSucceed();
    }

    static void isSilentWithoutPower(GameTestHelper helper) {
        bell(helper);
        List<DoorbellChime> chimes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            assertPressed(helper, true);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPressed(helper, false);
            helper.assertValueEqual(chimes, List.of(), "chimes");
        }).thenSucceed();
    }

    /** Ten lamps need all that the generator supplies. */
    static void isSilentDuringAnOverload(GameTestHelper helper) {
        BlockPos generator = BELL.above().north(2);
        PowerLimitTests.burningGenerator(helper, generator);
        // The bell is below the first outlet in the south.
        List<BlockPos> lamps = PowerLimitTests.outletsWithLamps(helper, generator, 10);
        bell(helper);
        List<DoorbellChime> chimes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, false);
            press(helper);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            helper.assertValueEqual(chimes, List.of(), "chimes during the overload");
            helper.destroyBlock(lamps.getFirst());
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, true);
            press(helper);
            helper.assertValueEqual(chimes, ONCE, "chimes with enough power");
        }).thenSucceed();
    }

    /** A click on any other side places the block in the hand, and one with an empty hand does nothing. */
    static void hasAButtonOnlyAtTheFront(GameTestHelper helper) {
        bellWithPower(helper);
        List<DoorbellChime> chimes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            for (Direction side : List.of(Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
                click(helper, side, ItemStack.EMPTY);
                click(helper, side, new ItemStack(Items.STONE));
                helper.assertBlockPresent(Blocks.STONE, BELL.relative(side));
            }
            assertPressed(helper, false);
            helper.assertValueEqual(chimes, List.of(), "chimes");
            click(helper, Direction.NORTH, new ItemStack(Items.STONE));
            helper.assertBlockPresent(Blocks.AIR, BELL.north());
            helper.assertValueEqual(chimes, ONCE, "chimes of a press with a block in the hand");
        }).thenSucceed();
    }

    private static DoorbellMenu dialog(GameTestHelper helper, Player player) {
        return (DoorbellMenu) ModBlocks.DOORBELL.get().dialog(helper.getLevel(), helper.absolutePos(BELL))
                .createMenu(1, player.getInventory(), player);
    }

    /** Every chime rings right after it was chosen, although the one before it is not over yet. */
    static void dialogChangesTheChime(GameTestHelper helper) {
        bell(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<DoorbellChime> chimes = listen(helper);
        DoorbellMenu menu = dialog(helper, player);
        helper.assertValueEqual(menu.chime(), DoorbellBlockEntity.DEFAULT_CHIME, "chime of a new doorbell");
        helper.assertFalse(menu.clickMenuButton(player, menu.chime().ordinal()), "the chime is already chosen");
        helper.assertFalse(menu.clickMenuButton(player, -1) || menu.clickMenuButton(player, DoorbellChime.values().length),
                "no such chime");
        helper.assertFalse(menu.isPowered(), "it has no power yet");
        NetworkTests.source(helper, BELL.above());
        List<DoorbellChime> chosen = new ArrayList<>();
        var sequence = helper.startSequence().thenIdle(SETTLE);
        // The default one comes last, because it is already chosen in the beginning.
        for (DoorbellChime chime : List.of(DoorbellChime.THREE_NOTES, DoorbellChime.ELECTRIC_BELL, DoorbellChime.BIG_BEN,
                DoorbellChime.DING_DONG)) {
            sequence.thenExecute(() -> {
                helper.assertTrue(menu.clickMenuButton(player, chime.ordinal()), "choosing " + chime);
                menu.broadcastChanges();
                helper.assertTrue(menu.isPowered(), "it has power");
                helper.assertValueEqual(menu.chime(), chime, "chime in the dialog");
                helper.assertValueEqual(blockEntity(helper).chime(), chime, "chime of the doorbell");
                helper.assertValueEqual(chimes, chosen, "chimes after choosing " + chime);
                press(helper);
                chosen.add(chime);
                helper.assertValueEqual(chimes, chosen, "chimes after a press with " + chime);
            }).thenIdle(DoorbellBlock.PRESS_TICKS + 1);
        }
        sequence.thenSucceed();
    }

    /** With empty hands or a tool, from every side and without ringing. A block in the hand is placed instead. */
    static void sneakingOpensTheDialog(GameTestHelper helper) {
        bellWithPower(helper);
        List<DoorbellChime> chimes = listen(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = helper.absolutePos(BELL);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            try {
                player.setPos(Vec3.atCenterOf(pos.north(2)));
                player.setShiftKeyDown(true);
                for (ItemStack stack : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_SWORD))) {
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    for (Direction side : Direction.values()) {
                        sneakClick(helper, player, side);
                        helper.assertTrue(player.containerMenu instanceof DoorbellMenu, "no dialog at " + side + " with " + stack);
                        helper.assertTrue(player.containerMenu.stillValid(player), "the dialog closes again");
                        player.closeContainer();
                    }
                }
                assertPressed(helper, false);
                helper.assertValueEqual(chimes, List.of(), "chimes");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
                sneakClick(helper, player, Direction.NORTH);
                helper.assertFalse(player.containerMenu instanceof DoorbellMenu, "a dialog with a block in the hand");
                helper.assertBlockPresent(Blocks.STONE, BELL.north());
                assertPressed(helper, false);
            } finally {
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
        }).thenSucceed();
    }

    private static void sneakClick(GameTestHelper helper, ServerPlayer player, Direction side) {
        BlockPos pos = helper.absolutePos(BELL);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false));
    }

    /** The painted one also still gets its power, and the dialog stays open. */
    static void keepsItsChime(GameTestHelper helper) {
        bellWithPower(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(BELL.north(2))));
        List<DoorbellChime> chimes = listen(helper);
        blockEntity(helper).setChime(DoorbellChime.ELECTRIC_BELL);
        DoorbellMenu menu = dialog(helper, player);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            helper.setBlock(BELL, BRICKS.applyTo(helper.getBlockState(BELL)));
            helper.assertValueEqual(blockEntity(helper).chime(), DoorbellChime.ELECTRIC_BELL, "chime after painting");
            helper.assertTrue(menu.stillValid(player), "the dialog closes when the doorbell is painted");
            press(helper);
            helper.assertValueEqual(chimes, List.of(DoorbellChime.ELECTRIC_BELL), "chimes of the painted doorbell");
            helper.setBlock(BELL.above(), Blocks.AIR);
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, false);
            NetworkTests.source(helper, BELL.above());
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, true);
            var registries = helper.getLevel().registryAccess();
            BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(BELL), helper.getBlockState(BELL),
                    blockEntity(helper).saveWithFullMetadata(registries), registries);
            helper.assertTrue(loaded instanceof DoorbellBlockEntity doorbell && doorbell.chime() == DoorbellChime.ELECTRIC_BELL,
                    "the chime is lost when the world is saved");
            helper.setBlock(BELL, Blocks.AIR);
            bell(helper);
            helper.assertValueEqual(blockEntity(helper).chime(), DoorbellBlockEntity.DEFAULT_CHIME, "chime of a new doorbell");
        }).thenSucceed();
    }

    /** The painted one is a different block, so the game does not know that the button of the old one was pressed. */
    static void canBePaintedWhileItRings(GameTestHelper helper) {
        bellWithPower(helper);
        List<DoorbellChime> chimes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            BlockState painted = BRICKS.applyTo(helper.getBlockState(BELL));
            helper.assertTrue(painted != null && painted.is(BRICKS.doorbell().block().get()), "It became " + painted);
            helper.setBlock(BELL, painted);
            assertPressed(helper, true);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPressed(helper, false);
            assertPowered(helper, true);
            helper.assertValueEqual(chimes, ONCE, "chimes");
        }).thenSucceed();
    }

    /** Also if the player looks up or down. */
    static void frontFacesThePlayer(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            WireTests.placeLooking(helper, new ItemStack(ModItems.DOORBELL.get()), pos, look);
            // They face south while they look up or down.
            helper.assertBlockProperty(pos, DoorbellBlock.FACING,
                    look.getAxis().isHorizontal() ? look.getOpposite() : Direction.NORTH);
        }
        helper.succeed();
    }

    static void correctsAWrongState(GameTestHelper helper) {
        helper.setBlock(BELL, ModBlocks.DOORBELL.get().defaultBlockState().setValue(DoorbellBlock.POWERED, true)
                .setValue(DoorbellBlock.PRESSED, true));
        helper.startSequence().thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPowered(helper, false);
            assertPressed(helper, false);
        }).thenSucceed();
    }

    static void hasRecipe(GameTestHelper helper) {
        FloorLampTests.assertRecipe(helper, CraftingInput.of(1, 3, List.of(new ItemStack(Items.STONE_BUTTON),
                new ItemStack(Items.NOTE_BLOCK), new ItemStack(ModItems.WIRE.get()))), ModItems.DOORBELL.get());
        helper.succeed();
    }
}
