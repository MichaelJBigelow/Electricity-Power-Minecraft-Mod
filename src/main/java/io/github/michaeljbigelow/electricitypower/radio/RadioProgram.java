package io.github.michaeljbigelow.electricitypower.radio;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.ChannelMachineBlock;
import net.minecraft.resources.Identifier;

/**
 * What the Vintage Radio plays, in the order of the channels. {@code tools/convert_radio_recording.py} makes the files.
 * docs/blocks.md says where the recordings come from.
 */
public enum RadioProgram {
    NIGHT_HAWK_BLUES("night_hawk_blues", 173),
    TUNING_IN_ON_THE_RADIO("tuning_in_on_the_radio", 198),
    BABE_RUTHS_HOME_RUN_STORY("babe_ruths_home_run_story", 191),
    NIGHT_BEFORE_CHRISTMAS("night_before_christmas", 406),
    RHAPSODY_IN_BLUE("rhapsody_in_blue", 535),
    AMERICANISM("americanism", 256),
    STORY_OF_PETER_RABBIT("story_of_peter_rabbit", 210),
    BARNEY_GOOGLE("barney_google", 182),
    LEAGUE_OF_NATIONS("league_of_nations", 272),
    TURN_ON_YOUR_RADIO("turn_on_your_radio", 194);

    private final String name;
    private final int seconds;

    RadioProgram(String name, int seconds) {
        this.name = name;
        this.seconds = seconds;
    }

    /** @param channel from 1 to {@link ChannelMachineBlock#CHANNELS} */
    public static RadioProgram onChannel(int channel) {
        return values()[channel - 1];
    }

    /** The exact length of the recording. */
    public int seconds() {
        return seconds;
    }

    public String titleKey() {
        return "radio.electricitypower." + name;
    }

    /** The name of the sound in sounds.json. */
    public Identifier sound() {
        return ElectricityPower.id("radio." + name);
    }

    /** The file with the sound, without the folder "sounds" and the ending. */
    public Identifier soundFile() {
        return ElectricityPower.id("radio/" + name);
    }
}
