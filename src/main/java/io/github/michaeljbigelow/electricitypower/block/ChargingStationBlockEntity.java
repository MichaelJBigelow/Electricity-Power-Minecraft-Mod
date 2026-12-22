package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Charges the one tool that is in it. */
public class ChargingStationBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 1;
    /** Game ticks for one unit of charge. An empty flashlight is full after a minute. */
    public static final int TICKS_PER_CHARGE = 2;

    /** How long the station has worked on the current unit. It is too short to be worth saving. */
    private int ticks;

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CHARGING_STATION.get(), pos, state, SLOTS);
    }

    /** Whether the item can be charged. For now, the flashlight is the only item with a battery. */
    public static boolean accepts(ItemStack stack) {
        return stack.has(ModDataComponents.BATTERY.get());
    }

    /** The station listens to the power network, which has to know where it is. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.get(serverLevel).track(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.untrack(serverLevel, this);
        }
    }

    @Override
    protected boolean hasWork(ServerLevel level) {
        Battery battery = getItem(0).get(ModDataComponents.BATTERY.get());
        return battery != null && !battery.isFull();
    }

    @Override
    protected void work(ServerLevel level) {
        Battery battery = getItem(0).get(ModDataComponents.BATTERY.get());
        if (battery != null && ++ticks >= TICKS_PER_CHARGE) {
            ticks = 0;
            getItem(0).set(ModDataComponents.BATTERY.get(), battery.withCharge(battery.charge() + 1));
        }
    }

    /** The charge of the tool, also when it was not empty at the beginning. */
    @Override
    protected float progress() {
        Battery battery = getItem(0).get(ModDataComponents.BATTERY.get());
        return battery == null ? 0 : battery.level();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(stack);
    }

    /** A hopper waits until the tool is charged. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return progress() >= 1;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new ChargingStationMenu(containerId, inventory, this, data);
    }
}
