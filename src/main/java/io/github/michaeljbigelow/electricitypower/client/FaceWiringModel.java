package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.FacadeBlock;
import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.FaceWiring;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.quad.MutableQuad;
import org.jspecify.annotations.Nullable;

/**
 * Shows what players have changed with the Config Tool: it replaces the square markers on the faces of a block. A block that
 * nobody has changed looks exactly like its own model.
 */
public final class FaceWiringModel extends DelegateBlockStateModel {
    /** The end of the name of a texture that is the same as another one, but without the marker. */
    private static final String BLANK_SUFFIX = "_blank";

    /** The textures that all models share. */
    private record Textures(Map<FaceSetting, Material.Baked> markers, Set<Identifier> markerNames,
            Map<Identifier, Material.Baked> blanks) {
        static Textures create(SpriteLoader.Preparations atlas) {
            Map<FaceSetting, Material.Baked> markers = new EnumMap<>(FaceSetting.class);
            // The same scheme as in WiringModels
            markers.put(FaceSetting.BOTH, marker(atlas, "marker_copper"));
            markers.put(FaceSetting.INPUT, marker(atlas, "marker_copper_black"));
            markers.put(FaceSetting.OUTPUT, marker(atlas, "marker_copper_white"));
            Map<Identifier, Material.Baked> blanks = new HashMap<>();
            atlas.regions().forEach((name, sprite) -> {
                if (name.getNamespace().equals(ElectricityPower.MOD_ID) && name.getPath().endsWith(BLANK_SUFFIX)) {
                    String path = name.getPath();
                    blanks.put(name.withPath(path.substring(0, path.length() - BLANK_SUFFIX.length())), new Material.Baked(sprite, false));
                }
            });
            Set<Identifier> names = Set.of(ElectricityPower.id("block/marker_copper"),
                    ElectricityPower.id("block/marker_copper_black"), ElectricityPower.id("block/marker_copper_white"));
            return new Textures(markers, names, blanks);
        }

        private static Material.Baked marker(SpriteLoader.Preparations atlas, String name) {
            TextureAtlasSprite sprite = atlas.getSprite(ElectricityPower.id("block/" + name));
            return new Material.Baked(sprite == null ? atlas.missing() : sprite, false);
        }
    }

    /** What makes one look different from another. */
    private record GeometryKey(Object original, FaceWiring wiring) {
    }

    private final Textures textures;
    private final boolean isTranslucent;

    private FaceWiringModel(BlockStateModel original, Textures textures, boolean isTranslucent) {
        super(original);
        this.textures = textures;
        this.isTranslucent = isTranslucent;
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FaceWiringModel::wrapModels);
    }

    private static void wrapModels(ModelEvent.ModifyBakingResult event) {
        Textures textures = Textures.create(event.getBlockAtlasPreparations());
        event.getBakingResult().blockStateModels().replaceAll((state, model) -> {
            if (!(state.getBlock() instanceof PowerNode node) || !node.isConfigurable(state)) {
                return model;
            }
            // The game draws translucent faces last, so ice would cover a normal marker.
            boolean isTranslucent = state.getBlock() instanceof FacadeBlock copy && copy.original() != null
                    && copy.original().getBlock() instanceof HalfTransparentBlock;
            return new FaceWiringModel(model, textures, isTranslucent);
        });
    }

    /** Only what the block can have. The position may be a made-up one, for example of a block that somebody holds. */
    private static FaceWiring wiringAt(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        FaceWiring wiring = FaceWirings.onClient(pos);
        if (wiring.isDefault() || !(state.getBlock() instanceof PowerNode node) || level.getBlockState(pos) != state) {
            return FaceWiring.DEFAULT;
        }
        return wiring.onlyWhere(face -> node.faceOptions(state, Faces.direction(face)));
    }

    @Override
    public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        Object original = delegate.createGeometryKey(level, pos, state, random);
        FaceWiring wiring = wiringAt(level, pos, state);
        return original == null || wiring.isDefault() ? original : new GeometryKey(original, wiring);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        FaceWiring wiring = wiringAt(level, pos, state);
        if (wiring.isDefault()) {
            super.collectParts(level, pos, state, random, parts);
            return;
        }
        List<BlockStateModelPart> originals = new ArrayList<>();
        super.collectParts(level, pos, state, random, originals);
        originals.forEach(original -> parts.add(new WithoutMarkers(original, wiring, textures)));
        parts.add(new Markers(markers(wiring), super.particleMaterial(level, pos, state), isTranslucent));
    }

    /** A flat square for each face that has a new marker. */
    private Map<Direction, List<BakedQuad>> markers(FaceWiring wiring) {
        Map<Direction, List<BakedQuad>> quads = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            FaceSetting setting = wiring.get(Faces.face(side));
            if (setting != null && setting != FaceSetting.DISABLED) {
                Material.Baked marker = textures.markers.get(setting);
                quads.put(side, List.of(new MutableQuad().setFullCubeFace(side)
                        .setSprite(new Material.Baked(marker.sprite(), isTranslucent)).bakeUvsFromPosition().toBakedQuad()));
            }
        }
        return quads;
    }

    /** A part of the original model without the markers on the faces that were changed. */
    private record WithoutMarkers(BlockStateModelPart original, FaceWiring wiring, Textures textures) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            List<BakedQuad> quads = original.getQuads(direction);
            if (quads.stream().noneMatch(this::hasMarker)) {
                return quads;
            }
            List<BakedQuad> changed = new ArrayList<>();
            for (BakedQuad quad : quads) {
                Identifier texture = textureOf(quad);
                if (!hasMarker(quad)) {
                    changed.add(quad);
                } else if (textures.blanks.containsKey(texture)) {
                    changed.add(new MutableQuad().setFrom(quad).setSpriteAndMoveUv(textures.blanks.get(texture)).toBakedQuad());
                }
            }
            return changed;
        }

        private static Identifier textureOf(BakedQuad quad) {
            return quad.materialInfo().sprite().contents().name();
        }

        private boolean hasMarker(BakedQuad quad) {
            Identifier texture = textureOf(quad);
            return wiring.get(Faces.face(quad.direction())) != null
                    && (textures.markerNames.contains(texture) || textures.blanks.containsKey(texture));
        }

        @Override
        @Deprecated
        public boolean useAmbientOcclusion() {
            return original.useAmbientOcclusion();
        }

        @Override
        public TriState ambientOcclusion() {
            return original.ambientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return original.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return original.materialFlags();
        }
    }

    private record Markers(Map<Direction, List<BakedQuad>> quads, Material.Baked particleMaterial, boolean isTranslucent)
            implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction direction) {
            return direction == null ? List.of() : quads.getOrDefault(direction, List.of());
        }

        @Override
        @Deprecated
        public boolean useAmbientOcclusion() {
            return true;
        }

        @Override
        public int materialFlags() {
            return isTranslucent ? BakedQuad.FLAG_TRANSLUCENT : 0;
        }
    }
}
