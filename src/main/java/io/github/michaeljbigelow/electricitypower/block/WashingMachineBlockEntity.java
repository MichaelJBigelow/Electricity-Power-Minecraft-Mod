package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.ServerConfig;
import io.github.michaeljbigelow.electricitypower.menu.WashingMachineMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

/** Washes one piece of armor after somebody pressed the start button. Every wash uses up one detergent. */
public class WashingMachineBlockEntity extends MachineBlockEntity {
    public static final int ARMOR_SLOT = 0;
    public static final int DETERGENT_SLOT = 1;
    public static final int SLOTS = 2;

    /** The armor that is being washed. If something else is in the slot, somebody has taken the armor out. */
    private @Nullable ItemStack washing;
    private int damageAtStart;
    /** How long the machine has worked on the current point of durability. */
    private int ticks;

    public WashingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.WASHING_MACHINE.get(), pos, state, SLOTS);
    }

    /** Whether the item can get into a slot. */
    public static boolean accepts(int slot, ItemStack stack) {
        return slot == ARMOR_SLOT ? stack.is(Tags.Items.ARMORS_HUMANOID) && stack.isDamageableItem()
                : stack.is(ModItems.WASHING_DETERGENT.get());
    }

    /** Whether a wash could start with these items. */
    public static boolean canWash(ItemStack armor, ItemStack detergent) {
        return accepts(ARMOR_SLOT, armor) && armor.isDamaged() && accepts(DETERGENT_SLOT, detergent);
    }

    public boolean isWashing() {
        return washing != null && washing == getItem(ARMOR_SLOT) && washing.isDamaged();
    }

    /** Uses up a detergent and starts to wash. Returns false and does nothing if that is not possible right now. */
    public boolean start() {
        ItemStack armor = getItem(ARMOR_SLOT);
        if (isWashing() || !getBlockState().getValue(MachineBlock.POWERED) || !canWash(armor, getItem(DETERGENT_SLOT))) {
            return false;
        }
        removeItem(DETERGENT_SLOT, 1);
        washing = armor;
        damageAtStart = armor.getDamageValue();
        ticks = 0;
        setChanged();
        return true;
    }

    @Override
    protected boolean hasWork(ServerLevel level) {
        if (washing != null && !isWashing()) {
            washing = null;
            setChanged();
        }
        return washing != null;
    }

    @Override
    protected void work(ServerLevel level) {
        if (washing != null && ++ticks >= ServerConfig.WASH_TICKS_PER_DURABILITY.get()) {
            ticks = 0;
            washing.setDamageValue(washing.getDamageValue() - 1);
        }
    }

    @Override
    protected float progress() {
        return washing == null || !isWashing() ? 0 : 1 - (float) washing.getDamageValue() / damageAtStart;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(slot, stack);
    }

    /** A hopper waits until the armor is repaired. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot == ARMOR_SLOT && !stack.isDamaged();
    }

    /** Only one piece of armor at a time, also if a mod makes armor that can be stacked. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.isDamageableItem() ? 1 : super.getMaxStackSize(stack);
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new WashingMachineMenu(containerId, inventory, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("washing", isWashing());
        output.putInt("damage_at_start", damageAtStart);
        output.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        washing = input.getBooleanOr("washing", false) ? getItem(ARMOR_SLOT) : null;
        // Never 0, because the progress is a part of it.
        damageAtStart = Math.max(input.getIntOr("damage_at_start", 1), 1);
        ticks = input.getIntOr("ticks", 0);
    }
}
