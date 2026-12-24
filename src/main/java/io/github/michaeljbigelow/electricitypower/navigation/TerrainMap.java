package io.github.michaeljbigelow.electricitypower.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * Draws the land around a position from above, with one pixel for each block and the colors of the vanilla map. North is at the
 * top. Only chunks that are already loaded are on it, so a client can draw it without asking the server.
 */
public final class TerrainMap {
    /** Where there is nothing, or where the world is not loaded. */
    public static final int UNKNOWN_COLOR = 0xFF24262B;

    /** How much higher or lower a block has to be than the one north of it, so that it is lighter or darker. */
    private static final double SLOPE = 0.6;
    /** Makes a checkerboard out of blocks that are at the same height as others, or out of water of the same depth. */
    private static final double SLOPE_PATTERN = 0.4;
    private static final double WATER_PATTERN = 0.2;
    private static final double DARKER_PER_WATER_BLOCK = 0.1;
    private static final double SHALLOW = 0.5;
    private static final double DEEP = 0.9;

    private final Level level;
    private final BlockPos center;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    /** The height of the last block that was drawn, which is the one north of the next. */
    private double northHeight;

    private TerrainMap(Level level, BlockPos center) {
        this.level = level;
        this.center = center;
    }

    /**
     * @param center where the player stands. It is at the pixel {@code size / 2} in both directions
     * @param size the width and the height in blocks
     * @return the colors as ARGB, row by row
     */
    public static int[] draw(Level level, BlockPos center, int size) {
        return new TerrainMap(level, center).draw(size);
    }

    private int[] draw(int size) {
        int[] colors = new int[size * size];
        int west = center.getX() - size / 2;
        int north = center.getZ() - size / 2;
        for (int column = 0; column < size; column++) {
            northHeight = Double.NaN;
            LevelChunk chunk = null;
            // Begins one row farther north, because the first row needs a height to compare with.
            for (int row = -1; row < size; row++) {
                int x = west + column;
                int z = north + row;
                if (row == -1 || SectionPos.sectionRelative(z) == 0) {
                    chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
                }
                int color = color(chunk, x, z);
                if (row >= 0) {
                    colors[row * size + column] = color;
                }
            }
        }
        return colors;
    }

    private int color(@Nullable LevelChunk chunk, int x, int z) {
        if (chunk == null || chunk.isEmpty()) {
            northHeight = Double.NaN;
            return UNKNOWN_COLOR;
        }
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        // From above, the Nether is nothing but bedrock. There, the map shows what is below the head of the player.
        boolean isCave = level.dimensionType().hasCeiling();
        int top = isCave ? Math.min(surface, center.getY() + 1) : surface;
        BlockState state = null;
        MapColor color = MapColor.NONE;
        for (pos.set(x, top, z); pos.getY() >= level.getMinY(); pos.move(Direction.DOWN)) {
            state = chunk.getBlockState(pos);
            color = state.getMapColor(level, pos);
            if (color != MapColor.NONE) {
                break;
            }
        }
        if (color == MapColor.NONE) {
            northHeight = Double.NaN;
            return UNKNOWN_COLOR;
        }
        int height = pos.getY();
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty() && !state.isFaceSturdy(level, pos, Direction.UP)) {
            // Seagrass, for example, looks like water from above.
            color = fluid.createLegacyBlock().getMapColor(level, pos);
        }
        MapColor.Brightness brightness;
        if (isCave && height == center.getY() + 1) {
            brightness = MapColor.Brightness.LOWEST;
        } else if (color == MapColor.WATER) {
            brightness = waterBrightness(waterDepth(chunk), isOdd(x, z));
        } else {
            brightness = slopeBrightness(height - northHeight, isOdd(x, z));
        }
        northHeight = height;
        return color.calculateARGBColor(brightness);
    }

    /** Starts at the current position, which is the surface. */
    private int waterDepth(LevelChunk chunk) {
        int depth = 0;
        while (pos.getY() >= level.getMinY() && !chunk.getBlockState(pos).getFluidState().isEmpty()) {
            depth++;
            pos.move(Direction.DOWN);
        }
        return depth;
    }

    private static boolean isOdd(int x, int z) {
        return (x + z & 1) != 0;
    }

    private static MapColor.Brightness waterBrightness(int depth, boolean odd) {
        double darkness = depth * DARKER_PER_WATER_BLOCK + (odd ? WATER_PATTERN : 0);
        return darkness < SHALLOW ? MapColor.Brightness.HIGH
                : darkness > DEEP ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
    }

    /** @param climb how much higher the block is than the one north of it, or NaN if that one is not known */
    private static MapColor.Brightness slopeBrightness(double climb, boolean odd) {
        double slope = climb * 0.8 + (odd ? 0.5 : -0.5) * SLOPE_PATTERN;
        return slope > SLOPE ? MapColor.Brightness.HIGH
                : slope < -SLOPE ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
    }
}
