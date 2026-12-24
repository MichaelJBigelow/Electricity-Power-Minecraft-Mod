package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.item.VhsTapeItem;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds the tape of a VCR. The players nearby also know which one it is, because their TVs play it. */
public class VcrBlockEntity extends PlayingBlockEntity {
    private ItemStack tape = ItemStack.EMPTY;

    public VcrBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VCR.get(), pos, state);
    }

    /** The tape in the VCR, or an empty stack. */
    public ItemStack tape() {
        return tape;
    }

    /** The video on the tape in the VCR, or null if there is no tape. */
    public @Nullable TvVideo video() {
        return tape.getItem() instanceof VhsTapeItem item ? item.video() : null;
    }

    /** What the VCR plays at the moment, or null if it has no tape or no power. */
    public @Nullable TvVideo playing() {
        return MachineBlock.isRunning(getBlockState()) ? video() : null;
    }

    /**
     * Puts in another tape, which plays from its beginning.
     *
     * @param newTape the tape, or an empty stack to only take out the old one
     * @return the tape that was in the VCR before, or an empty stack
     */
    public ItemStack exchange(ItemStack newTape) {
        ItemStack oldTape = tape;
        tape = newTape;
        start();
        if (level != null) {
            level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(MachineBlock.ON, !newTape.isEmpty()));
            // The state stays the same if there was a tape before. The players still have to know about the new one.
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return oldTape;
    }

    /** The tape is not lost when somebody breaks the VCR. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), tape);
            tape = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("tape", ItemStack.OPTIONAL_CODEC, tape);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tape = input.read("tape", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }
}
