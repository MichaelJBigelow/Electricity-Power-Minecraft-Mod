package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.LampBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PortableReactorBlock;
import io.github.michaeljbigelow.electricitypower.power.core.Circuit;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDamageTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Portable Reactor: its switch, its power and its radiation. */
final class PortableReactorTests {
    private static final int SETTLE = NetworkTests.SETTLE;
    static final BlockPos REACTOR = new BlockPos(5, 3, 8);
    static final int TWO_HITS = 2 * PortableReactorBlock.TICKS_BETWEEN_DAMAGE;

    private PortableReactorTests() {
    }

    static void place(GameTestHelper helper, BlockPos pos, boolean on) {
        helper.setBlock(pos, ModBlocks.PORTABLE_REACTOR.get().defaultBlockState()
                .setValue(PortableReactorBlock.FACING, Direction.NORTH).setValue(PortableReactorBlock.LIT, on));
    }

    /** A player whose client has loaded the world. Before that, nothing hurts. */
    static ServerPlayer join(GameTestHelper helper, GameType mode) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(mode);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }

    /** Puts a player to the east of the reactor. The gap is the number of blocks between the two. */
    static void stand(GameTestHelper helper, ServerPlayer player, double gap) {
        BlockPos pos = helper.absolutePos(REACTOR);
        Direction east = helper.getTestRotation().rotate(Direction.EAST);
        player.setPos(Vec3.atBottomCenterOf(pos).relative(east, 0.5 + gap + player.getBbWidth() / 2));
    }

    static void leave(GameTestHelper helper, ServerPlayer... players) {
        for (ServerPlayer player : players) {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    static void assertLost(GameTestHelper helper, ServerPlayer player, float expected, String who) {
        helper.assertValueEqual(player.getMaxHealth() - player.getHealth(), expected, "health that was lost by " + who);
    }

    /** With empty hands and with most items. A wire is placed instead, and so is any block while sneaking. */
    static void rightClickTurnsItOnAndOff(GameTestHelper helper) {
        place(helper, REACTOR, false);
        ServerPlayer player = join(helper, GameType.SURVIVAL);
        stand(helper, player, 1);
        boolean on = false;
        for (ItemStack stack : List.of(ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.STONE), new ItemStack(Items.IRON_SWORD))) {
            click(helper, player, stack);
            on = !on;
            helper.assertBlockProperty(REACTOR, PortableReactorBlock.LIT, on);
            helper.assertBlockPresent(Blocks.AIR, REACTOR.above());
        }
        click(helper, player, new ItemStack(ModItems.WIRE.get()));
        helper.assertBlockProperty(REACTOR, PortableReactorBlock.LIT, on);
        helper.assertBlockPresent(ModBlocks.WIRE.get(), REACTOR.above());

        helper.setBlock(REACTOR.above(), Blocks.AIR);
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(Items.STONE));
        helper.assertBlockProperty(REACTOR, PortableReactorBlock.LIT, on);
        helper.assertBlockPresent(Blocks.STONE, REACTOR.above());
        leave(helper, player);
        helper.succeed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        BlockPos pos = helper.absolutePos(REACTOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false));
    }

    static void powersAllSidesButTheFront(GameTestHelper helper) {
        place(helper, REACTOR, false);
        for (Direction side : Direction.values()) {
            NetworkTests.wire(helper, REACTOR.relative(side), side);
        }
        var sequence = helper.startSequence();
        for (boolean on : new boolean[] {false, true, false}) {
            sequence.thenExecute(() -> place(helper, REACTOR, on)).thenExecuteAfter(SETTLE, () -> {
                for (Direction side : Direction.values()) {
                    NetworkTests.assertEnergized(helper, REACTOR.relative(side), on && side != Direction.NORTH);
                }
            });
        }
        sequence.thenSucceed();
    }

    /** Ten times as much as a Coal Generator. */
    static void supplies1000Watts(GameTestHelper helper) {
        BlockPos outlet = REACTOR.above();
        place(helper, REACTOR, true);
        helper.setBlock(outlet, ModBlocks.OUTLET.get().defaultBlockState().setValue(OutletBlock.FACING, Direction.SOUTH));
        helper.setBlock(outlet.south(), ModBlocks.LAMP.get());
        helper.runAfterDelay(SETTLE, () -> {
            helper.assertValueEqual(NetworkTests.network(helper).circuit(helper.absolutePos(outlet)),
                    new Circuit(1000, 10, true), "circuit");
            helper.assertBlockProperty(outlet.south(), LampBlock.LIT, true);
            helper.succeed();
        });
    }

    /** One and a half hearts per second, only near the reactor and only while it runs. */
    static void hurtsPlayersNearby(GameTestHelper helper) {
        place(helper, REACTOR, false);
        ServerPlayer near = join(helper, GameType.SURVIVAL);
        ServerPlayer far = join(helper, GameType.SURVIVAL);
        ServerPlayer creative = join(helper, GameType.CREATIVE);
        stand(helper, near, PortableReactorBlock.RADIATION_RANGE - 0.1);
        stand(helper, far, PortableReactorBlock.RADIATION_RANGE + 0.1);
        stand(helper, creative, 0.5);
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, REACTOR.above());
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, near, 0, "a player at a reactor that is off");
                    place(helper, REACTOR, true);
                })
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, near, 6, "a player who is near");
                    assertLost(helper, far, 0, "a player who is far away");
                    assertLost(helper, creative, 0, "a player in creative mode");
                    helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health of a cow");
                    helper.assertTrue(near.getLastDamageSource().is(ModDamageTypes.RADIATION), "It was the radiation");
                    place(helper, REACTOR, false);
                })
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, near, 6, "a player at a reactor that was turned off");
                    leave(helper, near, far, creative);
                })
                .thenSucceed();
    }

    static void twoReactorsHurtLikeOne(GameTestHelper helper) {
        place(helper, REACTOR, true);
        ServerPlayer player = join(helper, GameType.SURVIVAL);
        stand(helper, player, 1);
        helper.startSequence()
                .thenExecuteAfter(7, () -> {
                    place(helper, REACTOR.above(), true);
                    player.setHealth(player.getMaxHealth());
                })
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, player, 6, "a player at two reactors");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    static void armorDoesNotHelp(GameTestHelper helper) {
        place(helper, REACTOR, true);
        ServerPlayer player = join(helper, GameType.SURVIVAL);
        stand(helper, player, 1);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        ItemStack chestplate = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chestplate.enchant(helper.getLevel().registryAccess().getOrThrow(Enchantments.PROTECTION), 4);
        player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, player, 6, "a player with armor");
                    helper.assertValueEqual(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue(), 0, "damage of the armor");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    static void hasDeathMessages(GameTestHelper helper) {
        for (String suffix : List.of("", ".player")) {
            String key = "death.attack." + ModDamageTypes.messageId() + suffix;
            helper.assertTrue(Language.getInstance().has(key), "No text for " + key);
        }
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_BLOCK);
        ItemStack redstone = new ItemStack(Items.REDSTONE_BLOCK);
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, new ItemStack(Items.GLOWSTONE), iron,
                redstone, new ItemStack(Items.DIAMOND), redstone, iron, new ItemStack(ModItems.WIRE.get()), iron)),
                ModBlocks.PORTABLE_REACTOR.get());
        helper.succeed();
    }

    static void dropsItself(GameTestHelper helper) {
        place(helper, REACTOR, true);
        Block reactor = ModBlocks.PORTABLE_REACTOR.get();
        helper.getLevel().destroyBlock(helper.absolutePos(REACTOR), true);
        helper.assertItemEntityCountIs(reactor.asItem(), REACTOR, 3, 1);
        helper.succeed();
    }
}
