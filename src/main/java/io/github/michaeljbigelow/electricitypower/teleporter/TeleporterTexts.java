package io.github.michaeljbigelow.electricitypower.teleporter;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

/** How a player sees which Teleporter is which. Its coordinates identify it, and the dimension if it is a different one. */
public final class TeleporterTexts {
    /** The first %s are the coordinates, and the second is the dimension. */
    public static final String IN_DIMENSION_KEY = "container.electricitypower.teleporter.in_dimension";

    private TeleporterTexts() {
    }

    public static String dimensionKey(ResourceKey<Level> dimension) {
        return Util.makeDescriptionId("dimension", dimension.identifier());
    }

    /** Dimensions of other mods may have no name in the language file. */
    private static Component dimension(ResourceKey<Level> dimension) {
        return Component.translatableWithFallback(dimensionKey(dimension),
                dimension.identifier().getPath().replace('_', ' ').toLowerCase(Locale.ROOT));
    }

    public static Component coordinates(BlockPos pos) {
        return Component.literal(pos.toShortString());
    }

    /** @param from the dimension that the player is in */
    public static Component place(GlobalPos place, ResourceKey<Level> from) {
        Component coordinates = coordinates(place.pos());
        return place.dimension().equals(from) ? coordinates
                : Component.translatable(IN_DIMENSION_KEY, coordinates, dimension(place.dimension()));
    }
}
