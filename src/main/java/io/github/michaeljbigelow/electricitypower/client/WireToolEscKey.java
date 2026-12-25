package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.github.michaeljbigelow.electricitypower.wiring.CancelWirePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** While the Wire Tool shows a line, Esc cancels it instead of opening the game menu. */
final class WireToolEscKey {
    /** Whether Esc is still down after it has canceled a line. A key that is held down repeats, and would open the menu then. */
    private static boolean isHeld;

    private WireToolEscKey() {
    }

    static void register(IEventBus gameEventBus) {
        gameEventBus.addListener(WireToolEscKey::onScreenOpening);
        gameEventBus.addListener((ClientTickEvent.Post event) -> isHeld &= InputConstants.isKeyDown(InputConstants.KEY_ESCAPE));
    }

    /** The events for keys cannot keep the game from using a key, so this stops the menu. */
    private static void onScreenOpening(ScreenEvent.Opening event) {
        // Together with F3, Esc pauses the game without a menu. That still works.
        if (event.getCurrentScreen() != null || !(event.getNewScreen() instanceof PauseScreen menu) || !menu.showsPauseMenu()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        // The menu also opens when the player switches to another window.
        if (minecraft.player == null || !minecraft.getWindow().isFocused()) {
            return;
        }
        if (isHeld) {
            event.setCanceled(true);
        } else if (!WireToolItem.findStarted(minecraft.player).isEmpty()) {
            event.setCanceled(true);
            isHeld = true;
            ClientPacketDistributor.sendToServer(new CancelWirePayload());
        }
    }
}
