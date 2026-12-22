package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CoalGeneratorBlock;
import io.github.michaeljbigelow.electricitypower.block.CreativePowerSourceBlock;
import io.github.michaeljbigelow.electricitypower.block.WireBlock;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every block the mod adds. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);

    public static final DeferredBlock<WireBlock> WIRE = BLOCKS.registerBlock("wire", WireBlock::new, ModBlocks::wire);

    public static final DeferredBlock<CoalGeneratorBlock> COAL_GENERATOR = BLOCKS.registerBlock(
            "coal_generator", CoalGeneratorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL)
                    .lightLevel(state -> state.getValue(CoalGeneratorBlock.LIT) ? 13 : 0));

    /** Endless power for testing. It has no recipe. */
    public static final DeferredBlock<CreativePowerSourceBlock> CREATIVE_POWER_SOURCE = BLOCKS.registerBlock(
            "creative_power_source", CreativePowerSourceBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(BlockSoundSets.METAL));

    /**
     * Every block that makes power or reacts to it has to be listed here, unless it has a block entity type of its own.
     * See {@link PowerNodeBlockEntity}.
     */
    static Set<Block> withPowerNodeBlockEntity() {
        return Set.of(CREATIVE_POWER_SOURCE.get());
    }

    private static BlockBehaviour.Properties wire() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.2F).sound(BlockSoundSets.WOOL)
                .noOcclusion();
    }

    private ModBlocks() {
    }
}
