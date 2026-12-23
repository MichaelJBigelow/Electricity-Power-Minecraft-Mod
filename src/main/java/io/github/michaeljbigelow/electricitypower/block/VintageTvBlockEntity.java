package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class VintageTvBlockEntity extends ChannelMachineBlockEntity {
    public VintageTvBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VINTAGE_TV.get(), pos, state);
    }
}
