package io.github.michaeljbigelow.electricitypower.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Places a wired copy of a vanilla block and has the same name, which contains the name of the vanilla block. */
public class WiredBlockItem extends BlockItem {
    public WiredBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return getBlock().getName();
    }
}
