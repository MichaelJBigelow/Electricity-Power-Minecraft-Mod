package io.github.michaeljbigelow.electricitypower.computer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.michaeljbigelow.electricitypower.computer.PaintStroke.Point;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.MapColor;
import org.junit.jupiter.api.Test;

class CanvasTest {
    private static PaintStroke stroke(PaintColor color, PaintTip tip, int... coordinates) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < coordinates.length; i += 2) {
            points.add(new Point(coordinates[i], coordinates[i + 1]));
        }
        return new PaintStroke(color, tip, points);
    }

    private static int count(Canvas canvas, PaintColor color) {
        int count = 0;
        for (byte pixel : canvas.copyColors()) {
            count += pixel == color.mapId() ? 1 : 0;
        }
        return count;
    }

    @Test
    void thereAreTenDifferentColorsOfTheMap() {
        assertEquals(10, PaintColor.values().length);
        Set<Integer> seen = new HashSet<>();
        for (PaintColor color : PaintColor.values()) {
            assertTrue(seen.add(color.argb()), color + " looks like another color");
            assertNotEquals(0, color.mapId() & 0xFF, color + " is transparent on a map");
            assertEquals(MapColor.getColorFromPackedId(color.mapId()), color.argb());
        }
    }

    @Test
    void thereAreThreeTips() {
        assertEquals(3, PaintTip.values().length);
        int previous = 0;
        for (PaintTip tip : PaintTip.values()) {
            Canvas canvas = new Canvas();
            canvas.paint(stroke(PaintColor.RED, tip, 64, 64));
            int pixels = count(canvas, PaintColor.RED);
            assertTrue(pixels > previous, tip + " is not bigger than the tip before");
            assertEquals(PaintColor.RED.mapId(), canvas.get(64 + tip.radius(), 64));
            assertEquals(PaintColor.WHITE.mapId(), canvas.get(64 + tip.radius() + 1, 64));
            previous = pixels;
        }
    }

    @Test
    void aNewCanvasIsWhite() {
        Canvas canvas = new Canvas();
        assertTrue(canvas.isEmpty());
        assertEquals(128 * 128, count(canvas, PaintColor.WHITE));
        canvas.paint(stroke(PaintColor.BLACK, PaintTip.SMALL, 0, 0));
        assertFalse(canvas.isEmpty());
        canvas.clear();
        assertTrue(canvas.isEmpty());
    }

    @Test
    void aLineHasNoGaps() {
        Canvas canvas = new Canvas();
        canvas.paint(stroke(PaintColor.BLUE, PaintTip.SMALL, 10, 20, 50, 33));
        assertEquals(41, count(canvas, PaintColor.BLUE));
        assertEquals(PaintColor.BLUE.mapId(), canvas.get(10, 20));
        assertEquals(PaintColor.BLUE.mapId(), canvas.get(50, 33));
    }

    /** The client paints every piece of a line at once, and the server gets several of them together. */
    @Test
    void piecesOfAStrokeGiveTheSamePictureAsTheWholeStroke() {
        for (PaintTip tip : PaintTip.values()) {
            Canvas whole = new Canvas();
            whole.paint(stroke(PaintColor.GREEN, tip, 3, 4, 90, 17, 60, 140, -30, 70));
            Canvas pieces = new Canvas();
            pieces.paint(stroke(PaintColor.GREEN, tip, 3, 4));
            pieces.paint(stroke(PaintColor.GREEN, tip, 3, 4, 90, 17));
            pieces.paint(stroke(PaintColor.GREEN, tip, 90, 17, 60, 140));
            pieces.paint(stroke(PaintColor.GREEN, tip, 60, 140, -30, 70));
            assertArrayEquals(whole.copyColors(), pieces.copyColors());
        }
    }

    @Test
    void paintOutsideOfTheCanvasIsLost() {
        Canvas canvas = new Canvas();
        canvas.paint(stroke(PaintColor.RED, PaintTip.LARGE, -10, -10, 140, -10, 140, 140));
        assertTrue(canvas.isEmpty());
        canvas.paint(stroke(PaintColor.RED, PaintTip.LARGE, 0, 127));
        assertEquals(PaintColor.RED.mapId(), canvas.get(0, 127));
        assertEquals(PaintColor.WHITE.mapId(), canvas.get(127, 127));
        assertEquals(new Point(256, -128), new Point(1_000_000, -1_000_000));
    }

    @Test
    void wrongDataIsIgnored() {
        Canvas canvas = new Canvas();
        canvas.setColors(new byte[7]);
        assertTrue(canvas.isEmpty());
    }

    @Test
    void aStrokeSurvivesTheNetwork() {
        PaintStroke stroke = stroke(PaintColor.PURPLE, PaintTip.MEDIUM, 0, 127, -5, 200);
        ByteBuf buffer = Unpooled.buffer();
        PaintStroke.STREAM_CODEC.encode(buffer, stroke);
        assertEquals(stroke, PaintStroke.STREAM_CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @Test
    void lightningOnlyStrikesInTheRain() {
        assertEquals(WeatherReport.RAIN, WeatherReport.of(false, Biome.Precipitation.RAIN));
        assertEquals(WeatherReport.THUNDERSTORM, WeatherReport.of(true, Biome.Precipitation.RAIN));
        assertEquals(WeatherReport.SNOW, WeatherReport.of(true, Biome.Precipitation.SNOW));
        assertEquals(WeatherReport.CLOUDY, WeatherReport.of(true, Biome.Precipitation.NONE));
    }
}
