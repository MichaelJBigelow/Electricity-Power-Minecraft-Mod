package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.menu.MicrowaveMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Cooks the same food as a furnace with the same result, and rotten flesh. It starts by itself, like a furnace. */
public class MicrowaveBlockEntity extends MachineBlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int RESULT_SLOT = 1;
    public static final int SLOTS = 2;
    /** Game ticks for one item. A furnace needs 200, a smoker 100. */
    public static final int COOKING_TICKS = 100;

    private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> furnaceRecipes =
            RecipeManager.createCheck(RecipeType.SMELTING);
    private int cookingTicks;

    public MicrowaveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.MICROWAVE.get(), pos, state, SLOTS);
    }

    /**
     * Whether the item can be cooked. Apart from rotten flesh, that is everything that a furnace can cook and that is
     * food. Kelp only becomes food by cooking it, but it belongs in a smoker, and that only takes food.
     */
    public static boolean accepts(RecipeAccess recipes, ItemStack stack) {
        return stack.is(Items.ROTTEN_FLESH) || recipes.propertySet(RecipePropertySet.FURNACE_INPUT).test(stack)
                && (stack.has(DataComponents.FOOD) || recipes.propertySet(RecipePropertySet.SMOKER_INPUT).test(stack));
    }

    /** What the item becomes, or an empty stack if it cannot be cooked. */
    public ItemStack cook(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty() || !accepts(level.recipeAccess(), stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.is(Items.ROTTEN_FLESH)) {
            return new ItemStack(ModItems.ZOMBIE_JERKY.get());
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        return furnaceRecipes.getRecipeFor(input, level).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private boolean hasRoomFor(ItemStack result) {
        ItemStack present = getItem(RESULT_SLOT);
        return present.isEmpty() || ItemStack.isSameItemSameComponents(present, result)
                && present.getCount() + result.getCount() <= getMaxStackSize(present);
    }

    @Override
    protected boolean hasWork(ServerLevel level) {
        ItemStack result = cook(level, getItem(INPUT_SLOT));
        boolean hasWork = !result.isEmpty() && hasRoomFor(result);
        if (!hasWork && cookingTicks != 0) {
            cookingTicks = 0;
            setChanged();
        }
        return hasWork;
    }

    @Override
    protected void work(ServerLevel level) {
        if (++cookingTicks >= COOKING_TICKS) {
            cookingTicks = 0;
            ItemStack input = getItem(INPUT_SLOT);
            ItemStack result = cook(level, input);
            ItemStack present = getItem(RESULT_SLOT);
            if (present.isEmpty()) {
                setItem(RESULT_SLOT, result);
            } else {
                present.grow(result.getCount());
            }
            input.shrink(1);
        }
    }

    @Override
    protected float progress() {
        return (float) cookingTicks / COOKING_TICKS;
    }

    /** Starts from the beginning when something else is put in. */
    @Override
    public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        if (slot == INPUT_SLOT && !ItemStack.isSameItemSameComponents(getItem(INPUT_SLOT), stack)) {
            cookingTicks = 0;
        }
        super.setItem(slot, stack, insideTransaction);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && level != null && accepts(level.recipeAccess(), stack);
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot == RESULT_SLOT;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new MicrowaveMenu(containerId, inventory, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("cooking_ticks", cookingTicks);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        cookingTicks = input.getIntOr("cooking_ticks", 0);
    }
}
