package io.github.michaeljbigelow.electricitypower.item;

import io.github.michaeljbigelow.electricitypower.block.VcrBlock;
import io.github.michaeljbigelow.electricitypower.tv.TvVideo;
import net.minecraft.world.item.Item;

/** A tape with a cartoon. The {@link VcrBlock} plays it. */
public class VhsTapeItem extends Item {
    private final TvVideo video;

    public VhsTapeItem(TvVideo video, Properties properties) {
        super(properties);
        this.video = video;
    }

    public TvVideo video() {
        return video;
    }
}
