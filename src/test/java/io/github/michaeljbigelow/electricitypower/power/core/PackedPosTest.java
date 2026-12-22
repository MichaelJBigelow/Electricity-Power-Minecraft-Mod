package io.github.michaeljbigelow.electricitypower.power.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class PackedPosTest {
    @Test
    void unpacksWhatWasPacked() {
        int[] horizontal = {0, 1, -1, 29_999_999, -29_999_999};
        int[] vertical = {0, 1, -1, -64, 319, 2031, -2032};
        for (int x : horizontal) {
            for (int z : horizontal) {
                for (int y : vertical) {
                    long pos = PackedPos.pack(x, y, z);
                    assertEquals(x, PackedPos.x(pos));
                    assertEquals(y, PackedPos.y(pos));
                    assertEquals(z, PackedPos.z(pos));
                }
            }
        }
    }

    @Test
    void offsetMovesOneBlockAndBack() {
        long pos = PackedPos.pack(0, 0, 0);
        assertEquals(PackedPos.pack(0, -1, 0), PackedPos.offset(pos, Face.DOWN));
        assertEquals(PackedPos.pack(-1, 0, 0), PackedPos.offset(pos, Face.WEST));
        for (Face face : Face.values()) {
            assertEquals(pos, PackedPos.offset(PackedPos.offset(pos, face), face.opposite()));
            assertSame(face, face.opposite().opposite());
        }
    }
}
