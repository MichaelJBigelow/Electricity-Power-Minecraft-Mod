package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.menu.ChargingStationMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Charges the one tool that is in it, and the robot that stands on it. It also collects what a Robotic Vacuum has in its dust
 * bin.
 */
public class ChargingStationBlockEntity extends MachineBlockEntity {
    public static final int TOOL_SLOT = 0;
    /** The slots of the dust bin come after the one for the tool. There is room for three full vacuums. */
    public static final int FIRST_DUST_SLOT = 1;
    public static final int DUST_SLOTS = 27;
    public static final int SLOTS = FIRST_DUST_SLOT + DUST_SLOTS;
    /** Game ticks for one unit of charge. An empty flashlight is full after a minute. */
    public static final int TICKS_PER_CHARGE = 2;
    /** The same for a robot. An empty one is full after a minute as well. */
    public static final int TICKS_PER_ROBOT_CHARGE = 4;

    /** How long the station has worked. Only the time since the last unit counts, and that is too short to be worth saving. */
    private int ticks;

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CHARGING_STATION.get(), pos, state, SLOTS);
    }

    /** Whether the item can be charged: a flashlight or a robot. */
    public static boolean accepts(ItemStack stack) {
        return stack.has(ModDataComponents.BATTERY.get());
    }

    /** The station listens to the power network, which has to know where it is. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.get(serverLevel).track(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            PowerNetwork.untrack(serverLevel, this);
        }
    }

    /** The robot that stands on the station and waits for a charge. */
    private @Nullable Robot robot() {
        AABB above = new AABB(getBlockPos()).expandTowards(0, 0.5, 0);
        return level.getEntitiesOfClass(Robot.class, above,
                robot -> robot.wantsCharge() && getBlockPos().equals(robot.currentStation())).stream().findFirst().orElse(null);
    }

    private @Nullable Battery toolBattery() {
        return getItem(TOOL_SLOT).get(ModDataComponents.BATTERY.get());
    }

    @Override
    protected boolean hasWork(ServerLevel level) {
        Battery tool = toolBattery();
        return tool != null && !tool.isFull() || robot() != null;
    }

    /** Charges the tool and the robot at the same time. */
    @Override
    protected void work(ServerLevel level) {
        ticks++;
        Battery tool = toolBattery();
        if (tool != null && !tool.isFull() && ticks % TICKS_PER_CHARGE == 0) {
            getItem(TOOL_SLOT).set(ModDataComponents.BATTERY.get(), tool.withCharge(tool.charge() + 1));
        }
        if (ticks % TICKS_PER_ROBOT_CHARGE == 0) {
            Robot robot = robot();
            if (robot != null) {
                robot.setBattery(robot.battery().withCharge(robot.battery().charge() + 1));
            }
        }
    }

    /**
     * The charge of the tool, also when it was not empty at the beginning. If there is no tool, or if it is full, it is that of
     * the robot.
     */
    @Override
    protected float progress() {
        Battery tool = toolBattery();
        Robot robot = tool == null || tool.isFull() ? robot() : null;
        if (robot != null) {
            return robot.battery().level();
        }
        return tool == null ? 0 : tool.level();
    }

    /**
     * Moves everything out of the dust bin of a vacuum, or as much as fits.
     *
     * @return whether something was moved
     */
    public boolean collectDust(Container bin) {
        boolean moved = false;
        for (int i = 0; i < bin.getContainerSize(); i++) {
            ItemStack stack = bin.getItem(i);
            ItemStack rest = addDust(stack.copy());
            if (rest.getCount() < stack.getCount()) {
                bin.setItem(i, rest);
                moved = true;
            }
        }
        return moved;
    }

    /** Fills up the stacks of the same item first. Returns what does not fit. */
    private ItemStack addDust(ItemStack stack) {
        for (int slot = FIRST_DUST_SLOT; slot < SLOTS && !stack.isEmpty(); slot++) {
            ItemStack dust = getItem(slot);
            if (ItemStack.isSameItemSameComponents(dust, stack)) {
                int count = Math.clamp(getMaxStackSize(dust) - dust.getCount(), 0, stack.getCount());
                if (count > 0) {
                    dust.grow(count);
                    stack.shrink(count);
                    setChanged();
                }
            }
        }
        for (int slot = FIRST_DUST_SLOT; slot < SLOTS && !stack.isEmpty(); slot++) {
            if (getItem(slot).isEmpty()) {
                setItem(slot, stack.split(getMaxStackSize(stack)));
            }
        }
        return stack;
    }

    /** One tool at a time. Only a vacuum fills the dust bin. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == TOOL_SLOT && accepts(stack) && getItem(TOOL_SLOT).isEmpty();
    }

    /** A hopper waits until the tool is charged. It can always empty the dust bin. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        Battery tool = toolBattery();
        return slot != TOOL_SLOT || tool == null || tool.isFull();
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new ChargingStationMenu(containerId, inventory, this, data);
    }
}
