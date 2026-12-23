package io.github.michaeljbigelow.electricitypower.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The items in a machine and the work that it does. */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity {
    /** The numbers that an open dialog shows. */
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_POWERED = 1;
    public static final int DATA_ON = 2;
    public static final int DATA_OVERLOADED = 3;
    public static final int DATA_COUNT = 4;
    /** The value of {@link #DATA_PROGRESS} when the work is done. The game only sends small numbers to the dialog. */
    public static final int PROGRESS_DONE = 1000;

    private NonNullList<ItemStack> items;

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> Math.clamp(Math.round(progress() * PROGRESS_DONE), 0, PROGRESS_DONE);
                case DATA_POWERED -> getBlockState().getValue(MachineBlock.POWERED) ? 1 : 0;
                case DATA_ON -> getBlockState().getValue(MachineBlock.ON) ? 1 : 0;
                case DATA_OVERLOADED -> isOverloaded() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    private boolean isOverloaded() {
        BlockState state = getBlockState();
        return level instanceof ServerLevel serverLevel && state.getBlock() instanceof MachineBlock machine
                && machine.isOverloaded(state, serverLevel, getBlockPos());
    }

    /** Whether there is something to do. The answer must not depend on whether the machine has power. */
    protected abstract boolean hasWork(ServerLevel level);

    /** Works for one tick. Only called with power and while there is something to do. */
    protected abstract void work(ServerLevel level);

    /** How much of the current work is done, from 0 to 1. */
    protected abstract float progress();

    /**
     * Called every tick. A machine that was turned on starts to work in the next tick, because the network has to find
     * out first whether there is enough power for it.
     */
    public void tick(ServerLevel level) {
        BlockState state = getBlockState();
        boolean on = hasWork(level);
        if (state.getValue(MachineBlock.ON) != on) {
            level.setBlockAndUpdate(getBlockPos(), state.setValue(MachineBlock.ON, on));
        } else if (MachineBlock.isRunning(state)) {
            work(level);
            setChanged();
        }
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }
}
