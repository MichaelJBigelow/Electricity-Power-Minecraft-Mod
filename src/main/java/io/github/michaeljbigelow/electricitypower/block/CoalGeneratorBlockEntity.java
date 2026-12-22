package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItemTags;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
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

/** The fuel in a coal generator, and how long the piece that is burning still lasts. */
public class CoalGeneratorBlockEntity extends PowerNodeBlockEntity {
    /** The translation of the message with the number of stored items and the remaining seconds. */
    public static final String STATUS_KEY = "block.electricitypower.coal_generator.status";

    private static final int TICKS_PER_SECOND = 20;

    private ItemStack fuel = ItemStack.EMPTY;
    private int burnTicksRemaining;

    public CoalGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.COAL_GENERATOR.get(), pos, state);
    }

    /** Whether the generator accepts this item. Most things that burn in a furnace are not accepted. */
    public static boolean isFuel(ItemStack stack) {
        return stack.is(ModItemTags.COAL_GENERATOR_FUELS);
    }

    /** The stored fuel, without the piece that is burning. */
    public ItemStack getFuel() {
        return fuel;
    }

    public int getBurnTicksRemaining() {
        return burnTicksRemaining;
    }

    /**
     * Takes as much of a stack as fits.
     *
     * @param player who adds the fuel; in creative mode the stack does not get smaller
     * @return how many items were added
     */
    public int addFuel(ItemStack stack, Player player) {
        if (!isFuel(stack) || (!fuel.isEmpty() && !ItemStack.isSameItemSameComponents(fuel, stack))) {
            return 0;
        }
        int added = Math.min(stack.getCount(), stack.getMaxStackSize() - fuel.getCount());
        if (added > 0) {
            fuel = stack.copyWithCount(fuel.getCount() + added);
            stack.consume(added, player);
            setChanged();
        }
        return added;
    }

    public Component describeFuel() {
        int seconds = (burnTicksRemaining + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
        return Component.translatable(STATUS_KEY, fuel.getCount(), seconds);
    }

    /** Burns for one tick. Takes the next piece of fuel in the same tick in which the last one is used up. */
    public void tick(ServerLevel level) {
        if (burnTicksRemaining > 0) {
            burnTicksRemaining--;
            setChanged();
        }
        if (burnTicksRemaining == 0 && !fuel.isEmpty()) {
            int burnTicks = burnTicks(level, fuel);
            if (burnTicks > 0) {
                burnTicksRemaining = burnTicks;
                fuel.shrink(1);
                setChanged();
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
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), fuel);
            fuel = ItemStack.EMPTY;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("fuel", ItemStack.OPTIONAL_CODEC, fuel);
        output.putInt("burn_ticks_remaining", burnTicksRemaining);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuel = input.read("fuel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        burnTicksRemaining = input.getIntOr("burn_ticks_remaining", 0);
    }
}
