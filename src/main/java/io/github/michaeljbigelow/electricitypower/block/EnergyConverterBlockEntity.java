package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/** The FE in an Energy Converter. It holds as much as it converts in a second. */
public class EnergyConverterBlockEntity extends PowerNodeBlockEntity {
    private static final int TICKS_OF_STORAGE = 20;
    /**
     * An empty one only starts to supply watts when it has this part of its FE. Otherwise lamps would blink quickly if there is
     * too little FE.
     */
    private static final double MIN_TO_SUPPLY = 0.05;
    /** In the same way, a full one waits until only this part is left. */
    private static final double MAX_TO_TAKE = 0.5;

    /** What the dialog says. */
    public enum Status {
        CONVERTING,
        OVERLOADED,
        /** It makes FE, but the circuit has no watts left over. */
        NO_WATTS,
        /** It makes FE, but nothing takes it. */
        FULL,
        /** It makes watts, but has no FE. */
        NO_FE,
        /** It makes watts, but nothing needs them. */
        STANDBY;

        public String key() {
            return "container.electricitypower.energy_converter.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Other mods can only put FE in or only take it out, depending on the direction. */
    private final class Buffer extends SimpleEnergyHandler {
        Buffer() {
            // The first tick sets the limits.
            super(0);
        }

        void update(boolean makesFe, int perTick) {
            capacity = (int) Math.min((long) perTick * TICKS_OF_STORAGE, Integer.MAX_VALUE);
            maxInsert = makesFe ? 0 : perTick;
            maxExtract = makesFe ? perTick : 0;
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    }

    private final Buffer buffer = new Buffer();
    /** What is converted, but is not enough for a whole FE yet. */
    private double fraction;
    private int watts;
    private Status status = Status.STANDBY;
    /** What is in front of the converter. */
    private @Nullable BlockCapabilityCache<EnergyHandler, @Nullable Direction> neighbor;

    public EnergyConverterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.ENERGY_CONVERTER.get(), pos, state);
    }

    /** Lets other mods find the FE. */
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntityTypes.ENERGY_CONVERTER.get(),
                (converter, side) -> side == converter.front() ? converter.buffer : null);
    }

    private Direction front() {
        return getBlockState().getValue(EnergyConverterBlock.FACING);
    }

    /** Converts the power of one tick. */
    void tick(ServerLevel level) {
        BlockState state = getBlockState();
        boolean makesFe = state.getValue(EnergyConverterBlock.MAKES_FE);
        PowerNetwork network = PowerNetwork.get(level);
        PowerSettings settings = network.settings();
        int perTick = settings.energyConverterLimit() * settings.fePerWatt();
        buffer.update(makesFe, perTick);

        double stored = network.storedWatts(getBlockPos());
        // Right after the direction has changed, this can still be from before.
        double converted = Math.max(0, makesFe ? stored : -stored);
        watts = (int) Math.round(converted);
        fraction += converted * settings.fePerWatt();
        int whole = (int) fraction;
        fraction -= whole;
        if (makesFe) {
            buffer.set((int) Math.max(energy(), Math.min((long) energy() + whole, buffer.getCapacityAsLong())));
            pushToNeighbor(level, perTick);
        } else {
            buffer.set(Math.max(0, energy() - whole));
        }

        boolean ready = isReady(makesFe, state.getValue(EnergyConverterBlock.READY));
        status = network.isOverloaded(getBlockPos()) ? Status.OVERLOADED : makesFe && !ready ? Status.FULL
                : !makesFe && !ready ? Status.NO_FE : converted > 0 ? Status.CONVERTING
                : makesFe ? Status.NO_WATTS : Status.STANDBY;
        if (ready != state.getValue(EnergyConverterBlock.READY)) {
            level.setBlockAndUpdate(getBlockPos(), state.setValue(EnergyConverterBlock.READY, ready));
        }
    }

    private boolean isReady(boolean makesFe, boolean wasReady) {
        long capacity = buffer.getCapacityAsLong();
        if (makesFe) {
            return wasReady ? energy() < capacity : energy() <= capacity * MAX_TO_TAKE;
        }
        return wasReady ? energy() > 0 : energy() >= Math.max(1, capacity * MIN_TO_SUPPLY);
    }

    /** Machines of other mods wait until they are given FE. */
    private void pushToNeighbor(ServerLevel level, int perTick) {
        if (energy() == 0) {
            return;
        }
        if (neighbor == null) {
            Direction front = front();
            neighbor = BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, getBlockPos().relative(front),
                    front.getOpposite());
        }
        EnergyHandlerUtil.move(buffer, neighbor.getCapability(), perTick, null);
    }

    /** Changes the direction. The FE stays in the converter. */
    public void setMakesFe(ServerLevel level, boolean makesFe) {
        fraction = 0;
        level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(EnergyConverterBlock.MAKES_FE, makesFe)
                .setValue(EnergyConverterBlock.READY, false));
    }

    /** If the front has changed, other mods have to look for it again. */
    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        Direction before = front();
        super.setBlockState(state);
        if (front() != before) {
            neighbor = null;
            invalidateCapabilities();
        }
    }

    /** The FE in it. */
    public int energy() {
        return buffer.getAmountAsInt();
    }

    public void setEnergy(int energy) {
        buffer.set(energy);
    }

    /** How full it is, from 0 to 100. */
    public int percent() {
        long capacity = buffer.getCapacityAsLong();
        return capacity == 0 ? 0 : (int) Math.min(100, energy() * 100L / capacity);
    }

    /** The watts that it converts at the moment, in either direction. */
    public int watts() {
        return watts;
    }

    public Status status() {
        return status;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        buffer.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        buffer.deserialize(input);
    }
}
