package io.github.michaeljbigelow.electricitypower.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What an Electric Fireplace shows while it is on. The order is that of the buttons in the dialog. */
public enum FireplaceStyle implements StringRepresentable {
    /** Moving flames above logs. */
    FLAMES,
    /** A red glow behind a black grid. */
    GRID;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
