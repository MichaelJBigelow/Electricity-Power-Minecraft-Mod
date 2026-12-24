package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.menu.ConfigToolMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Opens a dialog to choose where power gets into a block and out of it, on a right-click while sneaking. */
public class ConfigToolItem extends Item {
    public static final String NOT_CONFIGURABLE_KEY = "item.electricitypower.config_tool.not_configurable";

    public ConfigToolItem(Properties properties) {
        super(properties);
    }

    /** Comes before the block gets the click. A doorbell, for example, has a dialog of its own that opens while sneaking. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isSecondaryUseActive() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PowerNode node)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (node.isConfigurable(state)) {
                player.openMenu(new ConfigToolMenu.Provider(state.getBlock().getName(), pos));
            } else {
                player.sendOverlayMessage(Component.translatable(NOT_CONFIGURABLE_KEY, state.getBlock().getName()));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
