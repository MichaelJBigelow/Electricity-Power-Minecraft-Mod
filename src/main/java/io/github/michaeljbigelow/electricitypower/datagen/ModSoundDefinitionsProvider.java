package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

/** The sounds of the videos on the TV and of the programs on the radio. */
public class ModSoundDefinitionsProvider extends SoundDefinitionsProvider {
    static final String TV_SUBTITLE = "subtitles.electricitypower.vintage_tv";
    static final String RADIO_SUBTITLE = "subtitles.electricitypower.vintage_radio";

    public ModSoundDefinitionsProvider(PackOutput output) {
        super(output);
    }

    @Override
    public void registerSounds() {
        for (TvVideo video : TvVideo.values()) {
            // As a stream, the sound is read little by little while it plays.
            add(video.sound(), definition().subtitle(TV_SUBTITLE).with(sound(video.soundFile()).stream()));
        }
        for (RadioProgram program : RadioProgram.values()) {
            add(program.sound(), definition().subtitle(RADIO_SUBTITLE).with(sound(program.soundFile()).stream()));
        }
    }
}
