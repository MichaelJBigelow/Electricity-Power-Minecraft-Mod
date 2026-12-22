package io.github.michaeljbigelow.electricitypower.catalog;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.DataMapHooks;

/**
 * Decides which vanilla blocks get wired copies. Only blocks that are certain to be plain building blocks do: they have to
 * pass all automatic checks, and their class has to be in {@link #PLAIN_CLASSES}. The file
 * {@code wired_block_overrides.json} changes the decision for single blocks.
 */
public final class CatalogRules {
    /** What the tool does with a block, and why. */
    public record Decision(boolean included, String reason) {
        private static Decision include(String group) {
            return new Decision(true, group);
        }

        private static Decision exclude(String reason) {
            return new Decision(false, reason);
        }
    }

    /** Exceptions from the rules, with the reason for each. */
    public record Overrides(Map<Identifier, String> forceInclude, Map<Identifier, String> forceExclude) {
        private static final Codec<Map<Identifier, String>> REASONS = Codec.unboundedMap(Identifier.CODEC, Codec.STRING);
        private static final Codec<Overrides> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                REASONS.fieldOf("force_include").forGetter(Overrides::forceInclude),
                REASONS.fieldOf("force_exclude").forGetter(Overrides::forceExclude)
        ).apply(instance, Overrides::new));

        private static Overrides read() {
            try (InputStream file = CatalogRules.class.getResourceAsStream("/electricitypower/wired_block_overrides.json")) {
                return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)))
                        .getOrThrow();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    public static final Overrides OVERRIDES = Overrides.read();

    /** The classes of blocks that can be copied without surprises, and the group that they have in the report. */
    private static final Map<Class<? extends Block>, String> PLAIN_CLASSES = new LinkedHashMap<>();

    static {
        group("Plain blocks", Block.class);
        group("Ores: the copy drops itself and no experience", DropExperienceBlock.class, RedStoneOreBlock.class);
        group("Blocks with an orientation: the copy shows the default one",
                RotatedPillarBlock.class, HayBlock.class, GlazedTerracottaBlock.class);
        group("Blocks that fall: the copy does not", SandBlock.class, ColoredFallingBlock.class, ConcretePowderBlock.class);
        group("Blocks that change over time: the copy does not",
                WeatheringCopperFullBlock.class, CoralBlock.class, IceBlock.class);
        group("Natural blocks that spread, grow or make effects: the copy does not",
                AmethystBlock.class, BonemealableFeaturePlacerBlock.class, CryingObsidianBlock.class, HugeMushroomBlock.class,
                MyceliumBlock.class, NetherrackBlock.class, NyliumBlock.class, PumpkinBlock.class, RootedDirtBlock.class,
                SnowyBlock.class);
        group("Blocks that one can see through",
                HalfTransparentBlock.class, TransparentBlock.class, StainedGlassBlock.class, TintedGlassBlock.class,
                WaterloggedTransparentBlock.class, WeatheringCopperGrateBlock.class, MangroveRootsBlock.class);
    }

    private CatalogRules() {
    }

    @SafeVarargs
    private static void group(String name, Class<? extends Block>... classes) {
        for (Class<? extends Block> plainClass : classes) {
            PLAIN_CLASSES.put(plainClass, name);
        }
    }

    /** Whether the collision box of the block is a full cube in all of its states. */
    public static boolean isAlwaysFull(Block block) {
        return block.getStateDefinition().getPossibleStates().stream().allMatch(CatalogRules::isFull);
    }

    /** Whether the collision box of the block is a full cube in at least one of its states. */
    public static boolean isSometimesFull(Block block) {
        return block.getStateDefinition().getPossibleStates().stream().anyMatch(CatalogRules::isFull);
    }

    private static boolean isFull(BlockState state) {
        return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** The checks that no block in the catalog may fail, not even with an override. Returns what is wrong. */
    public static Optional<String> failedCheck(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
            return Optional.of("not a vanilla block");
        }
        if (block.asItem() == Items.AIR || !BuiltInRegistries.ITEM.getKey(block.asItem()).equals(id)) {
            return Optional.of("has no item");
        }
        if (!isAlwaysFull(block)) {
            return Optional.of("is not a full cube in every state");
        }
        if (block.getStateDefinition().getPossibleStates().stream().anyMatch(BlockState::hasBlockEntity)) {
            return Optional.of("has a block entity");
        }
        if (block.getStateDefinition().getPossibleStates().stream().anyMatch(state -> state.getRenderShape() != RenderShape.MODEL)) {
            return Optional.of("is not drawn as a normal model");
        }
        return Optional.empty();
    }

    /** The decision for a block. Whether its model can be copied is not part of it. */
    public static Decision decide(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        Optional<String> failedCheck = failedCheck(block);
        if (failedCheck.isPresent()) {
            return Decision.exclude(failedCheck.get());
        }
        String reason = OVERRIDES.forceExclude().get(id);
        if (reason != null) {
            return Decision.exclude("override: " + reason);
        }
        reason = OVERRIDES.forceInclude().get(id);
        if (reason != null) {
            return Decision.include("Overrides: " + reason);
        }
        if (DataMapHooks.getBlockUnwaxed(block) != null) {
            return Decision.exclude("looks the same without the wax");
        }
        String group = PLAIN_CLASSES.get(block.getClass());
        return group == null
                ? Decision.exclude("has a behaviour of its own (`" + block.getClass().getSimpleName() + "`)") : Decision.include(group);
    }
}
