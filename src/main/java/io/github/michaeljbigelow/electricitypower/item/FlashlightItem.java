package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Shines where the player looks while it is on and selected in the hotbar. A right-click turns it on and off. The light
 * itself is made by {@link FlashlightBeams}.
 */
public class FlashlightItem extends Item {
    /** How many seconds a full battery lasts. The charge is counted in seconds. */
    public static final int CAPACITY = 600;
    public static final String EMPTY_KEY = "item.electricitypower.flashlight.empty";

    private static final int BAR_WIDTH = 13;

    public FlashlightItem(Properties properties) {
        super(properties);
    }

    private static Battery battery(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.BATTERY.get(), Battery.full(CAPACITY).withCharge(0));
    }

    public static boolean isOn(ItemStack stack) {
        return stack.has(ModDataComponents.SWITCHED_ON.get());
    }

    /** Whether the item is a flashlight that is on and has a charge. */
    public static boolean isShining(ItemStack stack) {
        return stack.getItem() instanceof FlashlightItem && isOn(stack) && !battery(stack).isEmpty();
    }

    /** Uses up the charge for one second of light. The flashlight turns itself off when nothing is left. */
    static void drain(ItemStack stack) {
        Battery battery = battery(stack);
        Battery drained = battery.withCharge(battery.charge() - 1);
        stack.set(ModDataComponents.BATTERY.get(), drained);
        if (drained.isEmpty()) {
            stack.remove(ModDataComponents.SWITCHED_ON.get());
        }
    }

    /** Only works in the main hand, because the flashlight has to be selected in the hotbar. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            boolean turnOn = !isOn(stack);
            if (turnOn && battery(stack).isEmpty()) {
                player.sendOverlayMessage(Component.translatable(EMPTY_KEY));
            } else if (turnOn) {
                stack.set(ModDataComponents.SWITCHED_ON.get(), Unit.INSTANCE);
            } else {
                stack.remove(ModDataComponents.SWITCHED_ON.get());
            }
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS,
                    0.3F, turnOn ? 1.6F : 1.4F);
        }
        return InteractionResult.SUCCESS;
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
