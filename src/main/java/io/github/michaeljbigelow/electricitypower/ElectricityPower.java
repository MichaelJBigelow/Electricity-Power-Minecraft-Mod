package io.github.michaeljbigelow.electricitypower;

import com.mojang.logging.LogUtils;
import io.github.michaeljbigelow.electricitypower.block.EnergyConverterBlockEntity;
import io.github.michaeljbigelow.electricitypower.computer.PaintPayload;
import io.github.michaeljbigelow.electricitypower.registry.ModAttachments;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModCreativeTabs;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import io.github.michaeljbigelow.electricitypower.teleporter.RenameTeleporterPayload;
import io.github.michaeljbigelow.electricitypower.wiring.CancelWirePayload;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** Entry point of the mod. NeoForge creates one instance of this class while the game is starting. */
@Mod(ElectricityPower.MOD_ID)
public class ElectricityPower {
    /** Must match {@code mod_id} in gradle.properties. */
    public static final String MOD_ID = "electricitypower";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ElectricityPower(IEventBus modEventBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.TECHNICAL_BLOCKS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        WiredBlocks.BLOCKS.register(modEventBus);
        WiredBlocks.ITEMS.register(modEventBus);
        ModBlockEntityTypes.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModEntityTypes.register(modEventBus);
        ModMenuTypes.MENU_TYPES.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(RenameTeleporterPayload::register);
        modEventBus.addListener(CancelWirePayload::register);
        modEventBus.addListener(PaintPayload::register);
        modEventBus.addListener(EnergyConverterBlockEntity::register);
        container.registerConfig(ModConfig.Type.SYNCED, ServerConfig.SPEC);
    }

    /** Creates an id in this mod's namespace, for example {@code electricitypower:wire}. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
