package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.block.TeleporterBlock;
import io.github.michaeljbigelow.electricitypower.block.TeleporterBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterDirectory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of the Teleporter. It has no slots, only a name and a button for each {@link Destination}. Their list stays as it was
 * when the dialog opened, so that a button always means the same on the client and the server.
 */
public class TeleporterMenu extends AbstractContainerMenu {
    /** What {@link #chosen} is if the Teleporter does not lead anywhere. */
    public static final int NONE = -1;
    /** A little farther than a player can click, the same as for other blocks. */
    private static final double EXTRA_RANGE = 4;

    /**
     * Another Teleporter.
     *
     * @param name empty if nobody has given it a name
     * @param exists false if it is gone, but this one still leads there
     */
    public record Destination(GlobalPos place, String name, boolean exists) {
        private static final StreamCodec<RegistryFriendlyByteBuf, List<Destination>> LIST_CODEC =
                StreamCodec.<RegistryFriendlyByteBuf, Destination, GlobalPos, String, Boolean>composite(
                        GlobalPos.STREAM_CODEC, Destination::place, ByteBufCodecs.STRING_UTF8, Destination::name,
                        ByteBufCodecs.BOOL, Destination::exists, Destination::new).apply(ByteBufCodecs.list());
    }

    private final ContainerLevelAccess access;
    private final GlobalPos place;
    private final List<Destination> destinations;
    private String name;
    // The server copies these to the client.
    private final DataSlot chosen = addDataSlot(DataSlot.standalone());
    private final DataSlot powered = addDataSlot(DataSlot.standalone());
    private final DataSlot overloaded = addDataSlot(DataSlot.standalone());

    /** Opens the dialog, and tells the client about all Teleporters. */
    public record Provider(Component getDisplayName, ServerLevel level, TeleporterBlockEntity teleporter) implements MenuProvider {
        @Override
        public TeleporterMenu createMenu(int containerId, Inventory inventory, Player player) {
            return new TeleporterMenu(containerId, level, teleporter);
        }

        @Override
        public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
            ((TeleporterMenu) menu).write(buffer);
        }
    }

    /** On the client, which does not know the block entity. */
    public TeleporterMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, ContainerLevelAccess.NULL, GlobalPos.STREAM_CODEC.decode(data), data.readUtf(),
                Destination.LIST_CODEC.decode(data));
        chosen.set(data.readVarInt() + NONE);
    }

    private TeleporterMenu(int containerId, ServerLevel level, TeleporterBlockEntity teleporter) {
        this(containerId, ContainerLevelAccess.create(level, teleporter.getBlockPos()),
                GlobalPos.of(level.dimension(), teleporter.getBlockPos()), teleporter.name(), findDestinations(level, teleporter));
        readBlock();
    }

    private TeleporterMenu(int containerId, ContainerLevelAccess access, GlobalPos place, String name,
            List<Destination> destinations) {
        super(ModMenuTypes.TELEPORTER.get(), containerId);
        this.access = access;
        this.place = place;
        this.name = name;
        this.destinations = List.copyOf(destinations);
        chosen.set(NONE);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        GlobalPos.STREAM_CODEC.encode(buffer, place);
        buffer.writeUtf(name);
        Destination.LIST_CODEC.encode(buffer, destinations);
        buffer.writeVarInt(chosen.get() - NONE);
    }

    /** The nearest ones come first, and those in other dimensions last. */
    private static List<Destination> findDestinations(ServerLevel level, TeleporterBlockEntity teleporter) {
        GlobalPos here = GlobalPos.of(level.dimension(), teleporter.getBlockPos());
        List<Destination> destinations = new ArrayList<>();
        for (TeleporterDirectory.Entry entry : TeleporterDirectory.get(level.getServer()).entries()) {
            if (!entry.place().equals(here)) {
                destinations.add(new Destination(entry.place(), entry.name(), true));
            }
        }
        GlobalPos current = teleporter.destination();
        if (current != null && destinations.stream().noneMatch(destination -> destination.place.equals(current))) {
            destinations.add(new Destination(current, "", false));
        }
        destinations.sort(Comparator
                .comparing((Destination destination) -> !destination.place.dimension().equals(here.dimension()))
                .thenComparing(destination -> destination.place.dimension().identifier())
                .thenComparing(destination -> destination.place.pos().distSqr(here.pos()))
                .thenComparing(destination -> destination.place.pos()));
        return destinations;
    }

    /** The Teleporter that the dialog is about. */
    public GlobalPos place() {
        return place;
    }

    public String name() {
        return name;
    }

    public List<Destination> destinations() {
        return destinations;
    }

    /** The index of the current destination, or {@link #NONE}. */
    public int chosen() {
        return chosen.get();
    }

    /** Whether there is enough power to teleport. */
    public boolean isPowered() {
        return powered.get() != 0;
    }

    /** Whether power arrives, but its circuit has too little of it. */
    public boolean isOverloaded() {
        return overloaded.get() != 0;
    }

    /** The power changes while the dialog is open, and somebody else may choose a different destination. */
    @Override
    public void broadcastChanges() {
        readBlock();
        super.broadcastChanges();
    }

    private void readBlock() {
        access.execute((level, pos) -> {
            if (level.getBlockEntity(pos) instanceof TeleporterBlockEntity teleporter) {
                chosen.set(indexOf(teleporter.destination()));
                powered.set(teleporter.getBlockState().getValue(TeleporterBlock.POWERED) ? 1 : 0);
                overloaded.set(level instanceof ServerLevel serverLevel && PowerNetwork.get(serverLevel).isOverloaded(pos) ? 1 : 0);
            }
        });
    }

    private int indexOf(@Nullable GlobalPos destination) {
        for (int i = 0; i < destinations.size(); i++) {
            if (destinations.get(i).place.equals(destination)) {
                return i;
            }
        }
        return NONE;
    }

    /**
     * Chooses a destination by its index. The one that is chosen already is forgotten instead. The client calls this as well, so
     * that the dialog does not have to wait for the server.
     */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= destinations.size()) {
            return false;
        }
        int after = buttonId == chosen.get() ? NONE : buttonId;
        boolean accepted = change(teleporter -> {
            teleporter.setDestination(after == NONE ? null : destinations.get(after).place);
            player.level().gameEvent(GameEvent.BLOCK_CHANGE, place.pos(), GameEvent.Context.of(player, teleporter.getBlockState()));
        });
        if (accepted) {
            chosen.set(after);
        }
        return accepted;
    }

    /** The client calls this as well, and sends the name to the server. */
    public void rename(String name) {
        this.name = name;
        change(teleporter -> teleporter.setName(name));
    }

    /** @return whether the Teleporter is still there. On the client, which does not know, it is */
    private boolean change(Consumer<TeleporterBlockEntity> change) {
        return access.evaluate((level, pos) -> {
            if (!(level.getBlockEntity(pos) instanceof TeleporterBlockEntity teleporter)) {
                return false;
            }
            change.accept(teleporter);
            return true;
        }, true);
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof TeleporterBlock
                && player.isWithinBlockInteractionRange(pos, EXTRA_RANGE), true);
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
