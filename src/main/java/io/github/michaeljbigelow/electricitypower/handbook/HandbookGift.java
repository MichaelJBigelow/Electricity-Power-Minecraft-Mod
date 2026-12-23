package io.github.michaeljbigelow.electricitypower.handbook;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.registry.ModAttachments;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import net.minecraft.util.Prediction;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Gives every player one handbook, when they join a world with the mod for the first time. */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public final class HandbookGift {
    private HandbookGift() {
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        giveOnce(event.getEntity());
    }

    public static void giveOnce(Player player) {
        if (player.hasData(ModAttachments.GOT_HANDBOOK)) {
            return;
        }
        player.setData(ModAttachments.GOT_HANDBOOK, Unit.INSTANCE);
        ItemStack book = new ItemStack(ModItems.HANDBOOK.get());
        if (!player.addItem(book)) {
            // The inventory is full, for example in a world from before the mod.
            player.drop(book, false, Prediction.SERVER_ONLY);
        }
    }
}
