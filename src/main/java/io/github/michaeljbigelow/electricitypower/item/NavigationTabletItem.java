package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.menu.NavigationTabletMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Shows a map of the land around the player on a right-click. It only uses its battery while the map is open. */
public class NavigationTabletItem extends BatteryItem {
    /** How many seconds a full battery lasts. The charge is counted in seconds. */
    public static final int CAPACITY = 600;

    public NavigationTabletItem(Properties properties) {
        super(properties);
    }

    /** Whether the item is a tablet that can show the map. */
    public static boolean isUsable(ItemStack stack) {
        return stack.getItem() instanceof NavigationTabletItem && !battery(stack).isEmpty();
    }

    /** What is left in the battery, from 0 to 1. */
    public static float level(ItemStack stack) {
        return battery(stack).level();
    }

    /** Uses up the charge for one second and tells the player if nothing is left. */
    public static void drain(Player player, ItemStack stack) {
        if (useCharge(stack).isEmpty()) {
            player.sendOverlayMessage(Component.translatable(EMPTY_KEY));
        }
    }

    /** Only works in the main hand, because the tablet has to be selected in the hotbar. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            if (isUsable(stack)) {
                player.openMenu(new SimpleMenuProvider(NavigationTabletMenu::new, getName(stack)));
            } else {
                player.sendOverlayMessage(Component.translatable(EMPTY_KEY));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
