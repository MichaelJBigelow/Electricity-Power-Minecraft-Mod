package io.github.michaeljbigelow.electricitypower.computer;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

/**
 * A line that somebody has painted from point to point.
 *
 * @param points at least one, and not more than {@link #MAX_POINTS}
 */
public record PaintStroke(PaintColor color, PaintTip tip, List<Point> points) {
    /** Much more than a player can paint in one game tick. */
    public static final int MAX_POINTS = 256;

    private static final StreamCodec<ByteBuf, PaintColor> COLOR_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(PaintColor::ordinal, PaintColor.values(), ByIdMap.OutOfBoundsStrategy.ZERO), PaintColor::ordinal);
    private static final StreamCodec<ByteBuf, PaintTip> TIP_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(PaintTip::ordinal, PaintTip.values(), ByIdMap.OutOfBoundsStrategy.ZERO), PaintTip::ordinal);
    public static final StreamCodec<ByteBuf, PaintStroke> STREAM_CODEC = StreamCodec.composite(
            COLOR_CODEC, PaintStroke::color, TIP_CODEC, PaintStroke::tip,
            Point.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_POINTS)), PaintStroke::points, PaintStroke::new);

    /** A pixel. It can be outside of the canvas, because the mouse can leave the canvas while somebody paints. */
    public record Point(int x, int y) {
        /** No point is farther outside than this. A longer line would only cost time. */
        private static final int MARGIN = Canvas.SIZE;
        private static final StreamCodec<ByteBuf, Point> STREAM_CODEC = StreamCodec.of(
                (buffer, point) -> buffer.writeShort(point.x).writeShort(point.y),
                buffer -> new Point(buffer.readShort(), buffer.readShort()));

        public Point {
            x = Math.clamp(x, -MARGIN, Canvas.SIZE + MARGIN);
            y = Math.clamp(y, -MARGIN, Canvas.SIZE + MARGIN);
        }
    }

    public PaintStroke {
        points = List.copyOf(points);
    }
}
