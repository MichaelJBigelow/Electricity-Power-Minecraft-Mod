package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.WrenchItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every item the mod adds, including the items that place its blocks. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ElectricityPower.MOD_ID);

    public static final DeferredItem<BlockItem> WIRE = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE);
    public static final DeferredItem<BlockItem> WIRE_CORNER = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE_CORNER);
    public static final DeferredItem<BlockItem> WIRE_JUNCTION = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE_JUNCTION);
    public static final DeferredItem<BlockItem> SWITCH = ITEMS.registerSimpleBlockItem(ModBlocks.SWITCH);
    public static final DeferredItem<BlockItem> BOOSTER = ITEMS.registerSimpleBlockItem(ModBlocks.BOOSTER);
    public static final DeferredItem<BlockItem> NOT_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.NOT_GATE);
    public static final DeferredItem<BlockItem> AND_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.AND_GATE);
    public static final DeferredItem<BlockItem> OR_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.OR_GATE);
    public static final DeferredItem<BlockItem> COAL_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.COAL_GENERATOR);
    public static final DeferredItem<BlockItem> OUTLET = ITEMS.registerSimpleBlockItem(ModBlocks.OUTLET);
    public static final DeferredItem<BlockItem> LAMP = ITEMS.registerSimpleBlockItem(ModBlocks.LAMP);
    public static final DeferredItem<WrenchItem> WRENCH =
            ITEMS.registerItem("wrench", WrenchItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> CREATIVE_POWER_SOURCE =
            ITEMS.registerSimpleBlockItem(ModBlocks.CREATIVE_POWER_SOURCE);

    private ModItems() {
    }
}
