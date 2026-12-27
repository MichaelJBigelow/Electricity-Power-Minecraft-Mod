package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.AutomaticTimerMenu;
import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import io.github.michaeljbigelow.electricitypower.menu.CoalGeneratorMenu;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import io.github.michaeljbigelow.electricitypower.menu.ConfigToolMenu;
import io.github.michaeljbigelow.electricitypower.menu.DaylightSensorMenu;
import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import io.github.michaeljbigelow.electricitypower.menu.DoorbellMenu;
import io.github.michaeljbigelow.electricitypower.menu.ElectricFireplaceMenu;
import io.github.michaeljbigelow.electricitypower.menu.EnergyConverterMenu;
import io.github.michaeljbigelow.electricitypower.menu.MicrowaveMenu;
import io.github.michaeljbigelow.electricitypower.menu.MotionSensorMenu;
import io.github.michaeljbigelow.electricitypower.menu.NavigationTabletMenu;
import io.github.michaeljbigelow.electricitypower.menu.PaintbrushMenu;
import io.github.michaeljbigelow.electricitypower.menu.PrinterMenu;
import io.github.michaeljbigelow.electricitypower.menu.RedstoneConverterMenu;
import io.github.michaeljbigelow.electricitypower.menu.RobotLawnmowerMenu;
import io.github.michaeljbigelow.electricitypower.menu.RoboticVacuumMenu;
import io.github.michaeljbigelow.electricitypower.menu.TeleporterMenu;
import io.github.michaeljbigelow.electricitypower.menu.VariablePistonMenu;
import io.github.michaeljbigelow.electricitypower.menu.WashingMachineMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The dialogs of the mod's blocks and tools. */
public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, ElectricityPower.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<WashingMachineMenu>> WASHING_MACHINE =
            register("washing_machine", WashingMachineMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<MicrowaveMenu>> MICROWAVE =
            register("microwave", MicrowaveMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ChargingStationMenu>> CHARGING_STATION =
            register("charging_station", ChargingStationMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<RedstoneConverterMenu>> REDSTONE_CONVERTER =
            register("redstone_converter", RedstoneConverterMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<DimmerSwitchMenu>> DIMMER_SWITCH =
            register("dimmer_switch", DimmerSwitchMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<AutomaticTimerMenu>> AUTOMATIC_TIMER =
            register("automatic_timer", AutomaticTimerMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<DaylightSensorMenu>> DAYLIGHT_SENSOR =
            register("daylight_sensor", DaylightSensorMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<MotionSensorMenu>> MOTION_SENSOR =
            register("motion_sensor", MotionSensorMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<ElectricFireplaceMenu>> ELECTRIC_FIREPLACE =
            register("electric_fireplace", ElectricFireplaceMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<DoorbellMenu>> DOORBELL = register("doorbell", DoorbellMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<CoalGeneratorMenu>> COAL_GENERATOR =
            register("coal_generator", CoalGeneratorMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<PaintbrushMenu>> PAINTBRUSH =
            register("paintbrush", PaintbrushMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<NavigationTabletMenu>> NAVIGATION_TABLET =
            register("navigation_tablet", NavigationTabletMenu::new);

    /** The client also has to know the position of the block. */
    public static final DeferredHolder<MenuType<?>, MenuType<ConfigToolMenu>> CONFIG_TOOL =
            MENU_TYPES.register("config_tool", () -> IMenuTypeExtension.create(ConfigToolMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<PrinterMenu>> PRINTER = register("printer", PrinterMenu::new);

    /** The client also has to know the painting. */
    public static final DeferredHolder<MenuType<?>, MenuType<ComputerMenu>> COMPUTER =
            MENU_TYPES.register("computer", () -> IMenuTypeExtension.create(ComputerMenu::new));

    /** The client also has to know the other Teleporters. */
    public static final DeferredHolder<MenuType<?>, MenuType<TeleporterMenu>> TELEPORTER =
            MENU_TYPES.register("teleporter", () -> IMenuTypeExtension.create(TeleporterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<EnergyConverterMenu>> ENERGY_CONVERTER =
            register("energy_converter", EnergyConverterMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<VariablePistonMenu>> VARIABLE_PISTON =
            register("variable_piston", VariablePistonMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<RobotLawnmowerMenu>> ROBOT_LAWNMOWER =
            register("robot_lawnmower", RobotLawnmowerMenu::new);
    public static final DeferredHolder<MenuType<?>, MenuType<RoboticVacuumMenu>> ROBOTIC_VACUUM =
            register("robotic_vacuum", RoboticVacuumMenu::new);

    private static <T extends AbstractContainerMenu> DeferredHolder<MenuType<?>, MenuType<T>> register(
            String name, MenuType.MenuSupplier<T> constructor) {
        return MENU_TYPES.register(name, () -> new MenuType<>(constructor, FeatureFlags.VANILLA_SET));
    }

    private ModMenuTypes() {
    }
}
