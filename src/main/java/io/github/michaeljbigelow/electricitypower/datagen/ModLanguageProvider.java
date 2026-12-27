package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.ChannelMachineBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellChime;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.FireplaceStyle;
import io.github.michaeljbigelow.electricitypower.block.MotionSensorBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PrinterBlock;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VcrBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.client.AutomaticTimerScreen;
import io.github.michaeljbigelow.electricitypower.client.ChargingStationScreen;
import io.github.michaeljbigelow.electricitypower.client.CoalGeneratorScreen;
import io.github.michaeljbigelow.electricitypower.client.ComputerScreen;
import io.github.michaeljbigelow.electricitypower.client.ConfigToolScreen;
import io.github.michaeljbigelow.electricitypower.client.DayBar;
import io.github.michaeljbigelow.electricitypower.client.DaylightSensorScreen;
import io.github.michaeljbigelow.electricitypower.client.DimmerSwitchScreen;
import io.github.michaeljbigelow.electricitypower.client.DoorbellScreen;
import io.github.michaeljbigelow.electricitypower.client.ElectricFireplaceScreen;
import io.github.michaeljbigelow.electricitypower.client.EnergyConverterScreen;
import io.github.michaeljbigelow.electricitypower.client.MachineScreen;
import io.github.michaeljbigelow.electricitypower.client.MicrowaveScreen;
import io.github.michaeljbigelow.electricitypower.client.MotionSensorScreen;
import io.github.michaeljbigelow.electricitypower.client.NavigationTabletScreen;
import io.github.michaeljbigelow.electricitypower.client.PaintProgram;
import io.github.michaeljbigelow.electricitypower.client.PrinterScreen;
import io.github.michaeljbigelow.electricitypower.client.RedstoneConverterScreen;
import io.github.michaeljbigelow.electricitypower.client.RobotLawnmowerScreen;
import io.github.michaeljbigelow.electricitypower.client.RobotScreen;
import io.github.michaeljbigelow.electricitypower.client.RoboticVacuumScreen;
import io.github.michaeljbigelow.electricitypower.client.TeleporterScreen;
import io.github.michaeljbigelow.electricitypower.client.TimeSlider;
import io.github.michaeljbigelow.electricitypower.client.VariablePistonScreen;
import io.github.michaeljbigelow.electricitypower.client.WashingMachineScreen;
import io.github.michaeljbigelow.electricitypower.client.WeatherProgram;
import io.github.michaeljbigelow.electricitypower.computer.PaintTip;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.computer.WeatherReport;
import io.github.michaeljbigelow.electricitypower.item.BatteryItem;
import io.github.michaeljbigelow.electricitypower.item.ConfigToolItem;
import io.github.michaeljbigelow.electricitypower.item.PaintbrushItem;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModCreativeTabs;
import io.github.michaeljbigelow.electricitypower.registry.ModDamageTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.robot.RobotMode;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import io.github.michaeljbigelow.electricitypower.sensor.SensorSettings;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterTexts;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterTrips;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import io.github.michaeljbigelow.electricitypower.wiring.WirePlan;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** The English names and messages shown to players. */
public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModCreativeTabs.MAIN_TITLE_KEY, "Electricity Power");

        add("electricitypower.configuration.title", "Electricity Power Settings");
        add("electricitypower.configuration.section.electricitypower.synced.toml", "World Settings");
        add("electricitypower.configuration.section.electricitypower.synced.toml.title", "World Settings");
        addSetting("maxWireRange", "Maximum wire range",
                "How many wires power can cross before it needs a booster. 0 means any number.");

        addSetting("enablePowerLimits", "Power limits",
                "Whether outlets turn off when the appliances of a circuit use more power than its generators supply.");
        addSetting("coalGeneratorSupply", "Coal Generator supply (watts)", "How many watts a burning Coal Generator supplies.");
        addSetting("lampLoad", "Lamp load (watts)", "How many watts a Lamp or a Floor Lamp uses.");
        addSetting("smallWindTurbineSupply", "Small Wind Turbine supply (watts)",
                "How many watts a Small Wind Turbine supplies. It supplies twice as much during a thunderstorm.");
        addSetting("largeWindTurbineSupply", "Large Wind Turbine supply (watts)",
                "How many watts a Large Wind Turbine supplies. It supplies twice as much during a thunderstorm.");
        addSetting("portableReactorSupply", "Portable Reactor supply (watts)",
                "How many watts a running Portable Reactor supplies.");
        addSetting("washingMachineLoad", "Washing Machine load (watts)", "How many watts a Washing Machine uses while it washes.");
        addSetting("microwaveLoad", "Microwave Oven load (watts)", "How many watts a Microwave Oven uses while it cooks.");
        addSetting("chargingStationLoad", "Charging Station load (watts)",
                "How many watts a Charging Station uses while it charges a tool.");
        addSetting("uvLightLoad", "UV Light load (watts)", "How many watts a UV Light uses.");
        addSetting("recessedLightLoad", "Recessed Light load (watts)", "How many watts a Recessed Light uses.");
        addSetting("exteriorWallLampLoad", "Exterior Wall Lamp load (watts)", "How many watts an Exterior Wall Lamp uses.");
        addSetting("solarPanelSupply", "Solar Panel supply (watts)", "How many watts a Solar Panel supplies while the sun shines on it.");
        addSetting("powerBankSupply", "Power Bank supply (watts)",
                "How many watts a Power Bank supplies at most. It also charges with this many watts at most.");
        addSetting("powerBankCapacity", "Power Bank capacity (watt-minutes)",
                "How much a Power Bank stores. With 1000, it supplies 100 watts for 10 minutes.");
        addSetting("vintageTvLoad", "Vintage TV load (watts)", "How many watts a Vintage TV uses while it is turned on.");
        addSetting("vcrLoad", "VCR load (watts)", "How many watts a VCR uses while there is a tape in it.");
        addSetting("vintageRadioLoad", "Vintage Radio load (watts)", "How many watts a Vintage Radio uses while it is turned on.");
        addSetting("computerLoad", "Computer load (watts)", "How many watts a Computer uses while it is turned on.");
        addSetting("printerLoad", "Printer load (watts)", "How many watts a Printer uses while it prints.");
        addSetting("electricFireplaceLoad", "Electric Fireplace load (watts)",
                "How many watts an Electric Fireplace uses at full power.");
        addSetting("ceilingFanLoad", "Ceiling Fan load (watts)", "How many watts a Ceiling Fan uses at full power.");
        addSetting("chandelierLoad", "Chandelier load (watts)", "How many watts a Chandelier uses.");
        addSetting("doorbellLoad", "Doorbell load (watts)", "How many watts a Doorbell uses, whether it rings or not.");
        addSetting("teleporterLoad", "Teleporter load (watts)", "How many watts a Teleporter uses, whether somebody travels or not.");
        addSetting("motionSensorLoadPerBlock", "Motion Sensor load per block (watts)",
                "How many watts a Motion Sensor uses for each block of its range: forward, up and down together.");
        addSetting("variablePistonLoad", "Variable Piston load (watts)",
                "How many watts a Variable Piston uses, whether it moves or not.");
        addSetting("energyConverterLimit", "Energy Converter limit (watts)",
                "How many watts an Energy Converter converts at most, in either direction.");
        addSetting("fePerWatt", "FE per watt", "How much FE, the energy of other mods, one watt is worth in each game tick.");
        addSetting("washTicksPerDurability", "Washing time (ticks)",
                "How many game ticks a Washing Machine needs to repair one point of durability. A second has 20 ticks.");

        addBlock(ModBlocks.WIRE, "Wire");
        addBlock(ModBlocks.WIRE_CORNER, "Corner Wire");
        addBlock(ModBlocks.WIRE_JUNCTION, "Wire Junction");
        addBlock(ModBlocks.SWITCH, "Switch");
        addBlock(ModBlocks.DIMMER_SWITCH, "Dimmer Switch");
        add(DimmerSwitchScreen.OUTPUT_KEY, "Output: %s%%");
        addBlock(ModBlocks.AUTOMATIC_TIMER, "Automatic Timer");
        add(AutomaticTimerScreen.TURNS_ON_KEY, "Turns on at");
        add(AutomaticTimerScreen.TURNS_OFF_KEY, "Turns off at");
        // %1$s is the hour and %2$s the minute.
        add(DayBar.AM_KEY, "%1$s:%2$s AM");
        add(DayBar.PM_KEY, "%1$s:%2$s PM");
        add(DayBar.HOUR_AM_KEY, "%s AM");
        add(DayBar.HOUR_PM_KEY, "%s PM");
        add(TimeSlider.EARLIER_KEY, "%s: 15 minutes earlier");
        add(TimeSlider.LATER_KEY, "%s: 15 minutes later");
        add(AutomaticTimerScreen.NOW_KEY, "It is %s now");
        add(AutomaticTimerScreen.ON_KEY, "On until %s");
        add(AutomaticTimerScreen.OFF_KEY, "Off until %s");
        add(AutomaticTimerScreen.NEVER_ON_KEY, "Same times: always off");
        addBlock(ModBlocks.DAYLIGHT_SENSOR, "Daylight Sensor");
        add(DaylightSensorScreen.QUESTION_KEY, "Power flows while there is");
        add(DaylightSensorScreen.SUNLIGHT_KEY, "Sunlight");
        add(DaylightSensorScreen.NO_SUNLIGHT_KEY, "No sunlight");
        add(DaylightSensorScreen.DETECTED_KEY, "Sunlight detected");
        add(DaylightSensorScreen.NOT_DETECTED_KEY, "No sunlight detected");
        add(DaylightSensorScreen.OPEN_KEY, "Power can flow");
        add(DaylightSensorScreen.CLOSED_KEY, "Power cannot flow");
        addBlock(ModBlocks.MOTION_SENSOR, "Motion Sensor");
        add(MotionSensorScreen.SECONDS_KEY, "Stays on: %s seconds");
        add(MotionSensorScreen.ONE_MINUTE_KEY, "Stays on: 1 minute");
        add(MotionSensorScreen.MINUTES_KEY, "Stays on: %s minutes");
        add(MotionSensorScreen.ONE_BLOCK_KEY, "1 block");
        add(MotionSensorScreen.BLOCKS_KEY, "%s blocks");
        for (SensorSettings.Setting setting : SensorSettings.Setting.values()) {
            add(MotionSensorScreen.settingKey(setting), switch (setting) {
                case TIME -> "Time";
                case FORWARD -> "Forward";
                case UP -> "Up";
                case DOWN -> "Down";
            });
        }
        add(MotionSensorScreen.LESS_KEY, "%s: 1 block less");
        add(MotionSensorScreen.MORE_KEY, "%s: 1 block more");
        add(MotionSensorScreen.LOAD_KEY, "Uses %s W");
        for (MotionSensorBlockEntity.Status status : MotionSensorBlockEntity.Status.values()) {
            add(MotionSensorScreen.statusKey(status), switch (status) {
                case NO_POWER -> "No power at the back";
                case OVERLOADED -> "Not enough power";
                case WATCHING -> "No motion";
                case ON -> "Motion detected";
            });
        }
        addBlock(ModBlocks.BOOSTER, "Booster");
        addBlock(ModBlocks.POWER_METER, "Power Meter");
        for (PowerMeterBlockEntity.Status status : PowerMeterBlockEntity.Status.values()) {
            add(status.key(), switch (status) {
                case NO_POWER -> "No power";
                case DELIVERED -> "Delivered";
                case OVERLOAD -> "Overload";
            });
        }
        addBlock(ModBlocks.NOT_GATE, "NOT Gate");
        addBlock(ModBlocks.AND_GATE, "AND Gate");
        addBlock(ModBlocks.OR_GATE, "OR Gate");
        addBlock(ModBlocks.REDSTONE_CONVERTER, "Redstone Converter");
        add(RedstoneConverterScreen.ELECTRICITY_IN_KEY, "Electricity goes in at the");
        add(RedstoneConverterScreen.ELECTRICITY_OUT_KEY, "Electricity comes out at the");
        add(RedstoneConverterScreen.REDSTONE_IN_KEY, "Redstone goes in at the");
        add(RedstoneConverterScreen.REDSTONE_OUT_KEY, "Redstone comes out at the");
        add(RedstoneConverterScreen.Side.LEFT.key(), "Left");
        add(RedstoneConverterScreen.Side.FRONT.key(), "Front");
        add(RedstoneConverterScreen.Side.RIGHT.key(), "Right");
        add(RedstoneConverterScreen.Side.TOP.key(), "Top");
        add(RedstoneConverterScreen.Side.BACK.key(), "Back");
        add(RedstoneConverterScreen.Side.BOTTOM.key(), "Bottom");
        add(RedstoneConverterScreen.SWAP_KEY, "Swap input and output");
        add(RedstoneConverterScreen.HINT_KEY, "Front: the side facing you");
        addBlock(ModBlocks.REDSTONE_RELAY, "Redstone Relay");
        addBlock(ModBlocks.COAL_GENERATOR, "Coal Generator");
        add(CoalGeneratorScreen.OUTPUT_KEY, "Output: %s W");
        add(CoalGeneratorScreen.TIME_LEFT_KEY, "Burn time left: %s");
        add(CoalGeneratorScreen.NOT_BURNING_KEY, "Add coal to burn");
        addBlock(ModBlocks.PORTABLE_REACTOR, "Portable Reactor");
        // %1$s is the one who died and %2$s the one who fought them.
        add("death.attack." + ModDamageTypes.messageId(), "%1$s stood too close to a reactor");
        add("death.attack." + ModDamageTypes.messageId() + ".player", "%1$s got too close to a reactor while fighting %2$s");
        addItem(ModItems.HAZMAT_HOOD, "Hazmat Hood");
        addItem(ModItems.HAZMAT_JACKET, "Hazmat Jacket");
        addItem(ModItems.HAZMAT_PANTS, "Hazmat Pants");
        addItem(ModItems.HAZMAT_BOOTS, "Hazmat Boots");
        addBlock(ModBlocks.OUTLET, "Outlet");
        add(OutletBlock.NO_POWER_KEY, "No power arrives here");
        add(OutletBlock.NO_LIMITS_KEY, "Power arrives here. Power limits are turned off");
        add(OutletBlock.UNLIMITED_KEY, "Supply: unlimited, load: %s W");
        add(OutletBlock.CIRCUIT_KEY, "Supply: %s W, load: %s W");
        add(OutletBlock.OVERLOADED_KEY, "Overloaded! Supply: %s W, load: %s W");
        addBlock(ModBlocks.DOORBELL, "Doorbell");
        add(ModSoundDefinitionsProvider.DOORBELL_SUBTITLE, "Doorbell rings");
        add(DoorbellScreen.CHOOSE_KEY, "Choose a chime");
        for (DoorbellChime chime : DoorbellChime.values()) {
            add(DoorbellScreen.nameKey(chime), switch (chime) {
                case DING_DONG -> "Ding-dong";
                case THREE_NOTES -> "Three notes";
                case ELECTRIC_BELL -> "Electric bell";
                case BIG_BEN -> "Big Ben";
            });
        }
        add(DoorbellScreen.POWER_KEY, "Has power and can ring");
        add(DoorbellScreen.NO_POWER_KEY, "No power. Wire goes above or below");
        addBlock(ModBlocks.LAMP, "Lamp");
        addBlock(ModBlocks.FLOOR_LAMP, "Floor Lamp");
        addBlock(ModBlocks.CHANDELIER, "Chandelier");
        addBlock(ModBlocks.CEILING_FAN, "Ceiling Fan");
        addBlock(ModBlocks.EXTERIOR_WALL_LAMP, "Exterior Wall Lamp");
        addBlock(ModBlocks.RECESSED_LIGHT, "Recessed Light");
        addBlock(ModBlocks.UV_LIGHT, "UV Light");
        addBlock(ModBlocks.SMALL_WIND_TURBINE, "Small Wind Turbine");
        addBlock(ModBlocks.LARGE_WIND_TURBINE, "Large Wind Turbine");
        addBlock(ModBlocks.SOLAR_PANEL, "Solar Panel");
        addBlock(ModBlocks.POWER_BANK, "Power Bank");
        for (PowerBankBlockEntity.Status status : PowerBankBlockEntity.Status.values()) {
            add(status.key(), switch (status) {
                case EMPTY -> "Empty";
                case CHARGING -> "Charging";
                case IN_USE -> "In use";
                case STANDBY -> "Standby";
                case FULL -> "Full";
            });
        }
        add(MachineScreen.OVERLOADED_KEY, "Overloaded. Needs more power");
        addComputer();
        addBlock(ModBlocks.WASHING_MACHINE, "Washing Machine");
        add(WashingMachineScreen.START_KEY, "Start");
        add(WashingMachineScreen.NO_POWER_KEY, "No power. Outlet faces its back");
        add(WashingMachineScreen.READY_KEY, "Ready to wash");
        add(WashingMachineScreen.NEEDS_KEY, "Add damaged armor, detergent");
        add(WashingMachineScreen.WASHING_KEY, "Washing...");
        addItem(ModItems.WASHING_DETERGENT, "Washing Detergent");
        addBlock(ModBlocks.MICROWAVE, "Microwave Oven");
        add(MicrowaveScreen.NO_POWER_KEY, "No power. Use an outlet's front");
        add(MicrowaveScreen.READY_KEY, "Add food to cook");
        add(MicrowaveScreen.COOKING_KEY, "Cooking...");
        addItem(ModItems.ZOMBIE_JERKY, "Zombie Jerky");
        addBlock(ModBlocks.CHARGING_STATION, "Charging Station");
        add(ChargingStationScreen.NO_POWER_KEY, "No power. Wire goes below it");
        add(ChargingStationScreen.READY_KEY, "Add a tool to charge");
        add(ChargingStationScreen.CHARGING_KEY, "Charging: %s%%");
        add(ChargingStationScreen.FULL_KEY, "Fully charged");
        add(ChargingStationScreen.DUST_BIN_KEY, "Dust bin");
        addBlock(ModBlocks.VINTAGE_TV, "Vintage TV");
        addChannelMessages(ModBlocks.VINTAGE_TV.get(), "Channel %s", "TV");
        add(ModBlocks.VINTAGE_TV.get().getDescriptionId() + VintageTvBlock.TAPE_SUFFIX, "VCR: %s");
        add(ModSoundDefinitionsProvider.TV_SUBTITLE, "TV plays");
        addVcr();
        addBlock(ModBlocks.VINTAGE_RADIO, "Vintage Radio");
        addChannelMessages(ModBlocks.VINTAGE_RADIO.get(), "Channel %s: %s", "radio");
        for (RadioProgram program : RadioProgram.values()) {
            add(program.titleKey(), switch (program) {
                case NIGHT_HAWK_BLUES -> "Night Hawk Blues (1924)";
                case TUNING_IN_ON_THE_RADIO -> "Tuning In on the Radio (1924)";
                case BABE_RUTHS_HOME_RUN_STORY -> "Babe Ruth's Home Run Story (1920)";
                case NIGHT_BEFORE_CHRISTMAS -> "The Night Before Christmas (1923)";
                case RHAPSODY_IN_BLUE -> "Rhapsody in Blue (1924)";
                case AMERICANISM -> "Franklin D. Roosevelt: Americanism (1920)";
                case STORY_OF_PETER_RABBIT -> "The Story of Peter Rabbit (1923)";
                case BARNEY_GOOGLE -> "Barney Google (1923)";
                case LEAGUE_OF_NATIONS -> "Warren G. Harding: League of Nations (1920)";
                case TURN_ON_YOUR_RADIO -> "Turn On Your Radio (1924)";
            });
        }
        add(ModSoundDefinitionsProvider.RADIO_SUBTITLE, "Radio plays");
        addBlock(ModBlocks.ELECTRIC_FIREPLACE, "Electric Fireplace");
        add(ElectricFireplaceScreen.CHOOSE_KEY, "Choose the look of the fire");
        for (FireplaceStyle style : FireplaceStyle.values()) {
            add(ElectricFireplaceScreen.nameKey(style), switch (style) {
                case FLAMES -> "Flames";
                case GRID -> "Red grid";
            });
        }
        add(ElectricFireplaceScreen.POWER_KEY, "Heat and light: %s%%");
        add(ElectricFireplaceScreen.NO_POWER_KEY, "No power. Wire goes behind or below");
        addBlock(ModBlocks.TELEPORTER, "Teleporter");
        add(TeleporterScreen.IDENTIFIER_KEY, "Identifier: %s");
        add(TeleporterScreen.NAME_KEY, "Name");
        add(TeleporterScreen.NAME_HINT_KEY, "Optional");
        add(TeleporterScreen.DESTINATION_KEY, "Destination");
        add(TeleporterScreen.UNNAMED_KEY, "Unnamed");
        add(TeleporterScreen.MISSING_KEY, "Not there anymore");
        add(TeleporterScreen.ENTRY_KEY, "%s: %s");
        add(TeleporterScreen.NO_OTHERS_KEY, "There is no other Teleporter yet. Place one to travel there.");
        add(TeleporterScreen.POWER_KEY, "Ready to teleport");
        add(TeleporterScreen.NO_POWER_KEY, "No power. It needs %s W");
        add(TeleporterTexts.IN_DIMENSION_KEY, "%s in %s");
        add(TeleporterTexts.dimensionKey(Level.OVERWORLD), "the Overworld");
        add(TeleporterTexts.dimensionKey(Level.NETHER), "the Nether");
        add(TeleporterTexts.dimensionKey(Level.END), "the End");
        add(TeleporterTrips.NO_DESTINATION_KEY, "This Teleporter has no destination. Sneak and right-click it to choose one");
        add(TeleporterTrips.MISSING_KEY, "There is no Teleporter at %s anymore");
        add(TeleporterTrips.BLOCKED_KEY, "There is no room to stand on the destination");
        addBlock(ModBlocks.ENERGY_CONVERTER, "Energy Converter");
        add(EnergyConverterScreen.DIRECTION_KEY, "Converts");
        add(EnergyConverterScreen.MAKE_FE_KEY, "Watts to FE");
        add(EnergyConverterScreen.MAKE_WATTS_KEY, "FE to watts");
        add(EnergyConverterScreen.WATTS_TO_FE_KEY, "%s W become %s FE/t");
        add(EnergyConverterScreen.FE_TO_WATTS_KEY, "%s FE/t become %s W");
        add(EnergyConverterScreen.STORED_KEY, "Stored FE: %s%%");
        add(EnergyConverterScreen.RATE_KEY, "1 W = %s FE per tick");
        for (EnergyConverterBlockEntity.Status status : EnergyConverterBlockEntity.Status.values()) {
            add(status.key(), switch (status) {
                case CONVERTING -> "Converting";
                case OVERLOADED -> "Circuit overloaded";
                case NO_WATTS -> "No power left over";
                case FULL -> "Full of FE";
                case NO_FE -> "Needs FE";
                case STANDBY -> "Ready, but no power needed";
            });
        }
        addBlock(ModBlocks.VARIABLE_PISTON, "Variable Piston");
        addBlock(ModBlocks.VARIABLE_PISTON_ARM, "Variable Piston Arm");
        addBlock(ModBlocks.VARIABLE_PISTON_MOVING, "Moving Block");
        add(VariablePistonScreen.settingKey(PistonSettings.Setting.DISTANCE), "Extends by");
        add(VariablePistonScreen.settingKey(PistonSettings.Setting.OUTWARD), "Speed on the way out");
        add(VariablePistonScreen.settingKey(PistonSettings.Setting.INWARD), "Speed on the way in");
        add(VariablePistonScreen.ONE_BLOCK_KEY, "1 block");
        add(VariablePistonScreen.BLOCKS_KEY, "%s blocks");
        add(VariablePistonScreen.SPEED_KEY, "%s blocks/s");
        add(VariablePistonScreen.LESS_KEY, "Less");
        add(VariablePistonScreen.MORE_KEY, "More");
        add(VariablePistonScreen.STICKY_KEY, "Sticky");
        add(VariablePistonScreen.LOAD_KEY, "Uses %s W");
        for (VariablePistonBlockEntity.Status status : VariablePistonBlockEntity.Status.values()) {
            add(VariablePistonScreen.statusKey(status), switch (status) {
                case NO_POWER -> "No power";
                case OVERLOADED -> "The circuit is overloaded";
                case BLOCKED -> "Something is in the way";
                case POWERED -> "Has power";
            });
        }
        addItem(ModItems.FLASHLIGHT, "Flashlight");
        addBlock(ModBlocks.BEAM_LIGHT, "Flashlight Beam");
        add(BatteryItem.EMPTY_KEY, "The battery is empty");
        addItem(ModItems.NAVIGATION_TABLET, "Navigation Tablet");
        add(NavigationTabletScreen.BATTERY_KEY, "%s%%");
        add(NavigationTabletScreen.POSITION_KEY, "Position: %s");
        addItem(ModItems.ROBOT_LAWNMOWER, "Robot Lawnmower");
        addEntityType(ModEntityTypes.ROBOT_LAWNMOWER, "Robot Lawnmower");
        addItem(ModItems.ROBOTIC_VACUUM, "Robotic Vacuum");
        addEntityType(ModEntityTypes.ROBOTIC_VACUUM, "Robotic Vacuum");
        add(Robot.TURNED_ON_KEY, "Turned on. Battery: %s%%");
        add(Robot.TURNED_OFF_KEY, "Turned off. Battery: %s%%");
        add(Robot.EMPTY_KEY, "The battery is empty. Put the robot on a Charging Station");
        add(RoboticVacuum.OUTDOORS_KEY, "There is no roof here. The vacuum only works indoors");
        add(RobotScreen.BATTERY_KEY, "Battery: %s%%");
        for (RobotMode mode : RobotMode.values()) {
            add(RobotScreen.nameKey(mode), switch (mode) {
                case CONTINUOUS -> "Always";
                case DAYTIME -> "Daytime";
                case SCHEDULE -> "Schedule";
            });
        }
        add(RobotScreen.STARTS_KEY, "Starts at");
        add(RobotScreen.STOPS_KEY, "Stops at");
        add(RobotScreen.NEVER_KEY, "Never: same times");
        add(RoboticVacuumScreen.BIN_KEY, "Dust bin");
        add(RobotScreen.SETTINGS_KEY, "Settings");
        add(RobotLawnmowerScreen.COLLECTOR_KEY, "Collector");
        add(RobotLawnmowerScreen.PLANTS_KEY, "Plants");
        add(RobotLawnmowerScreen.CHOOSE_KEY, "Click the plants to cut");
        add(RobotLawnmowerScreen.ALL_KEY, "All");
        add(RobotLawnmowerScreen.NONE_KEY, "None");
        add(RobotLawnmowerScreen.DEFAULT_KEY, "Default");
        add(RobotLawnmowerScreen.CUT_KEY, "%s: cut");
        add(RobotLawnmowerScreen.SPARED_KEY, "%s: left alone");
        addRobot("robot_lawnmower", "Mowing", "Waiting until it is time to mow", "Cannot reach the lawn", "The collector is full", "Mows");
        addRobot("robotic_vacuum", "Vacuuming", "Waiting until it is time to clean", "Cannot get anywhere", "The dust bin is full", "Cleans");
        add(ModSoundDefinitionsProvider.MOWER_SUBTITLE, "Lawnmower hums");
        add(ModSoundDefinitionsProvider.VACUUM_SUBTITLE, "Vacuum hums");
        addItem(ModItems.WRENCH, "Wrench");
        addItem(ModItems.CONFIG_TOOL, "Config Tool");
        add(ConfigToolItem.NOT_CONFIGURABLE_KEY, "The sides of this block cannot be changed: %s");
        for (FaceSetting setting : FaceSetting.values()) {
            add(ConfigToolScreen.settingKey(setting), switch (setting) {
                case DISABLED -> "Disabled";
                case INPUT -> "Input";
                case OUTPUT -> "Output";
                case BOTH -> "Both";
            });
            add(ConfigToolScreen.tooltipKey(setting), switch (setting) {
                case DISABLED -> "Nothing connects here";
                case INPUT -> "Power goes in here";
                case OUTPUT -> "Power comes out here";
                case BOTH -> "Power goes in and out here";
            });
        }
        add(ConfigToolScreen.SIDE_KEY, "%s: %s");
        add(ConfigToolScreen.LOCKED_KEY, "Locked");
        add(ConfigToolScreen.LOCKED_TOOLTIP_KEY, "This side cannot be changed");
        add(ConfigToolScreen.CLICK_KEY, "Click a side to change what it does");
        add(ConfigToolScreen.LOCKED_HINT_KEY, "Gray: cannot be changed");
        add(ConfigToolScreen.FRONT_HINT_KEY, "Front: the side facing you");
        addItem(ModItems.WIRE_TOOL, "Wire Tool");
        add(WireToolItem.STARTED_KEY, "Now right-click the other end. Press Esc to cancel");
        add(WireToolItem.BUILT_KEY, "Wires placed: %s");
        add(WireToolItem.CANCELED_KEY, "Canceled");
        add(WirePlan.READY_KEY, "Wires: %s (you have %s)");
        add(WirePlan.READY_CREATIVE_KEY, "Wires: %s");
        for (WirePlan.Problem problem : WirePlan.Problem.values()) {
            add(problem.key(), switch (problem) {
                case NO_CONNECTION -> "No wire connects to this side";
                case NO_ROOM -> "There is no room for a wire";
                case SAME_SIDE -> "Right-click a different side for the other end";
                case TOO_FAR -> "Too far away for one line";
                case NO_WAY -> "There is no way for the wires";
                case NOT_ALLOWED -> "You cannot build there";
                case OBSTRUCTED -> "Somebody is standing in the way";
                case NOT_ENOUGH_WIRES -> "Not enough wires: %s needed, you have %s";
            });
        }
        addItem(ModItems.PAINTBRUSH, "Paintbrush");
        add(PaintbrushItem.FACADE_KEY, "Facade: %s");
        add(PaintbrushItem.NO_FACADE_KEY, "Sneak and right-click to choose a facade");
        addItem(ModItems.HANDBOOK, "Electricity Power Handbook");
        HandbookText.addTo(this::add);
        addBlock(ModBlocks.CREATIVE_POWER_SOURCE, "Creative Power Source");

        // %s is the name of the vanilla block.
        add(ModCreativeTabs.WIRED_BLOCKS_TITLE_KEY, "Electricity Power: Wired Blocks");
        add(WiredBlocks.STRAIGHT_NAME_KEY, "Wired %s");
        add(WiredBlocks.CORNER_NAME_KEY, "Wired %s (Corner)");
        add(WiredBlocks.JUNCTION_NAME_KEY, "Wired %s (Junction)");
        add(WiredBlocks.OUTLET_NAME_KEY, "Wired %s (Outlet)");
        add(WiredBlocks.SWITCH_NAME_KEY, "Wired %s (Switch)");
        add(WiredBlocks.DOORBELL_NAME_KEY, "Wired %s (Doorbell)");
    }

    /** The messages after a right-click on the TV or the radio. */
    private void addChannelMessages(ChannelMachineBlock block, String channel, String name) {
        add(block.getDescriptionId() + ChannelMachineBlock.CHANNEL_SUFFIX, channel);
        add(block.getDescriptionId() + ChannelMachineBlock.OFF_SUFFIX, "The " + name + " is off");
        add(block.getDescriptionId() + ChannelMachineBlock.NO_POWER_SUFFIX,
                "No power. The front of an outlet has to face the back of the " + name);
        add(block.getDescriptionId() + ChannelMachineBlock.OVERLOADED_SUFFIX, "Overloaded. The " + name + " needs more power");
    }

    private void addComputer() {
        addBlock(ModBlocks.COMPUTER, "Computer");
        add(ComputerScreen.DESKTOP_KEY, "POWER OS 1.0");
        add(ComputerScreen.POWER_KEY, "Power");
        add(ComputerScreen.TURN_ON_KEY, "Turn the Computer on");
        add(ComputerScreen.TURN_OFF_KEY, "Turn the Computer off");
        add(ComputerScreen.OFF_KEY, "Press the power button");
        add(ComputerScreen.NO_POWER_KEY, "No power. Outlet faces its back");
        add(ComputerScreen.CLOSE_KEY, "Close");
        add(WeatherProgram.TITLE_KEY, "Weather");
        for (WeatherReport report : WeatherReport.values()) {
            add(report.nameKey(), switch (report) {
                case CLEAR -> "Clear";
                case CLOUDY -> "Cloudy";
                case RAIN -> "Rain";
                case SNOW -> "Snow";
                case THUNDERSTORM -> "Thunderstorm";
                case NONE -> "No weather";
            });
            add(report.nameKey() + WeatherProgram.TEXT_SUFFIX, switch (report) {
                case CLEAR -> "No rain or snow today.";
                case CLOUDY -> "It rains elsewhere, but this place stays dry.";
                case RAIN -> "It is raining. Crops like that.";
                case SNOW -> "It is snowing. Stay warm.";
                case THUNDERSTORM -> "Lightning can strike. Stay inside!";
                case NONE -> "It never rains here.";
            });
        }
        add(PaintProgram.TITLE_KEY, "Paint");
        add(PaintProgram.CANVAS_KEY, "Canvas");
        add(PaintProgram.CLEAR_KEY, "Clear");
        add(PaintProgram.PRINT_KEY, "Print");
        add(PaintProgram.PRINT_LEFT_KEY, "Print left");
        add(PaintProgram.PRINT_RIGHT_KEY, "Print right");
        add(PaintProgram.PRINTER_KEY, "Printer: %s");
        add(PaintProgram.PRINTERS_KEY, "L: %s  R: %s");
        for (PaintTip tip : PaintTip.values()) {
            add(tip.nameKey(), switch (tip) {
                case SMALL -> "Small tip";
                case MEDIUM -> "Medium tip";
                case LARGE -> "Large tip";
            });
        }
        for (PrinterStatus status : PrinterStatus.values()) {
            add(status.nameKey(), switch (status) {
                case NONE -> "No Printer beside it";
                case READY -> "Ready";
                case PRINTING -> "Printing";
                case NO_PAPER -> "No maps";
                case NO_POWER -> "No power";
                case OVERLOADED -> "Overloaded";
            });
        }
        addBlock(ModBlocks.PRINTER, "Printer");
        String printer = ModBlocks.PRINTER.get().getDescriptionId();
        add(printer + PrinterBlock.LOADED_SUFFIX, "Empty Maps in the Printer: %s of %s");
        add(printer + PrinterBlock.FULL_SUFFIX, "The Printer is full");
        add(PrinterScreen.NO_POWER_KEY, "No power. Outlet faces its back");
        add(PrinterScreen.NO_PAPER_KEY, "Add empty maps");
        add(PrinterScreen.READY_KEY, "Ready to print");
        add(PrinterScreen.PRINTING_KEY, "Printing...");
    }

    private void addVcr() {
        addBlock(ModBlocks.VCR, "VCR");
        String key = ModBlocks.VCR.get().getDescriptionId();
        add(key + VcrBlock.PLAYING_SUFFIX, "Now playing: %s");
        add(key + VcrBlock.TV_OFF_SUFFIX, "Turn on the TV to see the tape");
        add(key + VcrBlock.NO_TV_SUFFIX, "No TV. The VCR has to be on the left, right or top of a Vintage TV");
        add(key + VcrBlock.EMPTY_SUFFIX, "The VCR is empty. Right-click it with a VHS Tape");
        add(key + VcrBlock.NO_POWER_SUFFIX, "No power. The front of an outlet has to face the back of the VCR");
        add(key + VcrBlock.OVERLOADED_SUFFIX, "Overloaded. The VCR needs more power");
        for (TvVideo video : TvVideo.TAPES) {
            String title = switch (video) {
                case THE_SUNSHINE_MAKERS -> "The Sunshine Makers (1935)";
                case BALLOON_LAND -> "Balloon Land (1935)";
                case THE_GOLDEN_EGG -> "The Goose That Laid the Golden Egg (1936)";
                case THE_COBWEB_HOTEL -> "The Cobweb Hotel (1936)";
                case PLAY_SAFE -> "Play Safe (1936)";
                case CHRISTMAS_ONCE_A_YEAR -> "Christmas Comes But Once a Year (1936)";
                case PIGS_IN_A_POLKA -> "Pigs in a Polka (1943)";
                case THE_FRIENDLY_GHOST -> "The Friendly Ghost (1945)";
                case DOGGONE_TIRED -> "Doggone Tired (1949)";
                case A_IS_FOR_ATOM -> "A Is for Atom (1953)";
                default -> throw new IllegalStateException("The tape " + video + " has no title");
            };
            add(video.titleKey(), title);
            addItem(ModItems.VHS_TAPES.get(video), "VHS Tape: " + title);
        }
    }

    /** The name of a setting from {@code ServerConfig} and the text that explains it on the settings screen. */
    private void addSetting(String key, String name, String explanation) {
        add("electricitypower.configuration." + key, name);
        add("electricitypower.configuration." + key + ".tooltip", explanation);
    }

    /** The texts in the dialog that are different for every robot. */
    private void addRobot(String robot, String working, String waiting, String blocked, String full, String works) {
        for (RobotStatus status : RobotStatus.values()) {
            add(status.key(robot), switch (status) {
                case OFF -> "Turned off";
                case WORKING -> working;
                case RETURNING -> "Going to a Charging Station";
                case CHARGING -> "Charging";
                case NO_POWER -> "Charging Station has no power";
                case WAITING -> waiting;
                case NO_STATION -> "Low battery, no station nearby";
                case EMPTY -> "The battery is empty";
                case BLOCKED -> blocked;
                case OUTDOORS -> "No roof. Only works indoors";
                case BIN_FULL -> full;
            });
        }
        add(RobotScreen.explanationKey(robot, RobotMode.CONTINUOUS), works + " day and night. It only stops to charge.");
        add(RobotScreen.explanationKey(robot, RobotMode.DAYTIME), works + " from 6 AM to 6 PM and rests at night.");
    }
}
