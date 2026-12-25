package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.handbook.Handbook;
import io.github.michaeljbigelow.electricitypower.handbook.HandbookGift;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** The content of the handbook. How it looks is only tested by reading it. */
final class HandbookTests {
    private HandbookTests() {
    }

    /** Fails for a new block or item until somebody writes about it. */
    static void coversEveryItem(GameTestHelper helper) {
        Set<Item> covered = new HashSet<>();
        topics().forEach(topic -> topic.stacks().forEach(stack -> covered.add(stack.getItem())));
        ModItems.ITEMS.getEntries().forEach(item -> helper.assertTrue(
                item.get() == ModItems.HANDBOOK.get() || covered.contains(item.get()), item.getId() + " is not in the handbook"));
        helper.succeed();
    }

    /** The handbook says that the recipe book shows how to make everything. */
    static void everythingHasARecipe(GameTestHelper helper) {
        Set<Item> withoutRecipe = Set.of(ModItems.CREATIVE_POWER_SOURCE.get().asItem(), ModItems.ZOMBIE_JERKY.get());
        ModItems.ITEMS.getEntries().forEach(item -> helper.assertTrue(withoutRecipe.contains(item.get())
                || helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, item.getId())).isPresent(),
                item.getId() + " has no recipe"));
        helper.succeed();
    }

    static void hasAllTexts(GameTestHelper helper) {
        Language language = Language.getInstance();
        Stream.of(Handbook.INTRO_KEY, Handbook.CONTENTS_KEY, Handbook.ANY_NUMBER_KEY, Handbook.NO_LIMITS_KEY)
                .forEach(key -> helper.assertTrue(language.has(key), "No text for " + key));
        Handbook.CHAPTERS.forEach(chapter ->
                helper.assertTrue(language.has(chapter.titleKey()), "No text for " + chapter.titleKey()));
        topics().forEach(topic -> {
            helper.assertTrue(language.has(topic.textKey()), "No text for " + topic.textKey());
            helper.assertTrue(topic.ownTitle() == language.has(topic.titleKey()), "Wrong title for " + topic.id());
            String text = topic.text(PowerSettings.defaults()).getString();
            helper.assertFalse(text.contains("%s") || text.contains("%%"), "The numbers are missing in " + topic.id());
        });
        helper.succeed();
    }

    static void usesTheSettings(GameTestHelper helper) {
        PowerSettings settings = PowerSettings.defaults();
        assertText(helper, "booster", settings.withMaxRange(7), "crosses 7 wires");
        assertText(helper, "booster", settings.withMaxRange(0), "crosses any number of wires");
        assertText(helper, "watts", settings.withoutLimits(), "limits are turned off");
        assertText(helper, "small_wind_turbine", settings, 2 * settings.smallWindTurbineSupply() + " W during");
        assertText(helper, "large_wind_turbine", settings, 2 * settings.largeWindTurbineSupply() + " W during");
        assertText(helper, "portable_reactor", settings, "Supplies 1000 W");
        assertText(helper, "portable_reactor", settings, "within 3 blocks");
        assertText(helper, "hazmat_suit", settings, "within 4 blocks of the reactor. It lasts 10 minutes");
        assertText(helper, "dimmer_switch", settings, "at 0%.");
        helper.assertFalse(text("watts", settings).contains("limits are turned off"), "Power limits are on");
        helper.succeed();
    }

    /** The screen only exists on a client. A server must not try to load it. */
    static void canBeUsedOnAServer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack book = new ItemStack(ModItems.HANDBOOK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        helper.assertTrue(book.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(),
                "The book can be used");
        helper.assertTrue(player.getMainHandItem().is(ModItems.HANDBOOK.get()), "The player keeps the book");
        helper.succeed();
    }

    static void hasRecipe(GameTestHelper helper) {
        FloorLampTests.assertRecipe(helper, CraftingInput.of(2, 1, List.of(new ItemStack(Items.BOOK),
                new ItemStack(Items.COPPER_INGOT))), ModItems.HANDBOOK.get());
        helper.succeed();
    }

    static void isGivenOnTheFirstJoin(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        int books = books(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(books == 1, "A new player has " + books + " handbooks");
        helper.succeed();
    }

    static void isGivenOnlyOnce(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        HandbookGift.giveOnce(player);
        helper.assertTrue(books(player) == 1, "The first time, there is a book");
        player.getInventory().clearContent();
        HandbookGift.giveOnce(player);
        helper.assertTrue(books(player) == 0, "The second time, there is none");

        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        player.saveWithoutId(saved);
        Player loaded = helper.makeMockServerPlayer(GameType.SURVIVAL);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
        HandbookGift.giveOnce(loaded);
        helper.assertTrue(books(loaded) == 0, "There is none after leaving and coming back");

        ServerPlayer respawned = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        respawned.restoreFrom((ServerPlayer) player, false);
        HandbookGift.giveOnce(respawned);
        helper.assertTrue(books(respawned) == 0, "There is none after dying");
        helper.succeed();
    }

    static void dropsIfTheInventoryIsFull(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos pos = new BlockPos(8, 2, 8);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        }
        HandbookGift.giveOnce(player);
        helper.assertTrue(books(player) == 0, "There is no room for the book");
        helper.assertItemEntityPresent(ModItems.HANDBOOK.get(), pos, 3.0);
        helper.succeed();
    }

    private static int books(Player player) {
        return player.getInventory().countItem(ModItems.HANDBOOK.get());
    }

    private static Stream<Handbook.Topic> topics() {
        return Handbook.CHAPTERS.stream().flatMap(chapter -> chapter.topics().stream());
    }

    private static String text(String id, PowerSettings settings) {
        return topics().filter(topic -> topic.id().equals(id)).findFirst().orElseThrow().text(settings).getString();
    }

    private static void assertText(GameTestHelper helper, String id, PowerSettings settings, String expected) {
        helper.assertTrue(text(id, settings).contains(expected), "Expected \"" + expected + "\" in " + text(id, settings));
    }
}
