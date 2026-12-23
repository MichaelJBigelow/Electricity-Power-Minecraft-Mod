package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** An item with a {@link Battery}. The bar below its icon shows the charge. */
public abstract class BatteryItem extends Item {
    private static final int BAR_WIDTH = 13;
    private static final Battery NONE = Battery.full(1).withCharge(0);

    protected BatteryItem(Properties properties) {
        super(properties);
    }

    /** The battery of an item, or an empty one if it has none. */
    protected static Battery battery(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.BATTERY.get(), NONE);
    }

    /** Always shows the charge, also when the battery is full. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(battery(stack).level() * BAR_WIDTH);
    }

    /** From green to red, like the bar of a damaged tool. */
    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(battery(stack).level() / 3, 1, 1);
    }

    /** The hand does not move every time the charge changes. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    /** Mining does not start again every time the charge changes. */
    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !newStack.is(oldStack.getItem());
    }
}
