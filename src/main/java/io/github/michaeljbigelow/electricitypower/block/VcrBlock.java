package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.item.VhsTapeItem;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Plays VHS tapes on a TV. A right-click with a tape puts it in, and a right-click with anything else takes it out again. It is
 * {@link #ON} while there is a tape in it. {@link VintageTvBlock#vcrSides} says where the TV has to be.
 */
public class VcrBlock extends FacingMachineBlock {
    // The messages. Each of them comes after the id of the block.
    public static final String PLAYING_SUFFIX = ".playing";
    public static final String TV_OFF_SUFFIX = ".tv_off";
    public static final String NO_TV_SUFFIX = ".no_tv";
    public static final String EMPTY_SUFFIX = ".empty";
    public static final String NO_POWER_SUFFIX = ".no_power";
    public static final String OVERLOADED_SUFFIX = ".overloaded";

    /** The VCR stands at the back of the block, where the outlet is. */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(1, 0, 3, 15, 5, 16));

    public VcrBlock(Properties properties) {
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
        return state.getValue(ON) ? settings.vcrLoad() : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VcrBlockEntity(pos, state);
    }

    /** Nothing happens in the VCR. The TV plays the tape. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof VhsTapeItem)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof VcrBlockEntity vcr) {
            exchange(vcr, stack.consumeAndReturn(1, player), serverLevel, player, hand);
            player.sendOverlayMessage(describe(vcr, serverLevel));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!state.getValue(ON) && player.getOffhandItem().getItem() instanceof VhsTapeItem) {
            return InteractionResult.PASS; // The game tries it with the other hand then.
        }
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof VcrBlockEntity vcr) {
            if (vcr.tape().isEmpty()) {
                player.sendOverlayMessage(Component.translatable(getDescriptionId() + EMPTY_SUFFIX));
            } else {
                exchange(vcr, ItemStack.EMPTY, serverLevel, player, InteractionHand.MAIN_HAND);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void exchange(VcrBlockEntity vcr, ItemStack newTape, ServerLevel level, Player player, InteractionHand hand) {
        BlockPos pos = vcr.getBlockPos();
        ItemStack oldTape = vcr.exchange(newTape);
        level.playSound(null, pos, newTape.isEmpty() ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 0.3F, 1.6F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, vcr.getBlockState()));
        if (oldTape.isEmpty() || player.hasInfiniteMaterials() && player.getInventory().contains(oldTape)) {
            return; // In creative mode, the player still has the tape that is in the VCR.
        }
        if (player.getItemInHand(hand).isEmpty()) {
            player.setItemInHand(hand, oldTape);
        } else {
            player.getInventory().placeItemBackInInventory(oldTape, Prediction.SERVER_ONLY);
        }
    }

    /** What the player reads after putting in a tape: what it plays, or why nobody can see it. */
    private Component describe(VcrBlockEntity vcr, ServerLevel level) {
        BlockState state = vcr.getBlockState();
        BlockPos pos = vcr.getBlockPos();
        if (!state.getValue(POWERED)) {
            return Component.translatable(getDescriptionId()
                    + (isOverloaded(state, level, pos) ? OVERLOADED_SUFFIX : NO_POWER_SUFFIX));
        }
        boolean hasTv = false;
        for (Direction side : Direction.values()) {
            BlockState tv = level.getBlockState(pos.relative(side));
            if (tv.getBlock() instanceof VintageTvBlock && VintageTvBlock.vcrSides(tv).contains(side.getOpposite())) {
                if (isRunning(tv)) {
                    return Component.translatable(getDescriptionId() + PLAYING_SUFFIX,
                            Component.translatable(vcr.video().titleKey()));
                }
                hasTv = true;
            }
        }
        return Component.translatable(getDescriptionId() + (hasTv ? TV_OFF_SUFFIX : NO_TV_SUFFIX));
    }
}
