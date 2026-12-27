package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonMovingBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;

/** Connects dialogs, moving blocks, robots, displays and previews to the classes that draw them. */
public final class ModScreensAndRenderers {
    private static final DependentDeferredRegister.MenuScreen SCREENS =
            DependentDeferredRegister.createMenuScreens(ElectricityPower.MOD_ID);
    private static final DependentDeferredRegister.BlockEntityRenderers RENDERERS =
            DependentDeferredRegister.createBlockEntityRenderers(ElectricityPower.MOD_ID);

    private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS =
            DependentDeferredRegister.createEntityRenderers(ElectricityPower.MOD_ID);

    static {
        SCREENS.registerScreen(ModMenuTypes.WASHING_MACHINE, WashingMachineScreen::new);
        SCREENS.registerScreen(ModMenuTypes.MICROWAVE, MicrowaveScreen::new);
        SCREENS.registerScreen(ModMenuTypes.CHARGING_STATION, ChargingStationScreen::new);
        SCREENS.registerScreen(ModMenuTypes.REDSTONE_CONVERTER, RedstoneConverterScreen::new);
        SCREENS.registerScreen(ModMenuTypes.DIMMER_SWITCH, DimmerSwitchScreen::new);
        SCREENS.registerScreen(ModMenuTypes.AUTOMATIC_TIMER, AutomaticTimerScreen::new);
        SCREENS.registerScreen(ModMenuTypes.DAYLIGHT_SENSOR, DaylightSensorScreen::new);
        SCREENS.registerScreen(ModMenuTypes.MOTION_SENSOR, MotionSensorScreen::new);
        SCREENS.registerScreen(ModMenuTypes.ELECTRIC_FIREPLACE, ElectricFireplaceScreen::new);
        SCREENS.registerScreen(ModMenuTypes.DOORBELL, DoorbellScreen::new);
        SCREENS.registerScreen(ModMenuTypes.COAL_GENERATOR, CoalGeneratorScreen::new);
        SCREENS.registerScreen(ModMenuTypes.PAINTBRUSH, PaintbrushScreen::new);
        SCREENS.registerScreen(ModMenuTypes.NAVIGATION_TABLET, NavigationTabletScreen::new);
        SCREENS.registerScreen(ModMenuTypes.CONFIG_TOOL, ConfigToolScreen::new);
        SCREENS.registerScreen(ModMenuTypes.TELEPORTER, TeleporterScreen::new);
        SCREENS.registerScreen(ModMenuTypes.COMPUTER, ComputerScreen::new);
        SCREENS.registerScreen(ModMenuTypes.PRINTER, PrinterScreen::new);
        SCREENS.registerScreen(ModMenuTypes.VARIABLE_PISTON, VariablePistonScreen::new);
        SCREENS.registerScreen(ModMenuTypes.ENERGY_CONVERTER, EnergyConverterScreen::new);
        SCREENS.registerScreen(ModMenuTypes.ROBOT_LAWNMOWER, RobotLawnmowerScreen::new);
        SCREENS.registerScreen(ModMenuTypes.ROBOTIC_VACUUM, RoboticVacuumScreen::new);
        RENDERERS.<WindTurbineBlockEntity, WindTurbineRenderer.State>registerRenderer(ModBlockEntityTypes.SMALL_WIND_TURBINE,
                context -> new WindTurbineRenderer(WindTurbineRenderer.Size.SMALL, context));
        RENDERERS.<WindTurbineBlockEntity, WindTurbineRenderer.State>registerRenderer(ModBlockEntityTypes.LARGE_WIND_TURBINE,
                context -> new WindTurbineRenderer(WindTurbineRenderer.Size.LARGE, context));
        RENDERERS.<CeilingFanBlockEntity, CeilingFanRenderer.State>registerRenderer(
                ModBlockEntityTypes.CEILING_FAN, CeilingFanRenderer::new);
        RENDERERS.<PowerMeterBlockEntity, PowerMeterRenderer.State>registerRenderer(
                ModBlockEntityTypes.POWER_METER, PowerMeterRenderer::new);
        RENDERERS.<PowerBankBlockEntity, PowerBankRenderer.State>registerRenderer(
                ModBlockEntityTypes.POWER_BANK, PowerBankRenderer::new);
        RENDERERS.<VintageTvBlockEntity, VintageTvRenderer.State>registerRenderer(
                ModBlockEntityTypes.VINTAGE_TV, VintageTvRenderer::new);
        RENDERERS.<VariablePistonMovingBlockEntity, VariablePistonMovingRenderer.State>registerRenderer(
                ModBlockEntityTypes.VARIABLE_PISTON_MOVING, VariablePistonMovingRenderer::new);
        ENTITY_RENDERERS.registerRenderer(ModEntityTypes.ROBOT_LAWNMOWER, context -> new RobotRenderer(context, 1));
        // As wide as an open door.
        ENTITY_RENDERERS.registerRenderer(ModEntityTypes.ROBOTIC_VACUUM, context -> new RobotRenderer(context, 0.625F));
    }

    private ModScreensAndRenderers() {
    }

    public static void register(IEventBus modEventBus) {
        SCREENS.register(modEventBus);
        RENDERERS.register(modEventBus);
        ENTITY_RENDERERS.register(modEventBus);
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WindTurbineRenderer.Size.SMALL.blades, WindTurbineRenderer::createSmallBlades);
            event.registerLayerDefinition(WindTurbineRenderer.Size.LARGE.blades, WindTurbineRenderer::createLargeBlades);
            event.registerLayerDefinition(CeilingFanRenderer.BLADES, CeilingFanRenderer::createBlades);
        });
        FaceWiringModel.register(modEventBus);
        WirePreview.register(NeoForge.EVENT_BUS);
        WireToolEscKey.register(NeoForge.EVENT_BUS);
    }
}
