package io.github.michaeljbigelow.electricitypower.wiring;

import io.github.michaeljbigelow.electricitypower.block.WiringBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A side of a block that a player has picked with the Wire Tool. A line of wires starts or ends there.
 *
 * @param block the block that the line leads to
 * @param side the side of that block with the wire
 */
public record WireEnd(GlobalPos block, Direction side) {
    public static final StreamCodec<ByteBuf, WireEnd> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, WireEnd::block, Direction.STREAM_CODEC, WireEnd::side, WireEnd::new);

    /**
     * Works out what a player means who clicks a block.
     *
     * <p>The sides of a thin wire are hard to hit, so a click anywhere on it means its open end. Grass and the like make room for
     * a wire, so a click on them means the ground below.
     */
    public static WireEnd clicked(Level level, BlockPos pos, Direction side, Vec3 location) {
        BlockState state = level.getBlockState(pos);
        if (state.canBeReplaced()) {
            return new WireEnd(GlobalPos.of(level.dimension(), pos.below()), Direction.UP);
        }
        Direction picked = side;
        if (state.getBlock() instanceof WiringBlock wire && !wire.form().isFullBlock()) {
            NodeDescriptor node = wire.describeNode(state);
            int connected = node.inputs() | node.outputs();
            if ((connected & Faces.mask(side)) == 0) {
                Vec3 fromCenter = location.subtract(Vec3.atCenterOf(pos));
                picked = Faces.directions(connected).stream()
                        .filter(end -> level.getBlockState(pos.relative(end)).canBeReplaced())
                        .max(Comparator.comparingDouble(end -> fromCenter.dot(end.getUnitVec3())))
                        .orElse(side);
            }
        }
        return new WireEnd(GlobalPos.of(level.dimension(), pos.immutable()), picked);
    }

    public boolean isIn(Level level) {
        return block.dimension() == level.dimension();
    }

    /** Where the wire next to the picked side goes. */
    public BlockPos wirePos() {
        return block.pos().relative(side);
    }
}
