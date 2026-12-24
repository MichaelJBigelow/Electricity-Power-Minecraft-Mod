package io.github.michaeljbigelow.electricitypower.block;

import com.mojang.serialization.Codec;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

/**
 * What a Doorbell plays. The order is that of the buttons in the dialog. {@code tools/make_doorbell_chimes.py} makes the sounds.
 */
public enum DoorbellChime implements StringRepresentable {
    /** Two metal bars. */
    DING_DONG(30),
    /** Three soft notes that go up. */
    THREE_NOTES(30),
    /** A hammer that hits a bell again and again. */
    ELECTRIC_BELL(40),
    /** The real one in London: eight notes and one stroke of the hour. */
    BIG_BEN(220);

    public static final Codec<DoorbellChime> CODEC = StringRepresentable.fromEnum(DoorbellChime::values);

    private final int ticks;

    DoorbellChime(int ticks) {
        this.ticks = ticks;
    }

    /** How many game ticks it takes until the bell can ring again. The end of the sound is so quiet that it does not matter. */
    public int ticks() {
        return ticks;
    }

    /** The file with the sound, without its folder {@code sounds} and its ending. */
    public Identifier soundFile() {
        return ElectricityPower.id("doorbell/" + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
