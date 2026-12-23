package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.core.PowerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What the heat of an Electric Fireplace does in front of it: snow and ice melt, and players and animals do not freeze. The more
 * power it gets, the further that reaches and the faster it goes. It does not get through walls.
 */
public final class FireplaceHeat {
    /** How far the heat reaches at full power, in blocks. */
    public static final int LONGEST_RANGE = 6;
    /**
     * How many ticks of frost go away in a second for every tenth of the full power. Powder snow adds 20 per second, so nobody
     * freezes from half of the power on.
     */
    private static final int THAWED_TICKS_PER_STEP = 4;
    /** A block melts within this many seconds on average at full power. */
    private static final int SECONDS_TO_MELT = 8;

    private FireplaceHeat() {
    }

    /** How many blocks in front of the fireplace get warm. */
    public static int range(int power) {
        return Math.ceilDiv(power * LONGEST_RANGE, PowerLevel.STEPS);
    }

    /** The warm area. It is as long as the {@link #range}, and gets wider with it. */
    private static AABB area(BlockPos fireplace, Direction front, int power) {
        int range = range(power);
        int toTheSide = range / 2;
        return AABB.encapsulatingFullBlocks(fireplace.relative(front).relative(front.getClockWise(), toTheSide).below(),
                fireplace.relative(front, range).relative(front.getCounterClockWise(), toTheSide).above(2));
    }

    /** Call this once per second while the fireplace is on. */
    static void heat(ServerLevel level, BlockPos fireplace, Direction front, int power) {
        AABB area = area(fireplace, front, power);
        // Just outside of the fireplace, so that it is not in the way itself.
        Vec3 fire = Vec3.atCenterOf(fireplace).relative(front, 0.51);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.getTicksFrozen() > 0)) {
            if (reaches(level, fire, entity.getEyePosition(), entity.blockPosition())) {
                entity.setTicksFrozen(Math.max(0, entity.getTicksFrozen() - power * THAWED_TICKS_PER_STEP));
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(area.deflate(0.1))) {
            BlockState state = level.getBlockState(pos);
            if (canMelt(state) && level.getRandom().nextInt(SECONDS_TO_MELT * PowerLevel.STEPS) < power
                    && reaches(level, fire, Vec3.atCenterOf(pos), pos)) {
                melt(level, pos.immutable(), state);
            }
        }
    }

    /** Whether nothing solid is between the fire and its target. */
    private static boolean reaches(ServerLevel level, Vec3 fire, Vec3 target, BlockPos targetPos) {
        BlockHitResult hit = level.clip(
                new ClipContext(fire, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(targetPos);
    }

    /** The same blocks that melt next to a torch. */
    private static boolean canMelt(BlockState state) {
        return state.is(Blocks.SNOW) || state.getBlock() instanceof IceBlock;
    }

    /** Snow gets lower by one layer, and ice turns to water. */
    private static void melt(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof IceBlock ice) {
            if (level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)) {
                level.removeBlock(pos, false);
            } else {
                level.setBlockAndUpdate(pos, ice.meltsInto());
                level.neighborChanged(pos, ice.meltsInto().getBlock(), null);
            }
        } else if (state.getValue(SnowLayerBlock.LAYERS) > 1) {
            level.setBlockAndUpdate(pos, state.setValue(SnowLayerBlock.LAYERS, state.getValue(SnowLayerBlock.LAYERS) - 1));
        } else {
            level.removeBlock(pos, false);
        }
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
    }
}
