package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.item.NavigationTabletItem;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

/**
 * The dialog of the Navigation Tablet. The client draws the map from its own world. The server only takes care of the battery,
 * and closes the dialog when it is empty.
 */
public class NavigationTabletMenu extends AbstractContainerMenu {
    private static final int TICKS_PER_SECOND = 20;

    private final Player player;
    // The server copies this to the client, which does not get changes of the inventory while a dialog is open.
    private final DataSlot charge = addDataSlot(DataSlot.standalone());
    /** The last second of the world that the battery has paid for. Only matters on the server. */
    private long second;

    /** On the client. */
    public NavigationTabletMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, inventory.player);
    }

    public NavigationTabletMenu(int containerId, Inventory inventory, Player player) {
        super(ModMenuTypes.NAVIGATION_TABLET.get(), containerId);
        this.player = player;
        second = currentSecond();
        readCharge();
    }

    /** The charge of the battery in percent. It is only 0 if nothing is left at all. */
    public int charge() {
        return charge.get();
    }

    private long currentSecond() {
        return player.level().getGameTime() / TICKS_PER_SECOND;
    }

    private void readCharge() {
        charge.set(Mth.ceil(NavigationTabletItem.level(player.getMainHandItem()) * 100));
    }

    /** The server calls this in every tick, and sometimes more often. */
    @Override
    public void broadcastChanges() {
        ItemStack stack = player.getMainHandItem();
        if (second != currentSecond() && NavigationTabletItem.isUsable(stack)) {
            second = currentSecond();
            NavigationTabletItem.drain(player, stack);
        }
        readCharge();
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return NavigationTabletItem.isUsable(player.getMainHandItem());
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
