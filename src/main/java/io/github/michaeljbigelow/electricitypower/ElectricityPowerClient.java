package io.github.michaeljbigelow.electricitypower;

import io.github.michaeljbigelow.electricitypower.client.ModScreensAndRenderers;
import io.github.michaeljbigelow.electricitypower.client.RadioPlayers;
import io.github.michaeljbigelow.electricitypower.client.RobotSound;
import io.github.michaeljbigelow.electricitypower.client.TvPlayers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entry point (rendering, screens). It is never loaded on a dedicated server. */
@Mod(value = ElectricityPower.MOD_ID, dist = Dist.CLIENT)
public class ElectricityPowerClient {
    public ElectricityPowerClient(IEventBus modEventBus, ModContainer container) {
        ModScreensAndRenderers.register(modEventBus);
        TvPlayers.register(NeoForge.EVENT_BUS);
        RadioPlayers.register(NeoForge.EVENT_BUS);
        RobotSound.register(NeoForge.EVENT_BUS);
        // Adds a button for the settings to the list of mods.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
