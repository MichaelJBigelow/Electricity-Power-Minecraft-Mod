package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.item.ConfigToolItem;
import io.github.michaeljbigelow.electricitypower.item.FlashlightItem;
import io.github.michaeljbigelow.electricitypower.item.HandbookItem;
import io.github.michaeljbigelow.electricitypower.item.HazmatSuit;
import io.github.michaeljbigelow.electricitypower.item.NavigationTabletItem;
import io.github.michaeljbigelow.electricitypower.item.PaintbrushItem;
import io.github.michaeljbigelow.electricitypower.item.RobotItem;
import io.github.michaeljbigelow.electricitypower.item.VhsTapeItem;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.github.michaeljbigelow.electricitypower.item.WrenchItem;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every item the mod adds, including the items that place its blocks. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ElectricityPower.MOD_ID);

    public static final DeferredItem<HandbookItem> HANDBOOK =
            ITEMS.registerItem("handbook", HandbookItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> WIRE = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE);
    public static final DeferredItem<BlockItem> WIRE_CORNER = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE_CORNER);
    public static final DeferredItem<BlockItem> WIRE_JUNCTION = ITEMS.registerSimpleBlockItem(ModBlocks.WIRE_JUNCTION);
    public static final DeferredItem<BlockItem> SWITCH = ITEMS.registerSimpleBlockItem(ModBlocks.SWITCH);
    public static final DeferredItem<BlockItem> DIMMER_SWITCH = ITEMS.registerSimpleBlockItem(ModBlocks.DIMMER_SWITCH);
    public static final DeferredItem<BlockItem> AUTOMATIC_TIMER = ITEMS.registerSimpleBlockItem(ModBlocks.AUTOMATIC_TIMER);
    public static final DeferredItem<BlockItem> DAYLIGHT_SENSOR = ITEMS.registerSimpleBlockItem(ModBlocks.DAYLIGHT_SENSOR);
    public static final DeferredItem<BlockItem> MOTION_SENSOR = ITEMS.registerSimpleBlockItem(ModBlocks.MOTION_SENSOR);
    public static final DeferredItem<BlockItem> BOOSTER = ITEMS.registerSimpleBlockItem(ModBlocks.BOOSTER);
    public static final DeferredItem<BlockItem> POWER_METER = ITEMS.registerSimpleBlockItem(ModBlocks.POWER_METER);
    public static final DeferredItem<BlockItem> NOT_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.NOT_GATE);
    public static final DeferredItem<BlockItem> AND_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.AND_GATE);
    public static final DeferredItem<BlockItem> OR_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.OR_GATE);
    public static final DeferredItem<BlockItem> REDSTONE_CONVERTER = ITEMS.registerSimpleBlockItem(ModBlocks.REDSTONE_CONVERTER);
    public static final DeferredItem<BlockItem> REDSTONE_RELAY = ITEMS.registerSimpleBlockItem(ModBlocks.REDSTONE_RELAY);
    public static final DeferredItem<BlockItem> COAL_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.COAL_GENERATOR);
    public static final DeferredItem<BlockItem> PORTABLE_REACTOR = ITEMS.registerSimpleBlockItem(ModBlocks.PORTABLE_REACTOR);
    public static final DeferredItem<Item> HAZMAT_HOOD =
            ITEMS.registerSimpleItem("hazmat_hood", () -> HazmatSuit.part(ArmorType.HELMET));
    public static final DeferredItem<Item> HAZMAT_JACKET =
            ITEMS.registerSimpleItem("hazmat_jacket", () -> HazmatSuit.part(ArmorType.CHESTPLATE));
    public static final DeferredItem<Item> HAZMAT_PANTS =
            ITEMS.registerSimpleItem("hazmat_pants", () -> HazmatSuit.part(ArmorType.LEGGINGS));
    public static final DeferredItem<Item> HAZMAT_BOOTS =
            ITEMS.registerSimpleItem("hazmat_boots", () -> HazmatSuit.part(ArmorType.BOOTS));
    /** All parts of the suit, and where they are worn. */
    public static final Map<EquipmentSlot, DeferredItem<Item>> HAZMAT_SUIT = Map.of(EquipmentSlot.HEAD, HAZMAT_HOOD,
            EquipmentSlot.CHEST, HAZMAT_JACKET, EquipmentSlot.LEGS, HAZMAT_PANTS, EquipmentSlot.FEET, HAZMAT_BOOTS);
    public static final DeferredItem<BlockItem> OUTLET = ITEMS.registerSimpleBlockItem(ModBlocks.OUTLET);
    public static final DeferredItem<BlockItem> DOORBELL = ITEMS.registerSimpleBlockItem(ModBlocks.DOORBELL);
    public static final DeferredItem<BlockItem> LAMP = ITEMS.registerSimpleBlockItem(ModBlocks.LAMP);
    /** Makes room for the upper half, like the item of a door. */
    public static final DeferredItem<DoubleHighBlockItem> FLOOR_LAMP = ITEMS.registerItem("floor_lamp",
            properties -> new DoubleHighBlockItem(ModBlocks.FLOOR_LAMP.get(), properties),
            () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<BlockItem> CHANDELIER = ITEMS.registerSimpleBlockItem(ModBlocks.CHANDELIER);
    public static final DeferredItem<BlockItem> EXTERIOR_WALL_LAMP = ITEMS.registerSimpleBlockItem(ModBlocks.EXTERIOR_WALL_LAMP);
    public static final DeferredItem<BlockItem> RECESSED_LIGHT = ITEMS.registerSimpleBlockItem(ModBlocks.RECESSED_LIGHT);
    public static final DeferredItem<BlockItem> UV_LIGHT = ITEMS.registerSimpleBlockItem(ModBlocks.UV_LIGHT);
    public static final DeferredItem<BlockItem> CEILING_FAN = ITEMS.registerSimpleBlockItem(ModBlocks.CEILING_FAN);
    public static final DeferredItem<BlockItem> SMALL_WIND_TURBINE = ITEMS.registerSimpleBlockItem(ModBlocks.SMALL_WIND_TURBINE);
    public static final DeferredItem<DoubleHighBlockItem> LARGE_WIND_TURBINE = ITEMS.registerItem("large_wind_turbine",
            properties -> new DoubleHighBlockItem(ModBlocks.LARGE_WIND_TURBINE.get(), properties),
            () -> new Item.Properties().useBlockDescriptionPrefix());
    public static final DeferredItem<BlockItem> SOLAR_PANEL = ITEMS.registerSimpleBlockItem(ModBlocks.SOLAR_PANEL);
    public static final DeferredItem<BlockItem> POWER_BANK = ITEMS.registerSimpleBlockItem(ModBlocks.POWER_BANK);
    public static final DeferredItem<BlockItem> ENERGY_CONVERTER = ITEMS.registerSimpleBlockItem(ModBlocks.ENERGY_CONVERTER);
    public static final DeferredItem<BlockItem> WASHING_MACHINE = ITEMS.registerSimpleBlockItem(ModBlocks.WASHING_MACHINE);
    public static final DeferredItem<Item> WASHING_DETERGENT = ITEMS.registerSimpleItem("washing_detergent");
    public static final DeferredItem<BlockItem> MICROWAVE = ITEMS.registerSimpleBlockItem(ModBlocks.MICROWAVE);
    /** Half as good as a steak: half the hunger, and half the saturation as well because that depends on the first. */
    public static final DeferredItem<Item> ZOMBIE_JERKY = ITEMS.registerSimpleItem("zombie_jerky",
            () -> new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8F).build()));
    public static final DeferredItem<BlockItem> CHARGING_STATION = ITEMS.registerSimpleBlockItem(ModBlocks.CHARGING_STATION);
    public static final DeferredItem<BlockItem> VINTAGE_TV = ITEMS.registerSimpleBlockItem(ModBlocks.VINTAGE_TV);
    public static final DeferredItem<BlockItem> VCR = ITEMS.registerSimpleBlockItem(ModBlocks.VCR);
    public static final Map<TvVideo, DeferredItem<VhsTapeItem>> VHS_TAPES = vhsTapes();
    public static final DeferredItem<BlockItem> VINTAGE_RADIO = ITEMS.registerSimpleBlockItem(ModBlocks.VINTAGE_RADIO);
    public static final DeferredItem<BlockItem> COMPUTER = ITEMS.registerSimpleBlockItem(ModBlocks.COMPUTER);
    public static final DeferredItem<BlockItem> PRINTER = ITEMS.registerSimpleBlockItem(ModBlocks.PRINTER);
    public static final DeferredItem<BlockItem> ELECTRIC_FIREPLACE = ITEMS.registerSimpleBlockItem(ModBlocks.ELECTRIC_FIREPLACE);
    public static final DeferredItem<BlockItem> TELEPORTER = ITEMS.registerSimpleBlockItem(ModBlocks.TELEPORTER);
    public static final DeferredItem<BlockItem> VARIABLE_PISTON = ITEMS.registerSimpleBlockItem(ModBlocks.VARIABLE_PISTON);
    public static final DeferredItem<FlashlightItem> FLASHLIGHT = ITEMS.registerItem("flashlight", FlashlightItem::new,
            () -> new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.BATTERY.get(), Battery.full(FlashlightItem.CAPACITY)));
    public static final DeferredItem<NavigationTabletItem> NAVIGATION_TABLET = ITEMS.registerItem("navigation_tablet",
            NavigationTabletItem::new, () -> new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.BATTERY.get(), Battery.full(NavigationTabletItem.CAPACITY)));
    public static final DeferredItem<RobotItem> ROBOT_LAWNMOWER = ITEMS.registerItem("robot_lawnmower",
            properties -> new RobotItem(ModEntityTypes.ROBOT_LAWNMOWER, properties), () -> new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.BATTERY.get(), Battery.full(Robot.BATTERY_CAPACITY)));
    public static final DeferredItem<RobotItem> ROBOTIC_VACUUM = ITEMS.registerItem("robotic_vacuum",
            properties -> new RobotItem(ModEntityTypes.ROBOTIC_VACUUM, properties), () -> new Item.Properties().stacksTo(1)
                    .component(ModDataComponents.BATTERY.get(), Battery.full(Robot.BATTERY_CAPACITY)));
    public static final DeferredItem<WrenchItem> WRENCH =
            ITEMS.registerItem("wrench", WrenchItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<ConfigToolItem> CONFIG_TOOL =
            ITEMS.registerItem("config_tool", ConfigToolItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<WireToolItem> WIRE_TOOL =
            ITEMS.registerItem("wire_tool", WireToolItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<PaintbrushItem> PAINTBRUSH =
            ITEMS.registerItem("paintbrush", PaintbrushItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> CREATIVE_POWER_SOURCE =
            ITEMS.registerSimpleBlockItem(ModBlocks.CREATIVE_POWER_SOURCE);

    private ModItems() {
    }

    private static Map<TvVideo, DeferredItem<VhsTapeItem>> vhsTapes() {
        Map<TvVideo, DeferredItem<VhsTapeItem>> tapes = new EnumMap<>(TvVideo.class);
        for (TvVideo video : TvVideo.TAPES) {
            tapes.put(video, ITEMS.registerItem(video.tapeId(), properties -> new VhsTapeItem(video, properties),
                    () -> new Item.Properties().stacksTo(1)));
        }
        return tapes;
    }
}
