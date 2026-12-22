package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.item.WiredBlockItem;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Copies of vanilla blocks with a wire inside: a straight one, a corner and a junction for each block in the catalog
 * {@code wired_blocks.json}. The mod never looks at the block registry to find out which blocks to copy, so the ids stay
 * the same no matter which other mods there are.
 */
public final class WiredBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ElectricityPower.MOD_ID);

    // The names contain the name of the vanilla block, which is already translated.
    public static final String STRAIGHT_NAME_KEY = "block.electricitypower.wired_straight";
    public static final String CORNER_NAME_KEY = "block.electricitypower.wired_corner";
    public static final String JUNCTION_NAME_KEY = "block.electricitypower.wired_junction";

    /** A wired copy and the item that places it. */
    public record Copy<B extends WiringBlock>(DeferredBlock<B> block, DeferredItem<BlockItem> item) {
    }

    /** The three wired copies of one vanilla block. */
    public record Copies(
            WiredBlockEntry entry, Copy<StraightWiringBlock> straight, Copy<CornerWiringBlock> corner, Copy<JunctionWiringBlock> junction) {
        public List<Copy<? extends WiringBlock>> all() {
            return List.of(straight, corner, junction);
        }
    }

    /** All wired copies, in the order of the catalog. */
    public static final List<Copies> ALL = WiredBlockEntry.readCatalog().stream().map(WiredBlocks::register).toList();

    private WiredBlocks() {
    }

    private static Copies register(WiredBlockEntry entry) {
        String name = "wired_" + entry.source().getPath();
        return new Copies(entry,
                register(entry.source(), name, STRAIGHT_NAME_KEY, StraightWiringBlock::new),
                register(entry.source(), name + "_corner", CORNER_NAME_KEY, CornerWiringBlock::new),
                register(entry.source(), name + "_junction", JUNCTION_NAME_KEY, JunctionWiringBlock::new));
    }

    private static <B extends WiringBlock> Copy<B> register(
            Identifier source, String name, String nameKey, BiFunction<WiringBlock.Form, BlockBehaviour.Properties, B> factory) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name,
                properties -> factory.apply(WiringBlock.Form.copyOf(original(source)), properties),
                () -> copyProperties(original(source))
                        .overrideDescription(nameKey)
                        // The copy has its own loot table, not the one of the original.
                        .overrideLootTable(Optional.of(ResourceKey.create(Registries.LOOT_TABLE, ElectricityPower.id("blocks/" + name)))));
        DeferredItem<BlockItem> item = ITEMS.registerItem(name, properties -> new WiredBlockItem(block.get(), properties),
                () -> new Item.Properties().overrideDescription(nameKey));
        return new Copy<>(block, item);
    }

    private static BlockState original(Identifier source) {
        if (!BuiltInRegistries.BLOCK.containsKey(source)) {
            throw new IllegalStateException("The catalog of wired blocks contains an unknown block: " + source);
        }
        return BuiltInRegistries.BLOCK.getValue(source).defaultBlockState();
    }

    /**
     * The properties of the vanilla block in its default state. Some of them are functions that look at properties of the
     * vanilla block, for example at the axis of a log. A wired copy does not have those, so always ask the original state.
     */
    private static BlockBehaviour.Properties copyProperties(BlockState original) {
        MapColor mapColor = original.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        int light = original.getLightEmission();
        return BlockBehaviour.Properties.ofFullCopy(original.getBlock())
                .mapColor(mapColor)
                .lightLevel(state -> light)
                .isValidSpawn((state, level, pos, type) -> original.isValidSpawn(level, pos, type))
                .isRedstoneConductor((state, level, pos) -> original.isRedstoneConductor(level, pos))
                .isSuffocating((state, level, pos) -> original.isSuffocating(level, pos))
                .isViewBlocking((state, level, pos, box) -> original.isViewBlocking(level, pos, box))
                .postProcess((state, level, pos) -> original.getPostProcessPos(level, pos))
                .emissiveRendering(state -> original.emissiveRendering());
    }
}
