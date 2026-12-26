package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lets a player who sneaks open the dialog of a Doorbell, a Teleporter or a Variable Piston with something in the hands. The game
 * would not tell the block about the click. With a block in one of the hands it stays that way, so that the player can place it
 * next to the other one.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
final class SneakClicks {
    private SneakClicks() {
    }

    @SubscribeEvent
    static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.isSecondaryUseActive() && opensDialog(event.getLevel().getBlockState(event.getPos()).getBlock())
                && !holdsBlock(player, InteractionHand.MAIN_HAND) && !holdsBlock(player, InteractionHand.OFF_HAND)) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    private static boolean opensDialog(Block block) {
        return block instanceof DoorbellBlock || block instanceof TeleporterBlock
                || block instanceof VariablePistonBlock || block instanceof VariablePistonArmBlock;
    }

    private static boolean holdsBlock(Player player, InteractionHand hand) {
        return player.getItemInHand(hand).getItem() instanceof BlockItem;
    }
}
