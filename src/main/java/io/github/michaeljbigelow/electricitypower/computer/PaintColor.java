package io.github.michaeljbigelow.electricitypower.computer;

import java.util.Locale;
import net.minecraft.world.level.material.MapColor;

/** The colors of the Paint program, in the order of its buttons. A map can show all of them exactly as they are. */
public enum PaintColor {
    BLACK(MapColor.COLOR_BLACK),
    GRAY(MapColor.COLOR_LIGHT_GRAY),
    WHITE(MapColor.SNOW),
    RED(MapColor.FIRE),
    ORANGE(MapColor.COLOR_ORANGE),
    YELLOW(MapColor.COLOR_YELLOW),
    GREEN(MapColor.PLANT),
    BLUE(MapColor.WATER),
    PURPLE(MapColor.COLOR_PURPLE),
    BROWN(MapColor.COLOR_BROWN);

    private final byte mapId;

    PaintColor(MapColor color) {
        mapId = color.getPackedId(MapColor.Brightness.HIGH);
    }

    /** The number of the color in the data of a map. */
    public byte mapId() {
        return mapId;
    }

    /** The color on the screen. */
    public int argb() {
        return MapColor.getColorFromPackedId(mapId);
    }

    /** The game has names for all of these colors already. */
    public String nameKey() {
        return "color.minecraft." + name().toLowerCase(Locale.ROOT);
    }
}
