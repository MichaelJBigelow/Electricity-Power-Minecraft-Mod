package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import io.github.michaeljbigelow.electricitypower.menu.CoalGeneratorMenu;
import io.github.michaeljbigelow.electricitypower.menu.DimmerSwitchMenu;
import io.github.michaeljbigelow.electricitypower.menu.MicrowaveMenu;
import io.github.michaeljbigelow.electricitypower.menu.PaintbrushMenu;
import io.github.michaeljbigelow.electricitypower.menu.RedstoneConverterMenu;
import io.github.michaeljbigelow.electricitypower.menu.VintageTvMenu;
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

    public static final DeferredHolder<MenuType<?>, MenuType<CoalGeneratorMenu>> COAL_GENERATOR =
            register("coal_generator", CoalGeneratorMenu::new);

    public static final DeferredHolder<MenuType<?>, MenuType<PaintbrushMenu>> PAINTBRUSH =
            register("paintbrush", PaintbrushMenu::new);

    /** The server sends the channels along with it. */
    public static final DeferredHolder<MenuType<?>, MenuType<VintageTvMenu>> VINTAGE_TV =
            MENU_TYPES.register("vintage_tv", () -> IMenuTypeExtension.create(VintageTvMenu::new));

    private static <T extends AbstractContainerMenu> DeferredHolder<MenuType<?>, MenuType<T>> register(
            String name, MenuType.MenuSupplier<T> constructor) {
        return MENU_TYPES.register(name, () -> new MenuType<>(constructor, FeatureFlags.VANILLA_SET));
    }

    private ModMenuTypes() {
    }
}
