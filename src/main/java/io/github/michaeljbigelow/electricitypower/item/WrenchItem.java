package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.block.RedstoneConverterBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Changes the direction of a wire that is already placed: turns it, or swaps its input and output while sneaking. Opens the
 * dialog of a Redstone Converter.
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof RedstoneConverterBlock converter) {
            Player player = context.getPlayer();
            if (!level.isClientSide() && player != null) {
                player.openMenu(converter.dialog(level, pos));
            }
            return InteractionResult.SUCCESS;
        }
        if (!(state.getBlock() instanceof WiringBlock wire)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            BlockState changed = context.isSecondaryUseActive()
                    ? wire.reversed(state) : wire.turned(state, context.getClickedFace());
            level.setBlockAndUpdate(pos, changed);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(context.getPlayer(), changed));
        }
        return InteractionResult.SUCCESS;
    }
}
