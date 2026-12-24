package io.github.michaeljbigelow.electricitypower.teleporter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Where all Teleporters of the world are, in every dimension, and what they are called. The dialog lists them, also those in
 * chunks that are not loaded. The names are copies: {@code TeleporterBlockEntity} has the original.
 */
public final class TeleporterDirectory extends SavedData {
    /** @param name empty if nobody has given it a name */
    public record Entry(GlobalPos place, String name) {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.MAP_CODEC.forGetter(Entry::place),
                Codec.STRING.optionalFieldOf("name", "").forGetter(Entry::name)).apply(instance, Entry::new));
    }

    public static final Codec<TeleporterDirectory> CODEC = Entry.CODEC.listOf().fieldOf("teleporters").codec()
            .xmap(TeleporterDirectory::new, TeleporterDirectory::entries);
    private static final SavedDataType<TeleporterDirectory> TYPE =
            new SavedDataType<>(ElectricityPower.id("teleporters"), TeleporterDirectory::new, CODEC);

    private final Map<GlobalPos, String> names = new HashMap<>();

    public TeleporterDirectory() {
    }

    private TeleporterDirectory(List<Entry> entries) {
        entries.forEach(entry -> names.put(entry.place, entry.name));
    }

    public static TeleporterDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public List<Entry> entries() {
        return names.entrySet().stream().map(entry -> new Entry(entry.getKey(), entry.getValue())).toList();
    }

    /** Adds a Teleporter, or changes its name. */
    public void put(GlobalPos place, String name) {
        if (!name.equals(names.put(place, name))) {
            setDirty();
        }
    }

    public void remove(GlobalPos place) {
        if (names.remove(place) != null) {
            setDirty();
        }
    }
}
