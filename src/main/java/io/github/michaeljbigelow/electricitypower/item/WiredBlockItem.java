package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Places a wired copy of a vanilla block and has the same name, which contains the name of the vanilla block. */
public class WiredBlockItem extends BlockItem {
    public WiredBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return getBlock().getName();
    }

    /** Whatever cannot destroy the original item cannot destroy the copy either, for example lava and netherite. */
    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        BlockState original = ((WiringBlock) getBlock()).form().original();
        return original == null || new ItemStack(original.getBlock()).canBeHurtBy(source);
    }
}
