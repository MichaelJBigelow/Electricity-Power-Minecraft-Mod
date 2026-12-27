package io.github.michaeljbigelow.electricitypower.handbook;

import io.github.michaeljbigelow.electricitypower.block.PortableReactorBlock;
import io.github.michaeljbigelow.electricitypower.item.HazmatSuit;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import io.github.michaeljbigelow.electricitypower.robot.RobotLawnmower;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings.Setting;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * What is in the handbook, and in which order. The English texts are in {@code HandbookText} in the {@code datagen} package,
 * and {@code HandbookPages} in the {@code client} package splits them into pages.
 */
public final class Handbook {
    private static final String KEY = "handbook.electricitypower.";
    public static final String INTRO_KEY = KEY + "intro";
    public static final String CONTENTS_KEY = KEY + "contents";
    /** What the text about the wire range says instead of a number if the range has no limit. */
    public static final String ANY_NUMBER_KEY = KEY + "any_number";
    /** The end of the text about overloads if they are turned off in the settings. */
    public static final String NO_LIMITS_KEY = KEY + "no_limits";

    /**
     * One subject, on a page or two.
     *
     * @param ownTitle whether it has a title in the language file. Otherwise it is named after its only item
     * @param items what the text is about. The book shows their pictures
     * @param numbers the values in the text that depend on the settings of the world
     */
    public record Topic(String id, boolean ownTitle, List<Supplier<? extends ItemLike>> items,
            Function<PowerSettings, List<Object>> numbers) {
        public String titleKey() {
            return topicTitleKey(id);
        }

        public String textKey() {
            return topicKey(id);
        }

        public Component title() {
            return ownTitle ? Component.translatable(titleKey()) : stacks().getFirst().getHoverName();
        }

        public Component text(PowerSettings settings) {
            return Component.translatable(textKey(), numbers.apply(settings).toArray());
        }

        public List<ItemStack> stacks() {
            return items.stream().map(item -> new ItemStack(item.get())).toList();
        }

        private Topic with(Function<PowerSettings, List<Object>> numbers) {
            return new Topic(id, ownTitle, items, numbers);
        }
    }

    public record Chapter(String id, List<Topic> topics) {
        public String titleKey() {
            return chapterKey(id);
        }

        public Component title() {
            return Component.translatable(titleKey());
        }
    }

    public static final List<Chapter> CHAPTERS = List.of(
            chapter("start",
                    titled("first_lamp", ModItems.COAL_GENERATOR, ModItems.WIRE, ModItems.OUTLET, ModItems.LAMP),
                    titled("connections", ModItems.WIRE, ModItems.OUTLET),
                    titled("watts", ModItems.COAL_GENERATOR, ModItems.LAMP)
                            .with(settings -> List.of(settings.coalGeneratorSupply(), settings.lampLoad(),
                                    settings.limits() ? "" : Component.translatable(NO_LIMITS_KEY))),
                    titled("markers", ModItems.SWITCH, ModItems.BOOSTER)),
            chapter("supply",
                    topic("coal_generator", ModItems.COAL_GENERATOR)
                            .with(settings -> List.of(settings.coalGeneratorSupply())),
                    topic("small_wind_turbine", ModItems.SMALL_WIND_TURBINE)
                            .with(settings -> List.of(settings.smallWindTurbineSupply(), 2 * settings.smallWindTurbineSupply())),
                    topic("large_wind_turbine", ModItems.LARGE_WIND_TURBINE)
                            .with(settings -> List.of(settings.largeWindTurbineSupply(), 2 * settings.largeWindTurbineSupply())),
                    topic("solar_panel", ModItems.SOLAR_PANEL).with(settings -> List.of(settings.solarPanelSupply())),
                    topic("portable_reactor", ModItems.PORTABLE_REACTOR).with(settings -> List.of(
                            settings.portableReactorSupply(), PortableReactorBlock.RADIATION_RANGE)),
                    titled("hazmat_suit", ModItems.HAZMAT_HOOD, ModItems.HAZMAT_JACKET, ModItems.HAZMAT_PANTS, ModItems.HAZMAT_BOOTS)
                            .with(settings -> List.of(PortableReactorBlock.SUIT_RANGE, HazmatSuit.DURABILITY / 60)),
                    topic("power_bank", ModItems.POWER_BANK)
                            .with(settings -> List.of(settings.powerBankSupply(), settings.powerBankCapacity())),
                    topic("energy_converter", ModItems.ENERGY_CONVERTER)
                            .with(settings -> List.of(settings.fePerWatt(), settings.energyConverterLimit())),
                    topic("creative_power_source", ModItems.CREATIVE_POWER_SOURCE)),
            chapter("wiring",
                    titled("wires", ModItems.WIRE, ModItems.WIRE_CORNER, ModItems.WIRE_JUNCTION),
                    topic("wire_tool", ModItems.WIRE_TOOL),
                    topic("wrench", ModItems.WRENCH),
                    topic("config_tool", ModItems.CONFIG_TOOL),
                    topic("outlet", ModItems.OUTLET),
                    topic("booster", ModItems.BOOSTER).with(settings -> List.of(
                            settings.maxRange() == 0 ? Component.translatable(ANY_NUMBER_KEY) : settings.maxRange())),
                    titled("wired_blocks", () -> WiredBlocks.ALL.getFirst().straight().item().get(),
                            () -> WiredBlocks.ALL.getFirst().outlet().item().get(),
                            () -> WiredBlocks.ALL.getFirst().toggle().item().get(),
                            () -> WiredBlocks.ALL.getFirst().doorbell().item().get()),
                    topic("paintbrush", ModItems.PAINTBRUSH)),
            chapter("control",
                    topic("switch", ModItems.SWITCH),
                    topic("dimmer_switch", ModItems.DIMMER_SWITCH),
                    topic("automatic_timer", ModItems.AUTOMATIC_TIMER),
                    topic("daylight_sensor", ModItems.DAYLIGHT_SENSOR),
                    topic("motion_sensor", ModItems.MOTION_SENSOR).with(settings -> List.of(
                            Setting.FORWARD.last(), Setting.UP.last(), settings.motionSensorLoadPerBlock())),
                    topic("power_meter", ModItems.POWER_METER)),
            chapter("lights",
                    topic("lamp", ModItems.LAMP).with(settings -> List.of(settings.lampLoad())),
                    topic("floor_lamp", ModItems.FLOOR_LAMP).with(settings -> List.of(settings.lampLoad())),
                    topic("chandelier", ModItems.CHANDELIER).with(settings -> List.of(settings.chandelierLoad())),
                    topic("exterior_wall_lamp", ModItems.EXTERIOR_WALL_LAMP)
                            .with(settings -> List.of(settings.exteriorWallLampLoad())),
                    topic("recessed_light", ModItems.RECESSED_LIGHT).with(settings -> List.of(settings.recessedLightLoad())),
                    topic("uv_light", ModItems.UV_LIGHT).with(settings -> List.of(settings.uvLightLoad()))),
            chapter("home",
                    topic("doorbell", ModItems.DOORBELL).with(settings -> List.of(settings.doorbellLoad())),
                    topic("ceiling_fan", ModItems.CEILING_FAN).with(settings -> List.of(settings.ceilingFanLoad())),
                    topic("electric_fireplace", ModItems.ELECTRIC_FIREPLACE)
                            .with(settings -> List.of(settings.electricFireplaceLoad())),
                    topic("vintage_tv", ModItems.VINTAGE_TV).with(settings -> List.of(settings.vintageTvLoad())),
                    topic("vcr", ModItems.VCR).with(settings -> List.of(settings.vcrLoad())),
                    new Topic("vhs_tapes", true, List.copyOf(ModItems.VHS_TAPES.values()), settings -> List.of()),
                    topic("vintage_radio", ModItems.VINTAGE_RADIO).with(settings -> List.of(settings.vintageRadioLoad())),
                    topic("computer", ModItems.COMPUTER).with(settings -> List.of(settings.computerLoad())),
                    topic("printer", ModItems.PRINTER).with(settings -> List.of(settings.printerLoad())),
                    titled("washing_machine", ModItems.WASHING_MACHINE, ModItems.WASHING_DETERGENT)
                            .with(settings -> List.of(settings.washingMachineLoad())),
                    titled("microwave", ModItems.MICROWAVE, ModItems.ZOMBIE_JERKY)
                            .with(settings -> List.of(settings.microwaveLoad())),
                    titled("charging_station", ModItems.CHARGING_STATION, ModItems.FLASHLIGHT)
                            .with(settings -> List.of(settings.chargingStationLoad())),
                    topic("navigation_tablet", ModItems.NAVIGATION_TABLET),
                    topic("teleporter", ModItems.TELEPORTER).with(settings -> List.of(settings.teleporterLoad())),
                    topic("variable_piston", ModItems.VARIABLE_PISTON)
                            .with(settings -> List.of(settings.variablePistonLoad())),
                    topic("robot_lawnmower", ModItems.ROBOT_LAWNMOWER).with(settings -> List.of(RobotLawnmower.STATION_RANGE)),
                    topic("robotic_vacuum", ModItems.ROBOTIC_VACUUM).with(settings -> List.of(RoboticVacuum.RANGE))),
            chapter("logic",
                    topic("redstone_relay", ModItems.REDSTONE_RELAY),
                    topic("redstone_converter", ModItems.REDSTONE_CONVERTER),
                    titled("gates", ModItems.NOT_GATE, ModItems.AND_GATE, ModItems.OR_GATE)),
            chapter("examples",
                    titled("night_lights", ModItems.DAYLIGHT_SENSOR, ModItems.EXTERIOR_WALL_LAMP),
                    titled("solar_home", ModItems.SOLAR_PANEL, ModItems.POWER_BANK),
                    titled("lever_lamp", ModItems.REDSTONE_RELAY, ModItems.LAMP),
                    titled("no_power", ModItems.POWER_METER, ModItems.WRENCH)));

    private Handbook() {
    }

    public static String chapterKey(String id) {
        return KEY + "chapter." + id;
    }

    public static String topicTitleKey(String id) {
        return topicKey(id) + ".title";
    }

    public static String topicKey(String id) {
        return KEY + "topic." + id;
    }

    private static Chapter chapter(String id, Topic... topics) {
        return new Chapter(id, List.of(topics));
    }

    private static Topic topic(String id, Supplier<? extends ItemLike> item) {
        return new Topic(id, false, List.of(item), settings -> List.of());
    }

    @SafeVarargs
    private static Topic titled(String id, Supplier<? extends ItemLike>... items) {
        return new Topic(id, true, Arrays.asList(items), settings -> List.of());
    }
}
