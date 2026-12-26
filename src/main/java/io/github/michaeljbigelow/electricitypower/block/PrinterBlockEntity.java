package io.github.michaeljbigelow.electricitypower.block;

import com.mojang.serialization.Codec;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PrinterStatus;
import io.github.michaeljbigelow.electricitypower.menu.PrinterMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.nio.ByteBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds the empty maps of a Printer and prints on them, one after the other. */
public class PrinterBlockEntity extends MachineBlockEntity {
    public static final int PAPER_SLOT = 0;
    public static final int SLOTS = 1;
    /** A full stack of empty maps. */
    public static final int MAX_PAPER = 64;
    /** Game ticks for one map. */
    public static final int PRINTING_TICKS = 80;
    /** The print head goes from one side to the other in this time. */
    private static final int LINE_TICKS = 8;

    private static final String JOB = "job";
    private static final String PRINTING_TICKS_KEY = "printing_ticks";

    /** The colors of the painting that is being printed. */
    private byte @Nullable [] job;
    private int printingTicks;

    public PrinterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.PRINTER.get(), pos, state, SLOTS);
    }

    /** The Printer only takes empty maps. */
    public static boolean isPaper(ItemStack stack) {
        return stack.is(Items.MAP);
    }

    public int paperCount() {
        return getItem(PAPER_SLOT).getCount();
    }

    /**
     * Puts in as many empty maps as there is room for.
     *
     * @return how many that were
     */
    public int addPaper(int count) {
        ItemStack paper = getItem(PAPER_SLOT);
        int added = Math.min(count, MAX_PAPER - paper.getCount());
        if (added > 0) {
            setItem(PAPER_SLOT, new ItemStack(Items.MAP, paper.getCount() + added));
        }
        return added;
    }

    /** What the Computers next to this Printer show. */
    public PrinterStatus status() {
        BlockState state = getBlockState();
        if (!state.getValue(PrinterBlock.POWERED)) {
            return level instanceof ServerLevel serverLevel && state.getBlock() instanceof PrinterBlock printer
                    && printer.isOverloaded(state, serverLevel, getBlockPos()) ? PrinterStatus.OVERLOADED : PrinterStatus.NO_POWER;
        }
        if (paperCount() == 0) {
            return PrinterStatus.NO_PAPER;
        }
        return job == null ? PrinterStatus.READY : PrinterStatus.PRINTING;
    }

    /**
     * Starts to print. Without paper or power, it pauses and continues later.
     *
     * @param colors the color numbers of all pixels, as a map stores them
     * @return false if the Printer cannot print now, or has something else to print
     */
    public boolean print(byte[] colors) {
        if (status() != PrinterStatus.READY || colors.length != Canvas.SIZE * Canvas.SIZE) {
            return false;
        }
        job = colors.clone();
        printingTicks = 0;
        setChanged();
        return true;
    }

    @Override
    protected boolean hasWork(ServerLevel level) {
        return job != null && paperCount() > 0;
    }

    @Override
    protected void work(ServerLevel level) {
        if (job == null) {
            return;
        }
        if (printingTicks % LINE_TICKS == 0) {
            boolean back = printingTicks / LINE_TICKS % 2 == 1;
            level.playSound(null, getBlockPos(), SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.35F, back ? 1.9F : 1.7F);
        }
        if (++printingTicks >= PRINTING_TICKS) {
            eject(level, createMap(level, job));
            job = null;
            printingTicks = 0;
            removeItem(PAPER_SLOT, 1);
        }
    }

    /** The map is locked, so that it never shows the land around the player who holds it. */
    private ItemStack createMap(ServerLevel level, byte[] colors) {
        BlockPos pos = getBlockPos();
        MapItemSavedData data = MapItemSavedData.createFresh(pos.getX(), pos.getZ(), (byte) 0, false, false, level.dimension())
                .locked();
        System.arraycopy(colors, 0, data.colors, 0, data.colors.length);
        MapId id = level.getFreeMapId();
        level.setMapData(id, data);
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.set(DataComponents.MAP_ID, id);
        return map;
    }

    /** The map comes out at the front, or at the top if there is a block in front of the Printer. */
    private void eject(ServerLevel level, ItemStack map) {
        BlockPos pos = getBlockPos();
        Direction front = getBlockState().getValue(PrinterBlock.FACING);
        BlockPos before = pos.relative(front);
        Direction side = level.getBlockState(before).isCollisionShapeFullBlock(level, before) ? Direction.UP : front;
        double distance = side == Direction.UP ? 0.2 : 0.7;
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5 + side.getStepX() * distance,
                pos.getY() + 0.4 + side.getStepY() * distance, pos.getZ() + 0.5 + side.getStepZ() * distance, map,
                side.getStepX() * 0.1, 0.1, side.getStepZ() * 0.1);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 1.2F);
    }

    @Override
    protected float progress() {
        return (float) printingTicks / PRINTING_TICKS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isPaper(stack);
    }

    /** A hopper can only put paper in. */
    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new PrinterMenu(containerId, inventory, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (job != null) {
            output.store(JOB, Codec.BYTE_BUFFER, ByteBuffer.wrap(job));
            output.putInt(PRINTING_TICKS_KEY, printingTicks);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        job = input.read(JOB, Codec.BYTE_BUFFER).map(ComputerBlockEntity::toArray)
                .filter(colors -> colors.length == Canvas.SIZE * Canvas.SIZE).orElse(null);
        printingTicks = input.getIntOr(PRINTING_TICKS_KEY, 0);
    }
}
