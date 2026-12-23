package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.robot.Robot;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Puts down a {@link Robot}, which starts to work right away. */
public class RobotItem extends BatteryItem {
    private final Supplier<? extends EntityType<? extends Robot>> type;

    public RobotItem(Supplier<? extends EntityType<? extends Robot>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() == Direction.DOWN) {
            return InteractionResult.FAIL;
        }
        Level level = context.getLevel();
        // The same place as for a block, so a click on short grass puts it into the grass and not on top of it.
        BlockPos pos = new BlockPlaceContext(context).getClickedPos();
        Vec3 bottom = Vec3.atBottomCenterOf(pos);
        AABB box = type.get().getDimensions().makeBoundingBox(bottom);
        if (!level.noCollision(null, box) || !level.getEntitiesOfClass(Robot.class, box).isEmpty()) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel serverLevel) {
            Robot robot = type.get().create(serverLevel,
                    EntityType.createDefaultStackConfig(serverLevel, stack, context.getPlayer()), pos,
                    EntitySpawnReason.SPAWN_ITEM_USE, true, false);
            if (robot == null) {
                return InteractionResult.FAIL;
            }
            // On a slab or a Charging Station, it stands lower than a full block.
            robot.snapTo(robot.getX(), robot.getY(), robot.getZ(), context.getHorizontalDirection().toYRot(), 0);
            serverLevel.addFreshEntityWithPassengers(robot);
            level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1, 1);
            robot.gameEvent(GameEvent.ENTITY_PLACE, context.getPlayer());
            Component warning = robot.warning();
            if (warning != null && context.getPlayer() != null) {
                context.getPlayer().sendOverlayMessage(warning);
            }
        }
        stack.consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }
}
