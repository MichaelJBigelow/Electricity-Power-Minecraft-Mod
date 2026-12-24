package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.teleporter.TeleporterDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the name of a Teleporter and where it leads to. What tells it apart from all others is its place. It also takes care that
 * the {@link TeleporterDirectory} knows about it.
 */
public class TeleporterBlockEntity extends PowerNodeBlockEntity {
    public static final int MAX_NAME_LENGTH = 32;

    /** Empty if nobody has given it a name. */
    private String name = "";
    private @Nullable GlobalPos destination;

    public TeleporterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.TELEPORTER.get(), pos, state);
    }

    public String name() {
        return name;
    }

    /** Where it leads to, or null if nobody has chosen that yet. There may be no Teleporter any more. */
    public @Nullable GlobalPos destination() {
        return destination;
    }

    public void setName(String name) {
        this.name = cleanName(name);
        setChanged();
        addToDirectory();
    }

    public void setDestination(@Nullable GlobalPos destination) {
        this.destination = destination;
        setChanged();
    }

    /** Without anything that a player cannot type, and not too long. */
    private static String cleanName(String name) {
        String clean = StringUtil.filterText(name).strip();
        return StringUtil.truncateStringIfNecessary(clean, MAX_NAME_LENGTH, false).strip();
    }

    private void addToDirectory() {
        if (level instanceof ServerLevel serverLevel) {
            TeleporterDirectory.get(serverLevel.getServer()).put(GlobalPos.of(serverLevel.dimension(), worldPosition), name);
        }
    }

    /** Called when the block was placed, and when its chunk was loaded. So the directory finds out about copies as well. */
    @Override
    public void onLoad() {
        super.onLoad();
        addToDirectory();
    }

    /** Called when the block was removed, but not when its chunk was unloaded. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel serverLevel) {
            TeleporterDirectory.get(serverLevel.getServer()).remove(GlobalPos.of(serverLevel.dimension(), pos));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!name.isEmpty()) {
            output.putString("name", name);
        }
        output.storeNullable("destination", GlobalPos.CODEC, destination);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        name = cleanName(input.getStringOr("name", ""));
        destination = input.read("destination", GlobalPos.CODEC).orElse(null);
    }
}
