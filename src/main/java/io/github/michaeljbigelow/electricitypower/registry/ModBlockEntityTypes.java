package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entity types: the extra per-block data and logic behind blocks that need more than a block state. */
public final class ModBlockEntityTypes {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ElectricityPower.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PowerNodeBlockEntity>> POWER_NODE =
            BLOCK_ENTITY_TYPES.register("power_node",
                    () -> new BlockEntityType<>(PowerNodeBlockEntity::new, ModBlocks.withPowerNodeBlockEntity()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoalGeneratorBlockEntity>> COAL_GENERATOR =
            BLOCK_ENTITY_TYPES.register("coal_generator",
                    () -> new BlockEntityType<>(CoalGeneratorBlockEntity::new, Set.of(ModBlocks.COAL_GENERATOR.get())));

    private ModBlockEntityTypes() {
    }
}
