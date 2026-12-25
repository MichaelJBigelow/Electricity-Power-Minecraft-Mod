package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.registry.ModAttachments;
import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Armor against the radiation of a Portable Reactor. Each of its four parts takes the same share, and wears out as it does. */
public final class HazmatSuit {
    /** How it looks on a player. */
    public static final ResourceKey<EquipmentAsset> ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, ElectricityPower.id("hazmat"));

    /** How many seconds a part lasts at a reactor. The same for all of them, so that no part fails long before the others. */
    public static final int DURABILITY = 600;

    /** Against everything else, the suit is as good as leather armor. The durability in here is not used. */
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(1, ArmorMaterials.LEATHER.defense(),
            ArmorMaterials.LEATHER.enchantmentValue(), SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0, ModItemTags.REPAIRS_HAZMAT_SUIT,
            ASSET);

    private HazmatSuit() {
    }

    public static Item.Properties part(ArmorType type) {
        return new Item.Properties().humanoidArmor(MATERIAL, type).durability(DURABILITY);
    }

    /** How much of the radiation gets through: nothing (0) with the whole suit, and everything (1) without any of it. */
    public static float exposure(Player player) {
        return 1 - (float) wornParts(player).size() / ModItems.HAZMAT_SUIT.size();
    }

    /** Uses up a second of every part. If several reactors do this in the same tick, it counts once. */
    public static void wearOut(Player player) {
        long now = player.level().getGameTime();
        if (player.getData(ModAttachments.LAST_IRRADIATED) == now) {
            return;
        }
        player.setData(ModAttachments.LAST_IRRADIATED, now);
        wornParts(player).forEach(slot -> player.getItemBySlot(slot).hurtAndBreak(1, player, slot));
    }

    private static List<EquipmentSlot> wornParts(Player player) {
        return ModItems.HAZMAT_SUIT.entrySet().stream()
                .filter(part -> player.getItemBySlot(part.getKey()).is(part.getValue().get()))
                .map(part -> part.getKey()).toList();
    }
}
