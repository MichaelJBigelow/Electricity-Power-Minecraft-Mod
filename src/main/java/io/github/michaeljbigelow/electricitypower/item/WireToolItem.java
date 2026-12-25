package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.wiring.WireEnd;
import io.github.michaeljbigelow.electricitypower.wiring.WirePlan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/**
 * Builds a line of wires between two sides that the player picks, with the wires from their inventory. {@link WirePlan} decides
 * where the wires go. Esc forgets the first side, and so does sneaking and right-clicking.
 */
public class WireToolItem extends Item {
    public static final String STARTED_KEY = "item.electricitypower.wire_tool.started";
    public static final String BUILT_KEY = "item.electricitypower.wire_tool.built";
    public static final String CANCELED_KEY = "item.electricitypower.wire_tool.canceled";

    public WireToolItem(Properties properties) {
        super(properties);
    }

    /** The side that was picked first, or null if there is none in this world. */
    public static @Nullable WireEnd start(ItemStack stack, Level level) {
        WireEnd start = stack.get(ModDataComponents.WIRE_START.get());
        return start != null && start.isIn(level) ? start : null;
    }

    /** The Wire Tool in the hands of a player with the line that they see, or an empty stack if there is none. */
    public static ItemStack findStarted(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (start(stack, player.level()) != null) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Comes before the block gets the click. Otherwise a generator would open its dialog and a switch would turn on. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (player.isSecondaryUseActive()) {
            return cancel(stack, level, player);
        }
        if (!level.isClientSide()) {
            WireEnd clicked = WireEnd.clicked(level, context.getClickedPos(), context.getClickedFace(), context.getClickLocation());
            WireEnd start = start(stack, level);
            if (start == null) {
                start(stack, level, player, clicked);
            } else {
                finish(stack, level, player, start, clicked);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return player.isSecondaryUseActive() ? cancel(player.getItemInHand(hand), level, player) : InteractionResult.PASS;
    }

    /** Forgets the first side of the line that a player sees, if there is one. */
    public static void cancel(Player player) {
        cancel(findStarted(player), player.level(), player);
    }

    private static InteractionResult cancel(ItemStack stack, Level level, Player player) {
        if (!stack.has(ModDataComponents.WIRE_START.get())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            stack.remove(ModDataComponents.WIRE_START.get());
            // Otherwise the client may still show the line for a moment, and its message instead of this one.
            player.containerMenu.broadcastChanges();
            player.sendOverlayMessage(Component.translatable(CANCELED_KEY));
        }
        return InteractionResult.SUCCESS;
    }

    private static void start(ItemStack stack, Level level, Player player, WireEnd clicked) {
        WirePlan.Problem problem = WirePlan.check(level, clicked);
        if (problem == null) {
            stack.set(ModDataComponents.WIRE_START.get(), clicked);
        }
        player.sendOverlayMessage(Component.translatable(problem == null ? STARTED_KEY : problem.key()));
    }

    /** If the line cannot be built, the first side stays picked, so the player can try another one. */
    private static void finish(ItemStack stack, Level level, Player player, WireEnd start, WireEnd clicked) {
        WirePlan plan = WirePlan.create(level, player, start, clicked);
        WirePlan.Problem problem = plan.problem();
        if (problem == null && !build(level, player, plan, clicked)) {
            problem = WirePlan.Problem.NOT_ALLOWED;
        }
        if (problem == null) {
            stack.remove(ModDataComponents.WIRE_START.get());
            // The client has to know this before it gets the new blocks. Otherwise it plans another line from the same start,
            // and shows that instead of the message.
            player.containerMenu.broadcastChanges();
            player.sendOverlayMessage(Component.translatable(BUILT_KEY, plan.pieces().size()));
        } else {
            player.sendOverlayMessage(problem == plan.problem() ? plan.describe(player) : Component.translatable(problem.key()));
        }
    }

    /** Places all wires, or none if another mod does not allow one of them, for example because the land is protected. */
    private static boolean build(Level level, Player player, WirePlan plan, WireEnd clicked) {
        List<BlockSnapshot> before = plan.pieces().stream()
                .map(piece -> BlockSnapshot.create(level.dimension(), level, piece.pos())).toList();
        plan.pieces().forEach(piece -> level.setBlock(piece.pos(), piece.state(), Block.UPDATE_ALL));
        boolean isForbidden = before.size() == 1
                ? EventHooks.onBlockPlace(player, before.getFirst(), clicked.side())
                : EventHooks.onMultiBlockPlace(player, before, clicked.side());
        if (isForbidden) {
            before.reversed().forEach(snapshot -> snapshot.restore(Block.UPDATE_ALL));
            return false;
        }
        for (WirePlan.Piece piece : plan.pieces()) {
            level.gameEvent(GameEvent.BLOCK_PLACE, piece.pos(), GameEvent.Context.of(player, piece.state()));
        }
        if (!player.hasInfiniteMaterials()) {
            plan.takeWires(player.getInventory());
        }
        // One sound is enough for the whole line.
        BlockPos pos = clicked.wirePos();
        BlockSoundSet sounds = level.getBlockState(pos).getSounds(level, pos, player);
        sounds.placeSound().ifPresent(sound ->
                level.playSound(null, pos, sound, SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8F));
        return true;
    }

    /** The hand does not move when a side is picked. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }
}
