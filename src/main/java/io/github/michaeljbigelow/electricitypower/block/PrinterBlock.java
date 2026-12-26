package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Prints the paintings of a {@link ComputerBlock} next to it onto empty maps. A right-click with empty maps puts them in, and a
 * right-click with anything else opens the dialog. It is {@link #ON} while it prints.
 */
public class PrinterBlock extends FacingMachineBlock {
    // The messages. Each of them comes after the id of the block.
    public static final String LOADED_SUFFIX = ".loaded";
    public static final String FULL_SUFFIX = ".full";

    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 3, 16, 8, 16));

    public PrinterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public boolean plugsInto(BlockState state, Direction side) {
        return side == state.getValue(FACING).getOpposite();
    }

    @Override
    public int load(BlockState state, PowerSettings settings) {
        return state.getValue(ON) ? settings.printerLoad() : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PrinterBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!PrinterBlockEntity.isPaper(stack)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PrinterBlockEntity printer) {
            int added = printer.addPaper(stack.getCount());
            if (added > 0) {
                stack.consume(added, player);
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 0.9F);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
                player.sendOverlayMessage(Component.translatable(getDescriptionId() + LOADED_SUFFIX, printer.paperCount(),
                        PrinterBlockEntity.MAX_PAPER));
            } else {
                player.sendOverlayMessage(Component.translatable(getDescriptionId() + FULL_SUFFIX));
            }
        }
        // Without this, the game would also turn the map in the hand into a map of this place.
        return InteractionResult.SUCCESS;
    }
}
