package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

/** The sounds of the videos on the TV. */
public class ModSoundDefinitionsProvider extends SoundDefinitionsProvider {
    static final String TV_SUBTITLE = "subtitles.electricitypower.vintage_tv";

    public ModSoundDefinitionsProvider(PackOutput output) {
        super(output);
    }

    @Override
    public void registerSounds() {
        for (TvVideo video : TvVideo.values()) {
            // As a stream, the sound is read little by little while it plays.
            add(video.sound(), definition().subtitle(TV_SUBTITLE).with(sound(video.soundFile()).stream()));
        }
    }
}
