package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** The doorbell: where it takes its power, when it rings, and that a painted one is still a doorbell. */
final class DoorbellTests {
    private static final BlockPos BELL = new BlockPos(7, 4, 7);
    private static final int SETTLE = NetworkTests.SETTLE;
    private static final WiredBlocks.Copies BRICKS = WiredBlocks.of(Identifier.withDefaultNamespace("bricks"));
    private static final List<Float> DING = List.of(0.63F);
    private static final List<Float> DING_DONG = List.of(0.63F, 0.5F);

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

    /** The pitch of every note that the bell plays from now on. */
    private static List<Float> listen(GameTestHelper helper) {
        List<Float> notes = new ArrayList<>();
        Vec3 bell = Vec3.atCenterOf(helper.absolutePos(BELL));
        // Stays until the server stops, but only hears this one place.
        NeoForge.EVENT_BUS.addListener(PlayLevelSoundEvent.AtPosition.class, event -> {
            if (event.getSound() != null && event.getSound().value() == ModSounds.DOORBELL.get()
                    && event.getPosition().distanceTo(bell) < 1) {
                notes.add(event.getNewPitch());
            }
        });
        return notes;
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

    /** Two notes, also if somebody presses the button again before the second one. After that, it can ring again. */
    static void ringsTwoNotes(GameTestHelper helper) {
        bellWithPower(helper);
        List<Float> notes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            assertPressed(helper, true);
            helper.assertValueEqual(notes, DING, "notes after the press");
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS / 2, () -> {
            press(helper);
            assertPressed(helper, true);
            helper.assertValueEqual(notes, DING, "notes after a second press");
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS, () -> {
            assertPressed(helper, false);
            helper.assertValueEqual(notes, DING_DONG, "notes in the end");
            notes.clear();
            press(helper);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () ->
                helper.assertValueEqual(notes, DING_DONG, "notes of the next press")).thenSucceed();
    }

    static void isSilentWithoutPower(GameTestHelper helper) {
        bell(helper);
        List<Float> notes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            assertPressed(helper, true);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPressed(helper, false);
            helper.assertValueEqual(notes, List.of(), "notes");
        }).thenSucceed();
    }

    /** Ten lamps need all that the generator supplies. */
    static void isSilentDuringAnOverload(GameTestHelper helper) {
        BlockPos generator = BELL.above().north(2);
        PowerLimitTests.burningGenerator(helper, generator);
        // The bell is below the first outlet in the south.
        List<BlockPos> lamps = PowerLimitTests.outletsWithLamps(helper, generator, 10);
        bell(helper);
        List<Float> notes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, false);
            press(helper);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            helper.assertValueEqual(notes, List.of(), "notes during the overload");
            helper.destroyBlock(lamps.getFirst());
        }).thenExecuteAfter(SETTLE, () -> {
            assertPowered(helper, true);
            press(helper);
            helper.assertValueEqual(notes, DING, "notes with enough power");
        }).thenSucceed();
    }

    /** A click on any other side places the block in the hand, and one with an empty hand does nothing. */
    static void hasAButtonOnlyAtTheFront(GameTestHelper helper) {
        bellWithPower(helper);
        List<Float> notes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            for (Direction side : List.of(Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
                click(helper, side, ItemStack.EMPTY);
                click(helper, side, new ItemStack(Items.STONE));
                helper.assertBlockPresent(Blocks.STONE, BELL.relative(side));
            }
            assertPressed(helper, false);
            helper.assertValueEqual(notes, List.of(), "notes");
            click(helper, Direction.NORTH, new ItemStack(Items.STONE));
            helper.assertBlockPresent(Blocks.AIR, BELL.north());
            helper.assertValueEqual(notes, DING, "notes of a press with a block in the hand");
        }).thenSucceed();
    }

    /** The painted one is a different block, so the game does not know that the button of the old one was pressed. */
    static void canBePaintedWhileItRings(GameTestHelper helper) {
        bellWithPower(helper);
        List<Float> notes = listen(helper);
        helper.startSequence().thenExecuteAfter(SETTLE, () -> {
            press(helper);
            BlockState painted = BRICKS.applyTo(helper.getBlockState(BELL));
            helper.assertTrue(painted != null && painted.is(BRICKS.doorbell().block().get()), "It became " + painted);
            helper.setBlock(BELL, painted);
            assertPressed(helper, true);
        }).thenExecuteAfter(DoorbellBlock.PRESS_TICKS + 1, () -> {
            assertPressed(helper, false);
            assertPowered(helper, true);
            helper.assertValueEqual(notes, DING_DONG, "notes");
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
