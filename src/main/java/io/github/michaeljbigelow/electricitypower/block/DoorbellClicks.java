package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lets a player who sneaks open the dialog of a Doorbell with something in the hands. The game would not tell the block about the
 * click. With a block in one of the hands it stays that way, so that the player can place it next to the doorbell.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
final class DoorbellClicks {
    private DoorbellClicks() {
    }

    @SubscribeEvent
    static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.isSecondaryUseActive() && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DoorbellBlock
                && !holdsBlock(player, InteractionHand.MAIN_HAND) && !holdsBlock(player, InteractionHand.OFF_HAND)) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    private static boolean holdsBlock(Player player, InteractionHand hand) {
        return player.getItemInHand(hand).getItem() instanceof BlockItem;
    }
}
