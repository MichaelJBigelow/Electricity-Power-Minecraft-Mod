package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Keeps the chime of a Doorbell and plays it. The chime is not in the block state, because every look of the doorbell would then
 * have four times as many states.
 */
public class DoorbellBlockEntity extends PowerNodeBlockEntity {
    public static final DoorbellChime DEFAULT_CHIME = DoorbellChime.DING_DONG;
    /** Twice as far as most sounds, 32 blocks, so that it can be heard in the whole house. */
    private static final float VOLUME = 2.0F;

    private DoorbellChime chime = DEFAULT_CHIME;
    /** The game time when the chime is over. It is not saved, because the sound stops as well when somebody leaves the world. */
    private long ringsUntil;

    public DoorbellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.DOORBELL.get(), pos, state);
    }

    public DoorbellChime chime() {
        return chime;
    }

    /** The bell can ring with the new chime right away. */
    public void setChime(DoorbellChime chime) {
        this.chime = chime;
        ringsUntil = 0;
        setChanged();
    }

    /** Does nothing while the chime still plays. Otherwise somebody in a hurry would start Big Ben many times. */
    void ring() {
        if (level != null && !level.isClientSide() && level.getGameTime() >= ringsUntil) {
            ringsUntil = level.getGameTime() + chime.ticks();
            level.playSound(null, worldPosition, ModSounds.DOORBELL.get(chime).get(), SoundSource.BLOCKS, VOLUME, 1.0F);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("chime", DoorbellChime.CODEC, chime);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        chime = input.read("chime", DoorbellChime.CODEC).orElse(DEFAULT_CHIME);
    }
}
