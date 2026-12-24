package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.menu.PaintbrushMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.registry.WiredBlocks;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Gives a wired copy, an Outlet, a Switch or a Doorbell the facade of a different vanilla block. The block stays the same kind
 * and keeps its state. Sneaking and right-clicking opens a dialog to choose the facade, which the brush then remembers.
 */
public class PaintbrushItem extends Item {
    public static final String FACADE_KEY = "item.electricitypower.paintbrush.facade";
    public static final String NO_FACADE_KEY = "item.electricitypower.paintbrush.no_facade";

    public PaintbrushItem(Properties properties) {
        super(properties);
    }

    /** The copies with the facade that the brush applies, or null if none was chosen yet. */
    public static WiredBlocks.@Nullable Copies facade(ItemStack stack) {
        Identifier source = stack.get(ModDataComponents.FACADE.get());
        return source == null ? null : WiredBlocks.of(source);
    }

    /** What the brush says about its facade. */
    public static Component describeFacade(WiredBlocks.@Nullable Copies facade) {
        return facade == null
                ? Component.translatable(NO_FACADE_KEY) : Component.translatable(FACADE_KEY, facade.original().getName());
    }

    /** Comes before the block gets the click. Otherwise a switch would turn on or off, and a doorbell would ring. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (player.isSecondaryUseActive()) {
            return openDialog(level, player, context.getHand());
        }
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!player.mayBuild() || WiredBlocks.Kind.of(state.getBlock()) == null) {
            return InteractionResult.PASS;
        }
        WiredBlocks.Copies facade = facade(stack);
        BlockState painted = facade == null ? null : facade.applyTo(state);
        if (painted == null || painted == state) {
            if (facade == null && !level.isClientSide()) {
                player.sendOverlayMessage(describeFacade(null));
            }
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, painted);
            level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, painted));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return player.isSecondaryUseActive() ? openDialog(level, player, hand) : InteractionResult.PASS;
    }

    private InteractionResult openDialog(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new PaintbrushMenu(containerId, opener, hand),
                    getName(player.getItemInHand(hand))));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation") // Vanilla items do it the same way.
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder,
            TooltipFlag flag) {
        builder.accept(describeFacade(facade(stack)).copy().withStyle(ChatFormatting.GRAY));
    }
}
