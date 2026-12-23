package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.CoalGeneratorMenu;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.NeoForgeLootContextParams;
import org.jspecify.annotations.Nullable;

/** The fuel in a coal generator, and how long the piece that is burning still lasts. */
public class CoalGeneratorBlockEntity extends PowerNodeBlockEntity implements MenuProvider {
    public static final int FUEL_SLOT = 0;
    public static final int SLOTS = 1;

    /** The numbers that an open dialog shows. The game only sends small numbers, so the output is split into two. */
    public static final int DATA_SECONDS_LEFT = 0;
    public static final int DATA_FUEL_LEFT = 1;
    public static final int DATA_OUTPUT_LOW = 2;
    public static final int DATA_OUTPUT_HIGH = 3;
    public static final int DATA_COUNT = 4;
    /** The value of {@link #DATA_FUEL_LEFT} when a piece starts to burn. */
    public static final int FULL_PIECE = 1000;
    public static final int OUTPUT_LOW_BITS = 15;

    private static final int TICKS_PER_SECOND = 20;

    /** The stored fuel, without the piece that is burning. */
    private final SimpleContainer fuel = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            CoalGeneratorBlockEntity.this.setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(CoalGeneratorBlockEntity.this, player);
        }
    };
    private int burnTicksRemaining;
    /** How long the piece that is burning lasts altogether. */
    private int burnTicksTotal;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_SECONDS_LEFT -> Math.min(Mth.positiveCeilDiv(burnTicksRemaining, TICKS_PER_SECOND), Short.MAX_VALUE);
                case DATA_FUEL_LEFT -> burnTicksTotal == 0 ? 0 : (int) ((long) burnTicksRemaining * FULL_PIECE / burnTicksTotal);
                case DATA_OUTPUT_LOW -> output() & (1 << OUTPUT_LOW_BITS) - 1;
                case DATA_OUTPUT_HIGH -> output() >> OUTPUT_LOW_BITS;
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

    public CoalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.COAL_GENERATOR.get(), pos, state);
    }

    /** Whether the generator accepts this item. Most things that burn in a furnace are not accepted. */
    public static boolean isFuel(ItemStack stack) {
        return stack.is(ModItemTags.COAL_GENERATOR_FUELS);
    }

    /** The stored fuel, without the piece that is burning. */
    public ItemStack getFuel() {
        return fuel.getItem(FUEL_SLOT);
    }

    public int getBurnTicksRemaining() {
        return burnTicksRemaining;
    }

    /** The watts that the generator makes right now. */
    private int output() {
        return burnTicksRemaining > 0 && level instanceof ServerLevel serverLevel
                ? PowerNetwork.get(serverLevel).settings().coalGeneratorSupply() : 0;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CoalGeneratorMenu(containerId, inventory, fuel, data);
    }

    /**
     * Takes as much of a stack as fits.
     *
     * @param player who adds the fuel; in creative mode the stack does not get smaller
     * @return how many items were added
     */
    public int addFuel(ItemStack stack, Player player) {
        ItemStack stored = getFuel();
        if (!isFuel(stack) || (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, stack))) {
            return 0;
        }
        int added = Math.min(stack.getCount(), stack.getMaxStackSize() - stored.getCount());
        if (added > 0) {
            fuel.setItem(FUEL_SLOT, stack.copyWithCount(stored.getCount() + added));
            stack.consume(added, player);
        }
        return added;
    }

    /** Burns for one tick. Takes the next piece of fuel in the same tick in which the last one is used up. */
    public void tick(ServerLevel level) {
        if (burnTicksRemaining > 0) {
            burnTicksRemaining--;
            setChanged();
        }
        if (burnTicksRemaining == 0 && !fuel.isEmpty()) {
            int burnTicks = burnTicks(level, getFuel());
            if (burnTicks > 0) {
                burnTicksRemaining = burnTicks;
                burnTicksTotal = burnTicks;
                fuel.removeItem(FUEL_SLOT, 1);
            }
        }
        boolean burning = burnTicksRemaining > 0;
        if (getBlockState().getValue(CoalGeneratorBlock.LIT) != burning) {
            level.setBlockAndUpdate(getBlockPos(), getBlockState().setValue(CoalGeneratorBlock.LIT, burning));
        }
    }

    /** How long a furnace would burn this item. Data packs can change that, and may use the values given here. */
    private int burnTicks(ServerLevel level, ItemStack stack) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
                .withParameter(LootContextParams.CONTAINER, new SimpleContainer(stack.copy()))
                .withParameter(NeoForgeLootContextParams.QUERIED_STACK, stack)
                .create(LootContextParamSets.CONTAINER_PROCESS);
        LootContext context = new LootContext.Builder(params).create(Optional.empty());
        return ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), fuel.removeItemNoUpdate(FUEL_SLOT));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("fuel", ItemStack.OPTIONAL_CODEC, getFuel());
        output.putInt("burn_ticks_remaining", burnTicksRemaining);
        output.putInt("burn_ticks_total", burnTicksTotal);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuel.setItem(FUEL_SLOT, input.read("fuel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        burnTicksRemaining = input.getIntOr("burn_ticks_remaining", 0);
        // Missing in worlds from before there was a dialog.
        burnTicksTotal = input.getIntOr("burn_ticks_total", burnTicksRemaining);
    }
}
