package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.menu.CoalGeneratorMenu;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class CoalGeneratorTests {
    private static final BlockPos GENERATOR = new BlockPos(8, 4, 8);

    private CoalGeneratorTests() {
    }

    /** Places a generator with its front to the north. */
    private static CoalGeneratorBlockEntity place(GameTestHelper helper) {
        helper.setBlock(GENERATOR, ModBlocks.COAL_GENERATOR.get().defaultBlockState()
                .setValue(CoalGeneratorBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(GENERATOR, CoalGeneratorBlockEntity.class);
    }

    /** Right-clicks the generator with a stack in survival mode and returns what is left in the hand. */
    private static ItemStack rightClickWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.useBlock(GENERATOR, player);
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    /** Ticks the generator without waiting for the game, and returns for how many ticks it stayed lit. */
    private static int ticksUntilUnlit(GameTestHelper helper, CoalGeneratorBlockEntity generator) {
        generator.tick(helper.getLevel());
        int ticks = 0;
        while (helper.getBlockState(GENERATOR).getValue(CoalGeneratorBlock.LIT)) {
            generator.tick(helper.getLevel());
            ticks++;
        }
        return ticks;
    }

    static void powersAllSidesButTheFront(GameTestHelper helper) {
        place(helper);
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, GENERATOR.relative(side), side);
        }
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    helper.assertBlockProperty(GENERATOR, CoalGeneratorBlock.LIT, false);
                    helper.assertValueEqual(ModBlocks.COAL_GENERATOR.get().describeNode(helper.getBlockState(GENERATOR)),
                            NodeDescriptor.idleEmitter(Faces.allExcept(Direction.NORTH)), "node of an unlit generator");
                    for (Direction side : Direction.values()) {
                        NetworkTests.assertEnergized(helper, GENERATOR.relative(side), false);
                    }
                    helper.assertTrue(rightClickWith(helper, new ItemStack(Items.COAL)).isEmpty(), "the coal was not taken");
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    helper.assertBlockProperty(GENERATOR, CoalGeneratorBlock.LIT, true);
                    for (Direction side : Direction.values()) {
                        NetworkTests.assertEnergized(helper, GENERATOR.relative(side), side != Direction.NORTH);
                    }
                })
                .thenSucceed();
    }

    static void burnsAsLongAsInAFurnace(GameTestHelper helper) {
        assertBurnTicks(helper, Items.COAL, 1600);
        assertBurnTicks(helper, Items.CHARCOAL, 1600);
        assertBurnTicks(helper, Items.COAL_BLOCK, 16000);
        helper.succeed();
    }

    private static void assertBurnTicks(GameTestHelper helper, Item item, int expected) {
        CoalGeneratorBlockEntity generator = place(helper);
        rightClickWith(helper, new ItemStack(item));
        helper.assertValueEqual(ticksUntilUnlit(helper, generator), expected, "burn ticks of " + item);
        helper.assertValueEqual(ticksInFurnace(helper, item), expected, "burn ticks in a furnace of " + item);
    }

    private static int ticksInFurnace(GameTestHelper helper, Item item) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(item));
        int ticks = -1;
        do {
            AbstractFurnaceBlockEntity.serverTick(level, helper.absolutePos(pos), helper.getBlockState(pos), furnace);
            ticks++;
        } while (helper.getBlockState(pos).getValue(FurnaceBlock.LIT));
        return ticks;
    }

    static void burnsTwoPiecesWithoutAGap(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        rightClickWith(helper, new ItemStack(Items.COAL, 2));
        helper.assertValueEqual(ticksUntilUnlit(helper, generator), 3200, "burn ticks of two coal");
        helper.assertTrue(generator.getFuel().isEmpty(), "both pieces should be used up");
        helper.succeed();
    }

    static void acceptsOnlyItsFuels(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        // Planks, sticks and lava burn in a furnace, dirt does not.
        for (Item item : List.of(Items.OAK_PLANKS, Items.STICK, Items.LAVA_BUCKET, Items.DIRT)) {
            helper.assertValueEqual(rightClickWith(helper, new ItemStack(item)).getCount(), 1, "left in the hand of " + item);
            helper.assertTrue(generator.getFuel().isEmpty(), item + " was accepted");
        }
        helper.assertBlockPresent(Blocks.AIR, GENERATOR.north());

        helper.assertTrue(rightClickWith(helper, new ItemStack(Items.COAL, 60)).isEmpty(), "60 coal should fit");
        helper.assertValueEqual(rightClickWith(helper, new ItemStack(Items.CHARCOAL, 2)).getCount(), 2, "charcoal on top of coal");
        helper.assertValueEqual(rightClickWith(helper, new ItemStack(Items.COAL, 10)).getCount(), 6, "coal that did not fit");
        helper.assertValueEqual(generator.getFuel().getCount(), 64, "stored coal");
        helper.succeed();
    }

    static void wiresGoDeadWhenTheFuelRunsOut(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        NetworkTests.row(helper, GENERATOR, Direction.EAST, 3);
        rightClickWith(helper, new ItemStack(Items.COAL));
        helper.startSequence()
                .thenExecuteAfter(NetworkTests.SETTLE, () -> {
                    NetworkTests.assertRow(helper, GENERATOR, Direction.EAST, 0, 3, true);
                    ticksUntilUnlit(helper, generator);
                })
                .thenExecuteAfter(NetworkTests.SETTLE, () -> NetworkTests.assertRow(helper, GENERATOR, Direction.EAST, 0, 3, false))
                .thenSucceed();
    }

    private static void assertDialog(GameTestHelper helper, CoalGeneratorMenu menu, int seconds, int output, String when) {
        helper.assertValueEqual(menu.secondsLeft(), seconds, "seconds left " + when);
        helper.assertTrue(menu.isBurning() == seconds > 0, "burning " + when);
        helper.assertValueEqual(menu.output(), output, "output " + when);
    }

    /** Moves fuel in and out with shift-clicks and checks the numbers that the dialog shows. */
    static void dialogHoldsFuel(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        CoalGeneratorMenu menu = (CoalGeneratorMenu) generator.createMenu(1, player.getInventory(), player);
        int hotbar = menu.slots.size() - 9;
        assertDialog(helper, menu, 0, 0, "without fuel");

        player.getInventory().setItem(0, new ItemStack(Items.STICK));
        menu.quickMoveStack(player, hotbar);
        helper.assertTrue(generator.getFuel().isEmpty(), "the stick was taken");
        player.getInventory().setItem(0, new ItemStack(Items.COAL, 5));
        menu.quickMoveStack(player, hotbar);
        helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "the coal was not taken");
        helper.assertValueEqual(generator.getFuel().getCount(), 5, "stored coal");

        generator.tick(helper.getLevel());
        assertDialog(helper, menu, 80, 100, "at the start");
        helper.assertValueEqual(menu.fuelLeft(), 1F, "fuel left at the start");
        for (int i = 0; i < 400; i++) {
            generator.tick(helper.getLevel());
        }
        assertDialog(helper, menu, 60, 100, "after 20 seconds");
        helper.assertValueEqual(menu.fuelLeft(), 0.75F, "fuel left after 20 seconds");

        // The piece that is burning stays in the generator.
        menu.quickMoveStack(player, 0);
        helper.assertTrue(generator.getFuel().isEmpty(), "the coal is still in the generator");
        helper.assertValueEqual(player.getInventory().countItem(Items.COAL), 4, "coal that was taken out");
        helper.assertValueEqual(ticksUntilUnlit(helper, generator), 1199, "ticks that the last piece still burns");
        assertDialog(helper, menu, 0, 0, "after the fire went out");
        helper.succeed();
    }

    /** The output can be bigger than the numbers that the game sends to a dialog. */
    static void dialogShowsABigOutput(GameTestHelper helper) {
        CoalGeneratorMenu menu = new CoalGeneratorMenu(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory());
        int output = 1_000_000;
        menu.setData(CoalGeneratorBlockEntity.DATA_OUTPUT_LOW, output & (1 << CoalGeneratorBlockEntity.OUTPUT_LOW_BITS) - 1);
        menu.setData(CoalGeneratorBlockEntity.DATA_OUTPUT_HIGH, output >> CoalGeneratorBlockEntity.OUTPUT_LOW_BITS);
        helper.assertValueEqual(menu.output(), output, "output");
        helper.succeed();
    }

    /** Coal in the hand goes in directly. Every other click opens the dialog, also with coal that does not fit. */
    static void rightClickOpensTheDialog(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(GENERATOR);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(Vec3.atCenterOf(pos.above()));
            for (ItemStack stack : List.of(new ItemStack(Items.COAL, 64), ItemStack.EMPTY, new ItemStack(Items.COAL, 3))) {
                boolean opens = !generator.getFuel().isEmpty();
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
                helper.assertTrue(player.containerMenu instanceof CoalGeneratorMenu == opens, "wrong dialog after a click with " + stack);
                helper.assertTrue(!opens || player.containerMenu.stillValid(player), "the dialog closes again");
                player.closeContainer();
            }
            helper.assertValueEqual(generator.getFuel().getCount(), 64, "stored coal");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    static void dropsItselfAndItsFuel(GameTestHelper helper) {
        place(helper);
        rightClickWith(helper, new ItemStack(Items.COAL, 5));
        helper.runAfterDelay(5, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(GENERATOR), true);
            helper.assertItemEntityCountIs(ModBlocks.COAL_GENERATOR.get().asItem(), GENERATOR, 3, 1);
            helper.assertItemEntityCountIs(Items.COAL, GENERATOR, 3, 4);
            helper.succeed();
        });
    }

    static void keepsItsFuelWhenSaved(GameTestHelper helper) {
        CoalGeneratorBlockEntity generator = place(helper);
        rightClickWith(helper, new ItemStack(Items.CHARCOAL, 7));
        for (int i = 0; i < 100; i++) {
            generator.tick(helper.getLevel());
        }
        CompoundTag tag = generator.saveWithFullMetadata(helper.getLevel().registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(GENERATOR), helper.getBlockState(GENERATOR), tag,
                helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof CoalGeneratorBlockEntity, "could not be loaded");
        CoalGeneratorBlockEntity copy = (CoalGeneratorBlockEntity) loaded;
        helper.assertTrue(copy.getFuel().is(Items.CHARCOAL), "the fuel changed");
        helper.assertValueEqual(copy.getFuel().getCount(), 6, "stored charcoal");
        helper.assertValueEqual(copy.getBurnTicksRemaining(), 1600 - 99, "remaining ticks");
        helper.succeed();
    }
}
