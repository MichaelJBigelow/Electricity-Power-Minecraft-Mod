package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The power in a Power Bank, and what its display shows. */
public class PowerBankBlockEntity extends PowerNodeBlockEntity {
    private static final int TICKS_PER_MINUTE = 1200;
    /**
     * An empty bank only starts to supply power again when it has stored this part of its capacity. Otherwise the lamps could
     * blink if the generators are only strong enough without them.
     */
    private static final double MIN_TO_START = 0.01;

    /** What the display says below the number. */
    public enum Status {
        EMPTY,
        CHARGING,
        IN_USE,
        STANDBY,
        FULL;

        public String key() {
            return "block.electricitypower.power_bank." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** In watt-minutes. */
    private double stored;
    private int percent;
    private Status status = Status.EMPTY;

    public PowerBankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.POWER_BANK.get(), pos, state);
    }

    /** Takes in or gives away the power of one tick. */
    void tick(ServerLevel level) {
        PowerNetwork network = PowerNetwork.get(level);
        int capacity = network.settings().powerBankCapacity();
        double watts = network.storedWatts(getBlockPos());
        double newStored = Math.clamp(stored + watts / TICKS_PER_MINUTE, 0, capacity);
        if (newStored != stored) {
            stored = newStored;
            setChanged();
        }
        updateDisplay(level, stored / capacity, watts);
    }

    /** Changes the block if there are more or fewer bars, which also tells the network about an empty or a full bank. */
    private void updateDisplay(ServerLevel level, double charge, double watts) {
        BlockState state = getBlockState();
        boolean wasEmpty = state.getValue(PowerBankBlock.BARS) == PowerBankBlock.EMPTY;
        boolean isEmpty = charge < (wasEmpty ? MIN_TO_START : Double.MIN_VALUE);
        // Rounded down, so it is only full if nothing more fits in. A bank that still supplies power never looks empty.
        int bars = isEmpty ? PowerBankBlock.EMPTY : Math.max(1, (int) (charge * PowerBankBlock.FULL));
        int newPercent = isEmpty ? 0 : Math.max(1, (int) (charge * 100));
        Status newStatus = bars == PowerBankBlock.FULL ? Status.FULL : watts > 0 ? Status.CHARGING : isEmpty ? Status.EMPTY
                : watts < 0 ? Status.IN_USE : Status.STANDBY;

        if (bars != state.getValue(PowerBankBlock.BARS)) {
            level.setBlockAndUpdate(getBlockPos(), state.setValue(PowerBankBlock.BARS, bars));
        }
        if (newPercent != percent || newStatus != status) {
            percent = newPercent;
            status = newStatus;
            setChanged();
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** What is stored, in watt-minutes. */
    public double stored() {
        return stored;
    }

    /** Fills the bank with the given number of watt-minutes. */
    public void setStored(double stored) {
        this.stored = stored;
        setChanged();
    }

    /** How much of the capacity is left, from 0 to 100. */
    public int percent() {
        return percent;
    }

    public Status status() {
        return status;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("stored", stored);
        output.putInt("percent", percent);
        output.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stored = input.getDoubleOr("stored", 0);
        percent = input.getIntOr("percent", 0);
        int savedStatus = input.getIntOr("status", 0);
        status = savedStatus >= 0 && savedStatus < Status.values().length ? Status.values()[savedStatus] : Status.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
