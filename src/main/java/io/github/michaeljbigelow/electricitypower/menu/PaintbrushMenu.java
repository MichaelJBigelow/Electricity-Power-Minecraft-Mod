package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.item.PaintbrushItem;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

/** The dialog of the Paintbrush. It has no slots, only a button for each facade, in the order of {@link WiredBlocks#ALL}. */
public class PaintbrushMenu extends AbstractContainerMenu {
    private static final int NONE = -1;

    private final InteractionHand hand;
    // The server copies this to the client.
    private final DataSlot facade = addDataSlot(DataSlot.standalone());

    /** On the client, which does not know which hand holds the brush. */
    public PaintbrushMenu(int containerId, Inventory inventory) {
        super(ModMenuTypes.PAINTBRUSH.get(), containerId);
        hand = InteractionHand.MAIN_HAND;
        facade.set(NONE);
    }

    public PaintbrushMenu(int containerId, Player player, InteractionHand hand) {
        super(ModMenuTypes.PAINTBRUSH.get(), containerId);
        this.hand = hand;
        WiredBlocks.Copies chosen = PaintbrushItem.facade(player.getItemInHand(hand));
        facade.set(chosen == null ? NONE : WiredBlocks.ALL.indexOf(chosen));
    }

    /** The place of the chosen facade in {@link WiredBlocks#ALL}, or a negative number if there is none. */
    public int facade() {
        return facade.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        ItemStack stack = player.getItemInHand(hand);
        if (buttonId < 0 || buttonId >= WiredBlocks.ALL.size() || !(stack.getItem() instanceof PaintbrushItem)) {
            return false;
        }
        WiredBlocks.Copies chosen = WiredBlocks.ALL.get(buttonId);
        stack.set(ModDataComponents.FACADE.get(), chosen.entry().source());
        facade.set(buttonId);
        player.sendOverlayMessage(PaintbrushItem.describeFacade(chosen));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).getItem() instanceof PaintbrushItem;
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
