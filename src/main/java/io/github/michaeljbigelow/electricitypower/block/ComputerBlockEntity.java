package io.github.michaeljbigelow.electricitypower.block;

import com.mojang.serialization.Codec;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PaintPayload;
import io.github.michaeljbigelow.electricitypower.computer.PaintStroke;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Keeps the painting of a Computer, also while it is turned off, and finds the Printers next to it. */
public class ComputerBlockEntity extends BlockEntity implements MenuProvider {
    /** The sides that a Printer can stand on, as a player in front of the Computer sees them. */
    public enum Side {
        LEFT,
        RIGHT;

        /** @param front where the screen faces */
        public Direction direction(Direction front) {
            return this == LEFT ? front.getClockWise() : front.getCounterClockWise();
        }
    }

    private static final String CANVAS = "canvas";

    private final Canvas canvas = new Canvas();

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.COMPUTER.get(), pos, state);
    }

    public Canvas canvas() {
        return canvas;
    }

    /** Whether power arrives at the Computer, but its circuit has too little of it. */
    public boolean isOverloaded() {
        BlockState state = getBlockState();
        return level instanceof ServerLevel serverLevel && state.getBlock() instanceof ComputerBlock computer
                && computer.isOverloaded(state, serverLevel, getBlockPos());
    }

    /** Presses the power button. It stays as it is without power, like a real switch. */
    public void pressPowerButton(Player player) {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState().cycle(ComputerBlock.ON);
        level.setBlockAndUpdate(getBlockPos(), state);
        boolean on = state.getValue(ComputerBlock.ON);
        level.playSound(null, getBlockPos(), on ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.STONE_BUTTON_CLICK_OFF,
                SoundSource.BLOCKS, 0.4F, on ? 0.9F : 0.7F);
        level.gameEvent(on ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, getBlockPos(),
                GameEvent.Context.of(player, state));
    }

    /**
     * Paints, and shows it to the other players who look at this Computer.
     *
     * @param stroke empty to clear the canvas
     */
    public void paint(Player painter, Optional<PaintStroke> stroke) {
        stroke.ifPresentOrElse(canvas::paint, canvas::clear);
        setChanged();
        for (ServerPlayer player : otherViewers(painter)) {
            PacketDistributor.sendToPlayer(player, new PaintPayload(player.containerMenu.containerId, stroke));
        }
    }

    /** The other players who look at this Computer. */
    public List<ServerPlayer> otherViewers(Player viewer) {
        return level instanceof ServerLevel serverLevel ? serverLevel.getPlayers(player -> player != viewer
                && player.containerMenu instanceof ComputerMenu menu && menu.belongsTo(this)) : List.of();
    }

    private @Nullable PrinterBlockEntity printer(Side side) {
        if (level == null) {
            return null;
        }
        BlockPos pos = getBlockPos().relative(side.direction(getBlockState().getValue(ComputerBlock.FACING)));
        return level.getBlockEntity(pos) instanceof PrinterBlockEntity printer ? printer : null;
    }

    public PrinterStatus printerStatus(Side side) {
        PrinterBlockEntity printer = printer(side);
        return printer == null ? PrinterStatus.NONE : printer.status();
    }

    /** @return whether the Printer has started to print the painting */
    public boolean print(Side side) {
        PrinterBlockEntity printer = printer(side);
        return printer != null && ComputerBlock.isRunning(getBlockState()) && printer.print(canvas.copyColors());
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ComputerMenu(containerId, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        ComputerMenu.write(this, buffer);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!canvas.isEmpty()) {
            output.store(CANVAS, Codec.BYTE_BUFFER, ByteBuffer.wrap(canvas.copyColors()));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(CANVAS, Codec.BYTE_BUFFER).ifPresentOrElse(colors -> canvas.setColors(toArray(colors)), canvas::clear);
    }

    static byte[] toArray(ByteBuffer buffer) {
        byte[] bytes = new byte[buffer.remaining()];
        buffer.duplicate().get(bytes);
        return bytes;
    }
}
