package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.BeamLightBlock;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.item.FlashlightItem;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The flashlight and the light that it makes. */
final class FlashlightTests {
    /** Where the player stands. They look east. */
    private static final BlockPos FEET = new BlockPos(2, 2, 8);
    private static final BlockPos EYES = FEET.above();
    private static final BlockPos WALL = EYES.east(10);
    /** The brightest light is right in front of the wall. */
    private static final BlockPos SPOT = WALL.west();

    private FlashlightTests() {
    }

    private static ItemStack flashlight(int charge) {
        ItemStack stack = new ItemStack(ModItems.FLASHLIGHT.get());
        stack.set(ModDataComponents.BATTERY.get(), Battery.full(FlashlightItem.CAPACITY).withCharge(charge));
        return stack;
    }

    private static int charge(ItemStack stack) {
        return stack.get(ModDataComponents.BATTERY.get()).charge();
    }

    private static void rightClick(GameTestHelper helper, Player player, InteractionHand hand) {
        player.getItemInHand(hand).use(helper.getLevel(), player, hand);
    }

    /** A player in the world with a flashlight in the first slot of the hotbar, and a wall in front of them. */
    private static ServerPlayer playerAtWall(GameTestHelper helper, ItemStack flashlight) {
        for (BlockPos pos : BlockPos.betweenClosed(WALL.offset(0, -1, -2), WALL.offset(0, 2, 2))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(FEET.below(), Blocks.STONE);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(FEET));
        player.snapTo(feet.x, feet.y, feet.z, Direction.EAST.toYRot(), 0);
        player.setYHeadRot(Direction.EAST.toYRot());
        player.setNoGravity(true);
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, flashlight);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static List<BlockPos> lights(GameTestHelper helper) {
        List<BlockPos> lights = new ArrayList<>();
        helper.forEveryBlockInStructure(pos -> {
            if (helper.getBlockState(pos).getBlock() instanceof BeamLightBlock) {
                lights.add(pos.immutable());
            }
        });
        return lights;
    }

    private static void assertDark(GameTestHelper helper) {
        helper.assertTrue(lights(helper).isEmpty(), "light is left over at " + lights(helper));
    }

    static void rightClickTurnsItOnAndOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack flashlight = new ItemStack(ModItems.FLASHLIGHT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, flashlight);
        helper.assertFalse(FlashlightItem.isShining(flashlight), "a new flashlight is on");
        helper.assertValueEqual(charge(flashlight), FlashlightItem.CAPACITY, "charge of a new flashlight");
        rightClick(helper, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(FlashlightItem.isShining(flashlight), "does not turn on");
        rightClick(helper, player, InteractionHand.MAIN_HAND);
        helper.assertFalse(FlashlightItem.isShining(flashlight), "does not turn off");

        ItemStack empty = flashlight(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, empty);
        rightClick(helper, player, InteractionHand.MAIN_HAND);
        helper.assertFalse(FlashlightItem.isOn(empty), "turns on without charge");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, flashlight);
        InteractionResult result = flashlight.use(helper.getLevel(), player, InteractionHand.OFF_HAND);
        helper.assertTrue(result == InteractionResult.PASS && !FlashlightItem.isOn(flashlight), "works in the other hand");
        helper.succeed();
    }

    static void barShowsTheCharge(GameTestHelper helper) {
        Item item = ModItems.FLASHLIGHT.get();
        int full = item.getBarWidth(flashlight(FlashlightItem.CAPACITY));
        helper.assertTrue(item.isBarVisible(flashlight(FlashlightItem.CAPACITY)), "no bar");
        helper.assertValueEqual(full, 13, "width of the full bar");
        helper.assertValueInBetween(6, item.getBarWidth(flashlight(FlashlightItem.CAPACITY / 2)), 7, "width of the half bar");
        helper.assertValueEqual(item.getBarWidth(flashlight(0)), 0, "width of the empty bar");
        helper.succeed();
    }

    static void shinesOnlyWhileSelected(GameTestHelper helper) {
        ServerPlayer player = playerAtWall(helper, flashlight(100));
        BlockPos spot = helper.absolutePos(SPOT);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    assertDark(helper);
                    rightClick(helper, player, InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(3, () -> helper.assertBlockPresent(ModBlocks.BEAM_LIGHT.get(), SPOT))
                .thenWaitUntil(() -> helper.assertValueEqual(helper.getLevel().getBrightness(LightLayer.BLOCK, spot), 15, "light"))
                .thenExecute(() -> player.getInventory().setSelectedSlot(1))
                .thenExecuteAfter(3, () -> {
                    assertDark(helper);
                    helper.assertTrue(FlashlightItem.isOn(player.getInventory().getItem(0)), "was turned off");
                    player.getInventory().setSelectedSlot(0);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockPresent(ModBlocks.BEAM_LIGHT.get(), SPOT);
                    player.setYRot(Direction.WEST.toYRot());
                    player.setYHeadRot(Direction.WEST.toYRot());
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockNotPresent(ModBlocks.BEAM_LIGHT.get(), SPOT);
                    leave(helper, player);
                })
                .thenExecuteAfter(3, () -> assertDark(helper))
                .thenSucceed();
    }

    static void losesChargeWhileInUse(GameTestHelper helper) {
        ServerPlayer player = playerAtWall(helper, flashlight(3));
        ItemStack flashlight = player.getMainHandItem();
        helper.startSequence()
                .thenExecuteAfter(45, () -> {
                    helper.assertValueEqual(charge(flashlight), 3, "charge while it is off");
                    rightClick(helper, player, InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(30, () -> {
                    helper.assertValueInBetween(1, charge(flashlight), 2, "charge while it is on");
                    player.getInventory().setSelectedSlot(1);
                })
                .thenExecuteAfter(45, () -> {
                    helper.assertValueInBetween(1, charge(flashlight), 2, "charge while something else is selected");
                    player.getInventory().setSelectedSlot(0);
                })
                .thenExecuteAfter(45, () -> {
                    helper.assertValueEqual(charge(flashlight), 0, "charge at the end");
                    helper.assertFalse(FlashlightItem.isOn(flashlight), "is on without charge");
                    assertDark(helper);
                    leave(helper, player);
                })
                .thenSucceed();
    }

    /** The light may not change anything in the world for good. */
    static void lightLeavesTheWorldAsItWas(GameTestHelper helper) {
        ServerPlayer player = playerAtWall(helper, flashlight(100));
        // A basin with water, and tall grass in front of the wall
        BlockPos water = EYES.east(6);
        for (Direction side : Direction.values()) {
            if (side.getAxis() != Direction.Axis.X && side != Direction.UP) {
                helper.setBlock(water.relative(side), Blocks.GLASS);
            }
        }
        helper.setBlock(water.west(), Blocks.OAK_SIGN);
        helper.setBlock(water.east(), Blocks.OAK_SIGN);
        helper.setBlock(water, Blocks.WATER);
        helper.setBlock(SPOT, Blocks.COBWEB);
        rightClick(helper, player, InteractionHand.MAIN_HAND);
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertBlockPresent(Blocks.COBWEB, SPOT);
                    helper.assertBlockProperty(water, BeamLightBlock.WATERLOGGED, true);
                    helper.assertTrue(helper.getBlockState(water).getFluidState().isSource(), "the water is gone");
                    rightClick(helper, player, InteractionHand.MAIN_HAND);
                })
                .thenExecuteAfter(3, () -> {
                    assertDark(helper);
                    helper.assertBlockState(water, Blocks.WATER.defaultBlockState());
                    leave(helper, player);
                })
                .thenSucceed();
    }

    static void blocksCanBePlacedInTheLight(GameTestHelper helper) {
        ServerPlayer player = playerAtWall(helper, flashlight(100));
        rightClick(helper, player, InteractionHand.MAIN_HAND);
        helper.startSequence()
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockPresent(ModBlocks.BEAM_LIGHT.get(), SPOT);
                    Player builder = helper.makeMockPlayer(GameType.SURVIVAL);
                    builder.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
                    helper.placeAt(builder, builder.getMainHandItem(), WALL, Direction.WEST);
                    helper.assertBlockPresent(Blocks.DIRT, SPOT);
                })
                .thenExecuteAfter(3, () -> {
                    helper.assertBlockPresent(Blocks.DIRT, SPOT);
                    helper.assertBlockPresent(ModBlocks.BEAM_LIGHT.get(), SPOT.west());
                    leave(helper, player);
                })
                .thenExecuteAfter(3, () -> {
                    assertDark(helper);
                    helper.assertBlockPresent(Blocks.DIRT, SPOT);
                })
                .thenSucceed();
    }

    /** For example after the game was closed while a flashlight was on. */
    static void leftOverLightGoesAway(GameTestHelper helper) {
        helper.setBlock(SPOT, ModBlocks.BEAM_LIGHT.get());
        BlockPos noTick = SPOT.west(3);
        helper.setBlock(noTick, ModBlocks.BEAM_LIGHT.get());
        helper.randomTick(noTick);
        helper.assertBlockPresent(Blocks.AIR, noTick);
        helper.runAfterDelay(25, () -> {
            assertDark(helper);
            helper.succeed();
        });
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack none = ItemStack.EMPTY;
        CraftingInput input = CraftingInput.of(3, 3, List.of(none, new ItemStack(Items.GLASS), none,
                iron, new ItemStack(Items.GLOWSTONE_DUST), iron, none, new ItemStack(Items.REDSTONE), none));
        FloorLampTests.assertRecipe(helper, input, ModItems.FLASHLIGHT.get());
        helper.succeed();
    }

    static void lightCannotBeObtained(GameTestHelper helper) {
        Block light = ModBlocks.BEAM_LIGHT.get();
        helper.assertTrue(light.asItem() == Items.AIR, "has an item");
        helper.assertTrue(light.getLootTable().isEmpty(), "has loot");
        helper.succeed();
    }
}
