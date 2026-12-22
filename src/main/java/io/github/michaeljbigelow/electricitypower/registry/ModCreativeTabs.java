package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's tabs in the creative inventory. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ElectricityPower.MOD_ID);

    public static final String MAIN_TITLE_KEY = "itemGroup.electricitypower.main";

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable(MAIN_TITLE_KEY))
                    .icon(() -> new ItemStack(ModItems.WIRE.get()))
                    .displayItems((parameters, output) -> ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    public static final String WIRED_BLOCKS_TITLE_KEY = "itemGroup.electricitypower.wired_blocks";

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WIRED_BLOCKS = CREATIVE_MODE_TABS.register("wired_blocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable(WIRED_BLOCKS_TITLE_KEY))
                    .withTabsBefore(MAIN.unwrapKey().orElseThrow())
                    .icon(() -> new ItemStack(WiredBlocks.ALL.getFirst().straight().item().get()))
                    .displayItems((parameters, output) ->
                            WiredBlocks.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    private ModCreativeTabs() {
    }
}
