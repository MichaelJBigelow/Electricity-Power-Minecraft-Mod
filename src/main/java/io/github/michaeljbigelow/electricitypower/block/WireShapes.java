package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.core.Face;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Outlines of thin wires: an arm from the centre to each connected side, with a round cap at the end. */
final class WireShapes {
    /** The outline for every set of faces. */
    private static final VoxelShape[] SHAPES = new VoxelShape[Face.ALL + 1];

    static {
        Map<Direction, VoxelShape> arms = Shapes.rotateAll(Shapes.or(Block.box(6, 6, 0, 10, 10, 10), Block.box(4, 4, 0, 12, 12, 2)));
        VoxelShape center = Block.box(6, 6, 6, 10, 10, 10);
        for (int faces = 0; faces < SHAPES.length; faces++) {
            VoxelShape shape = center;
            for (Direction direction : Faces.directions(faces)) {
                shape = Shapes.or(shape, arms.get(direction));
            }
            SHAPES[faces] = shape;
        }
    }

    private WireShapes() {
    }

    static VoxelShape get(int faces) {
        return SHAPES[faces];
    }
}
