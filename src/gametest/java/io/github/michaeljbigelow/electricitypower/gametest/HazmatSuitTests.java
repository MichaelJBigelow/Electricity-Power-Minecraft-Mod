package io.github.michaeljbigelow.electricitypower.gametest;

import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.REACTOR;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.TWO_HITS;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.assertLost;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.join;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.leave;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.place;
import static io.github.michaeljbigelow.electricitypower.gametest.PortableReactorTests.stand;

import io.github.michaeljbigelow.electricitypower.block.PortableReactorBlock;
import io.github.michaeljbigelow.electricitypower.item.HazmatSuit;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** The hazmat suit at a Portable Reactor. */
final class HazmatSuitTests {
    private static final List<EquipmentSlot> SLOTS =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private HazmatSuitTests() {
    }

    /** A player who wears the first parts of the suit, from the top to the bottom. */
    private static ServerPlayer dressed(GameTestHelper helper, GameType mode, int parts, double gap) {
        ServerPlayer player = join(helper, mode);
        stand(helper, player, gap);
        SLOTS.subList(0, parts).forEach(slot ->
                player.setItemSlot(slot, new ItemStack(ModItems.HAZMAT_SUIT.get(slot).get())));
        return player;
    }

    /** Checks how much every part of the suit that the player wears is worn out. */
    private static void assertWornOut(GameTestHelper helper, ServerPlayer player, int parts, int expected, String who) {
        SLOTS.subList(0, parts).forEach(slot -> {
            ItemStack stack = player.getItemBySlot(slot);
            helper.assertTrue(stack.is(ModItems.HAZMAT_SUIT.get(slot).get()), who + " still wears the part for " + slot);
            helper.assertValueEqual(stack.getDamageValue(), expected, "wear of the part for " + slot + " of " + who);
        });
    }

    static void wholeSuitProtects(GameTestHelper helper) {
        place(helper, REACTOR, true);
        ServerPlayer player = dressed(helper, GameType.SURVIVAL, 4, 1);
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, player, 0, "a player in a suit");
                    helper.assertTrue(player.getLastDamageSource() == null, "The player does not even flash red");
                    assertWornOut(helper, player, 4, 2, "a player in a suit");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    /** Every missing part lets a quarter of the damage through. */
    static void partOfTheSuitProtectsPartly(GameTestHelper helper) {
        place(helper, REACTOR, true);
        List<ServerPlayer> players = List.of(dressed(helper, GameType.SURVIVAL, 0, 1), dressed(helper, GameType.SURVIVAL, 1, 1),
                dressed(helper, GameType.SURVIVAL, 2, 1), dressed(helper, GameType.SURVIVAL, 3, 1));
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    for (int parts = 0; parts < players.size(); parts++) {
                        ServerPlayer player = players.get(parts);
                        assertLost(helper, player, 6 * (4 - parts) / 4F, "a player with " + parts + " parts");
                        assertWornOut(helper, player, parts, 2, "a player with " + parts + " parts");
                    }
                    leave(helper, players.toArray(ServerPlayer[]::new));
                })
                .thenSucceed();
    }

    /** The suit wears out in a slightly larger area than the one where the radiation hurts. */
    static void wearsOutWithin4Blocks(GameTestHelper helper) {
        place(helper, REACTOR, true);
        ServerPlayer near = dressed(helper, GameType.SURVIVAL, 3, PortableReactorBlock.SUIT_RANGE - 0.1);
        ServerPlayer far = dressed(helper, GameType.SURVIVAL, 4, PortableReactorBlock.SUIT_RANGE + 0.1);
        ServerPlayer creative = dressed(helper, GameType.CREATIVE, 4, 1);
        ServerPlayer spectator = dressed(helper, GameType.SPECTATOR, 4, 1);
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, near, 0, "a player more than 3 blocks away");
                    assertWornOut(helper, near, 3, 2, "a player less than 4 blocks away");
                    assertWornOut(helper, far, 4, 0, "a player more than 4 blocks away");
                    assertWornOut(helper, creative, 4, 0, "a player in creative mode");
                    assertWornOut(helper, spectator, 4, 0, "a spectator");
                    leave(helper, near, far, creative, spectator);
                })
                .thenSucceed();
    }

    static void doesNotWearOutWhileTheReactorIsOff(GameTestHelper helper) {
        place(helper, REACTOR, false);
        ServerPlayer player = dressed(helper, GameType.SURVIVAL, 4, 1);
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertWornOut(helper, player, 4, 0, "a player at a reactor that is off");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    static void twoReactorsWearItOutLikeOne(GameTestHelper helper) {
        place(helper, REACTOR, true);
        place(helper, REACTOR.above(), true);
        ServerPlayer player = dressed(helper, GameType.SURVIVAL, 3, 1);
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    assertLost(helper, player, 1.5F, "a player with three parts at two reactors");
                    assertWornOut(helper, player, 3, 2, "a player at two reactors");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    /** The jacket has one second left. It still helps during that second, and is gone for the next one. */
    static void breaks(GameTestHelper helper) {
        place(helper, REACTOR, true);
        ServerPlayer player = dressed(helper, GameType.SURVIVAL, 4, 1);
        player.getItemBySlot(EquipmentSlot.CHEST).setDamageValue(HazmatSuit.DURABILITY - 1);
        helper.startSequence()
                .thenExecuteAfter(TWO_HITS, () -> {
                    helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "The jacket is broken");
                    assertLost(helper, player, 0.75F, "a player whose jacket broke");
                    leave(helper, player);
                })
                .thenSucceed();
    }

    /** It lasts ten minutes, can be enchanted and is repaired with slimeballs. */
    static void isArmor(GameTestHelper helper) {
        var unbreaking = helper.getLevel().registryAccess().getOrThrow(Enchantments.UNBREAKING);
        ModItems.HAZMAT_SUIT.forEach((slot, part) -> {
            ItemStack stack = new ItemStack(part.get());
            helper.assertValueEqual(stack.getMaxDamage(), 600, "durability of " + stack);
            helper.assertTrue(stack.isEnchantable() && unbreaking.value().canEnchant(stack), stack + " can be enchanted");
            helper.assertTrue(stack.isValidRepairItem(new ItemStack(Items.SLIME_BALL)), stack + " can be repaired");
        });
        helper.succeed();
    }

    static void hasRecipes(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack dye = new ItemStack(Items.DYE.pick(DyeColor.YELLOW));
        ItemStack slime = new ItemStack(Items.SLIME_BALL);
        Map<EquipmentSlot, Item> leather = Map.of(EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE,
                EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, EquipmentSlot.FEET, Items.LEATHER_BOOTS);
        leather.forEach((slot, item) -> FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 2,
                List.of(iron, dye, iron, slime, new ItemStack(item), slime)), ModItems.HAZMAT_SUIT.get(slot).get()));
        FloorLampTests.assertRecipe(helper, CraftingInput.of(3, 3, List.of(iron, dye, iron, slime,
                new ItemStack(Items.LEATHER_HELMET), slime, ItemStack.EMPTY, new ItemStack(Items.GLASS), ItemStack.EMPTY)),
                ModItems.HAZMAT_HOOD.get());
        helper.succeed();
    }
}
