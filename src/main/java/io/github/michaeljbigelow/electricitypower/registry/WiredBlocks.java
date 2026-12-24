package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CornerWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.DoorbellBlock;
import io.github.michaeljbigelow.electricitypower.block.FacadeBlock;
import io.github.michaeljbigelow.electricitypower.block.JunctionWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.OutletBlock;
import io.github.michaeljbigelow.electricitypower.block.StraightWiringBlock;
import io.github.michaeljbigelow.electricitypower.block.SwitchBlock;
import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.item.WiredBlockItem;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * Copies of vanilla blocks with a wire inside: a straight one, a corner, a junction, an outlet, a switch and a doorbell for
 * each block in the catalog {@code wired_blocks.json}. The mod never looks at the block registry to find out which blocks to
 * copy, so the ids stay the same no matter which other mods there are.
 */
public final class WiredBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ElectricityPower.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ElectricityPower.MOD_ID);

    // The names contain the name of the vanilla block, which is already translated.
    public static final String STRAIGHT_NAME_KEY = "block.electricitypower.wired_straight";
    public static final String CORNER_NAME_KEY = "block.electricitypower.wired_corner";
    public static final String JUNCTION_NAME_KEY = "block.electricitypower.wired_junction";
    public static final String OUTLET_NAME_KEY = "block.electricitypower.wired_outlet";
    public static final String SWITCH_NAME_KEY = "block.electricitypower.wired_switch";
    public static final String DOORBELL_NAME_KEY = "block.electricitypower.wired_doorbell";

    /** What a wired copy does. */
    public enum Kind {
        STRAIGHT, CORNER, JUNCTION, OUTLET, SWITCH, DOORBELL;

        /** The kind of a block that can get a different facade, or null for all other blocks. */
        public static @Nullable Kind of(Block block) {
            // These three can get one even if they are not a copy yet, because they are full blocks anyway.
            if (block instanceof OutletBlock) {
                return OUTLET;
            }
            if (block instanceof SwitchBlock) {
                return SWITCH;
            }
            if (block instanceof DoorbellBlock) {
                return DOORBELL;
            }
            if (!(block instanceof WiringBlock wire) || wire.original() == null) {
                return null;
            }
            return wire instanceof CornerWiringBlock ? CORNER : wire instanceof JunctionWiringBlock ? JUNCTION : STRAIGHT;
        }
    }

    /** A wired copy and the item that places it. */
    public record Copy<B extends FacadeBlock>(DeferredBlock<B> block, DeferredItem<BlockItem> item) {
    }

    /** The wired copies of one vanilla block. */
    public record Copies(WiredBlockEntry entry, Copy<StraightWiringBlock> straight, Copy<CornerWiringBlock> corner,
            Copy<JunctionWiringBlock> junction, Copy<OutletBlock> outlet, Copy<SwitchBlock> toggle,
            Copy<DoorbellBlock> doorbell) {
        public List<Copy<? extends FacadeBlock>> all() {
            return List.of(straight, corner, junction, outlet, toggle, doorbell);
        }

        public Copy<? extends FacadeBlock> get(Kind kind) {
            return switch (kind) {
                case STRAIGHT -> straight;
                case CORNER -> corner;
                case JUNCTION -> junction;
                case OUTLET -> outlet;
                case SWITCH -> toggle;
                case DOORBELL -> doorbell;
            };
        }

        /** The vanilla block that they look like. */
        public Block original() {
            return WiredBlocks.original(entry.source()).getBlock();
        }

        /**
         * A placed block with this facade instead of its own. It stays the same kind of block and keeps its state, such as the
         * sides that it connects.
         *
         * @return null if the block cannot have a facade
         */
        public @Nullable BlockState applyTo(BlockState state) {
            Kind kind = Kind.of(state.getBlock());
            return kind == null ? null : get(kind).block().get().withPropertiesOf(state);
        }
    }

    /** All wired copies, in the order of the catalog. */
    public static final List<Copies> ALL = WiredBlockEntry.readCatalog().stream().map(WiredBlocks::register).toList();

    private static final Map<Identifier, Copies> BY_SOURCE =
            ALL.stream().collect(Collectors.toMap(copies -> copies.entry().source(), Function.identity()));

    private WiredBlocks() {
    }

    /** The copies of a vanilla block, or null if there are none. */
    public static @Nullable Copies of(Identifier source) {
        return BY_SOURCE.get(source);
    }

    private static Copies register(WiredBlockEntry entry) {
        String name = "wired_" + entry.source().getPath();
        return new Copies(entry,
                register(entry.source(), name, STRAIGHT_NAME_KEY, wiring(StraightWiringBlock::new)),
                register(entry.source(), name + "_corner", CORNER_NAME_KEY, wiring(CornerWiringBlock::new)),
                register(entry.source(), name + "_junction", JUNCTION_NAME_KEY, wiring(JunctionWiringBlock::new)),
                register(entry.source(), name + "_outlet", OUTLET_NAME_KEY, OutletBlock::new),
                register(entry.source(), name + "_switch", SWITCH_NAME_KEY, SwitchBlock::new),
                register(entry.source(), name + "_doorbell", DOORBELL_NAME_KEY, DoorbellBlock::new));
    }

    private static <B extends WiringBlock> BiFunction<BlockState, BlockBehaviour.Properties, B> wiring(
            BiFunction<WiringBlock.Form, BlockBehaviour.Properties, B> factory) {
        return (original, properties) -> factory.apply(WiringBlock.Form.copyOf(original), properties);
    }

    private static <B extends FacadeBlock> Copy<B> register(
            Identifier source, String name, String nameKey, BiFunction<BlockState, BlockBehaviour.Properties, B> factory) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name,
                properties -> factory.apply(original(source), properties),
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
