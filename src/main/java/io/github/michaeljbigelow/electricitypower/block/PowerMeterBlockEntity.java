package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps what the display of a Power Meter shows, and sends it to the players nearby. */
public class PowerMeterBlockEntity extends PowerNodeBlockEntity {
    private static final int WATTS_PER_KILOWATT = 1000;
    /** From here on, the display shows kilowatts, because there is no room for more digits. */
    private static final int MIN_FOR_KILOWATTS = 10 * WATTS_PER_KILOWATT;
    private static final long MIN_FOR_MEGAWATTS = (long) MIN_FOR_KILOWATTS * WATTS_PER_KILOWATT;

    /** What the display says below the number. */
    public enum Status {
        NO_POWER,
        DELIVERED,
        OVERLOAD;

        public String key() {
            return "block.electricitypower.power_meter." + name().toLowerCase(Locale.ROOT);
        }
    }

    private long watts;
    private Status status = Status.NO_POWER;

    public PowerMeterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.POWER_METER.get(), pos, state);
    }

    /** Asks the network what flows through the meter. */
    void read(ServerLevel level) {
        PowerNetwork network = PowerNetwork.get(level);
        BlockPos pos = getBlockPos();
        long newWatts = network.flow(pos);
        Status newStatus = !network.isEnergized(pos) ? Status.NO_POWER
                : network.isOverloaded(pos) ? Status.OVERLOAD : Status.DELIVERED;
        if (newWatts != watts || newStatus != status) {
            watts = newWatts;
            status = newStatus;
            setChanged();
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public long watts() {
        return watts;
    }

    public Status status() {
        return status;
    }

    /** The number on the display. */
    public Component reading() {
        return Component.literal(format(watts));
    }

    public static String format(long watts) {
        if (watts < MIN_FOR_KILOWATTS) {
            return watts + " W";
        }
        return watts < MIN_FOR_MEGAWATTS
                ? withOneDecimal(watts, WATTS_PER_KILOWATT) + " kW"
                : withOneDecimal(watts, WATTS_PER_KILOWATT * WATTS_PER_KILOWATT) + " MW";
    }

    /** Cuts off the other decimals, so that the display never shows more than there is. */
    private static String withOneDecimal(long watts, int unit) {
        return watts / unit + "." + watts % unit / (unit / 10);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("watts", watts);
        output.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        watts = input.getLongOr("watts", 0);
        int savedStatus = input.getIntOr("status", 0);
        status = savedStatus >= 0 && savedStatus < Status.values().length ? Status.values()[savedStatus] : Status.NO_POWER;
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
