package io.github.michaeljbigelow.electricitypower;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only entry point (rendering, screens). It is never loaded on a dedicated server. */
@Mod(value = ElectricityPower.MOD_ID, dist = Dist.CLIENT)
public class ElectricityPowerClient {
    public ElectricityPowerClient(ModContainer container) {
        // Adds a button for the settings to the list of mods.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
