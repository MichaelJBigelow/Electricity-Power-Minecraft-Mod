package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.DoorbellChime;
import io.github.michaeljbigelow.electricitypower.client.RobotSound;
import io.github.michaeljbigelow.electricitypower.radio.RadioProgram;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.data.PackOutput;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.common.data.SoundDefinition;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

/** The sounds of the videos on the TV, of the programs on the radio, of the robots and of the doorbell. */
public class ModSoundDefinitionsProvider extends SoundDefinitionsProvider {
    static final String TV_SUBTITLE = "subtitles.electricitypower.vintage_tv";
    static final String RADIO_SUBTITLE = "subtitles.electricitypower.vintage_radio";
    static final String MOWER_SUBTITLE = "subtitles.electricitypower.robot_lawnmower";
    static final String VACUUM_SUBTITLE = "subtitles.electricitypower.robotic_vacuum";
    static final String DOORBELL_SUBTITLE = "subtitles.electricitypower.doorbell";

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
        // The hum of a bee, which RobotSound plays lower.
        add(RobotSound.LAWNMOWER, definition().subtitle(MOWER_SUBTITLE)
                .with(sound(SoundEvents.BEE_LOOP.location(), SoundDefinition.SoundType.EVENT)));
        // The air that rushes past somebody who flies.
        add(RobotSound.VACUUM, definition().subtitle(VACUUM_SUBTITLE)
                .with(sound(SoundEvents.ELYTRA_FLYING.location(), SoundDefinition.SoundType.EVENT)));
        for (DoorbellChime chime : DoorbellChime.values()) {
            add(ModSounds.DOORBELL.get(chime), definition().subtitle(DOORBELL_SUBTITLE).with(sound(chime.soundFile())));
        }
    }
}
