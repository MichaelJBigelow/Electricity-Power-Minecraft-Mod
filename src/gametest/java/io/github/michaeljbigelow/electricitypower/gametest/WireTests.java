package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.block.WireBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** How wires are placed and what they are made of. */
final class WireTests {
    private WireTests() {
    }

    /** Makes a player look into the given direction and place one item so that the block ends up at {@code pos}. */
    static void placeLooking(GameTestHelper helper, ItemStack stack, BlockPos pos, Direction look) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setYHeadRot(look.getAxis().isHorizontal() ? look.toYRot() : 0);
        player.setXRot(look == Direction.UP ? -90 : look == Direction.DOWN ? 90 : 0);
        helper.placeAt(player, stack, pos.below(), Direction.UP);
    }

    static void pointsWhereThePlayerLooks(GameTestHelper helper) {
        for (Direction look : Direction.values()) {
            BlockPos pos = new BlockPos(2 + 2 * look.ordinal(), 2, 8);
            placeLooking(helper, new ItemStack(ModBlocks.WIRE.get()), pos, look);
            helper.assertBlockProperty(pos, WireBlock.FACING, look);
        }
        helper.succeed();
    }

    static void hasNoBlockEntity(GameTestHelper helper) {
        helper.assertTrue(!ModBlocks.WIRE.get().defaultBlockState().hasBlockEntity(), "wires must not have a block entity");
        helper.assertValueEqual(ModBlocks.WIRE.get().getStateDefinition().getProperties().size(), 1, "properties of a wire");
        helper.succeed();
    }
}
