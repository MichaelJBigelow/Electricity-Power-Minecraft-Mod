package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.computer.Canvas;
import io.github.michaeljbigelow.electricitypower.computer.PaintColor;
import io.github.michaeljbigelow.electricitypower.computer.PaintPayload;
import io.github.michaeljbigelow.electricitypower.computer.PaintStroke;
import io.github.michaeljbigelow.electricitypower.computer.PaintStroke.Point;
import io.github.michaeljbigelow.electricitypower.computer.PaintTip;
import io.github.michaeljbigelow.electricitypower.menu.ComputerMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * The canvas of the Paint program. It paints right away, and tells the server about it once per game tick. {@link #close} has to be
 * called at the end.
 */
final class PaintCanvasWidget extends AbstractWidget {
    private static final Identifier TEXTURE = ElectricityPower.id("computer_canvas");

    private final ComputerMenu menu;
    /** How big a pixel of the canvas is. This can be a fraction, but it is always a whole number of real pixels. */
    private float zoom = 1;

    private PaintColor color = PaintColor.BLACK;
    private PaintTip tip = PaintTip.MEDIUM;
    /** What was painted with the mouse button that is still held down. The server knows only the first point, if at all. */
    private final List<Point> points = new ArrayList<>();
    private boolean unsent;

    private @Nullable TextureResources texture;
    /** The {@link Canvas#changes} that the texture shows. */
    private int drawnChanges;

    PaintCanvasWidget(ComputerMenu menu, Component name) {
        super(0, 0, Canvas.SIZE, Canvas.SIZE, name);
        this.menu = menu;
    }

    /** @param zoom how big a pixel of the canvas is */
    void place(int x, int y, float zoom) {
        this.zoom = zoom;
        int size = Mth.ceil(Canvas.SIZE * zoom);
        setRectangle(size, size, x, y);
    }

    PaintColor color() {
        return color;
    }

    void setColor(PaintColor color) {
        finishStroke();
        this.color = color;
    }

    PaintTip tip() {
        return tip;
    }

    void setTip(PaintTip tip) {
        finishStroke();
        this.tip = tip;
    }

    void clear() {
        finishStroke();
        menu.canvas().clear();
        send(Optional.empty());
    }

    private Point pixelAt(double mouseX, double mouseY) {
        return new Point(Mth.floor((mouseX - getX()) / zoom), Mth.floor((mouseY - getY()) / zoom));
    }

    /** The mouse was pressed on the canvas, or has moved since. */
    private void paintTo(Point point) {
        if (!points.isEmpty() && points.getLast().equals(point)) {
            return;
        }
        List<Point> line = points.isEmpty() ? List.of(point) : List.of(points.getLast(), point);
        menu.canvas().paint(new PaintStroke(color, tip, line));
        points.add(point);
        unsent = true;
        if (points.size() == PaintStroke.MAX_POINTS) {
            sendStroke();
        }
    }

    /** Tells the server what is new. The last point stays, because the next line begins there. */
    void sendStroke() {
        if (unsent) {
            send(Optional.of(new PaintStroke(color, tip, points)));
            unsent = false;
            points.subList(0, points.size() - 1).clear();
        }
    }

    void finishStroke() {
        sendStroke();
        points.clear();
    }

    private void send(Optional<PaintStroke> stroke) {
        ClientPacketDistributor.sendToServer(new PaintPayload(menu.containerId, stroke));
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        finishStroke();
        paintTo(pixelAt(event.x(), event.y()));
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (!points.isEmpty()) {
            paintTo(pixelAt(event.x(), event.y()));
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        finishStroke();
    }

    /** Painting is silent. */
    @Override
    public void playDownSound(SoundManager soundManager) {
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        drawTexture();
        graphics.pose().pushMatrix();
        graphics.pose().translate(getX(), getY());
        graphics.pose().scale(zoom, zoom);
        graphics.blit(GuiPipeline.TEXTURED, TEXTURE, 0, 0, 0, 0, Canvas.SIZE, Canvas.SIZE, Canvas.SIZE, Canvas.SIZE);
        if (isHovered()) {
            extractTip(graphics, pixelAt(graphics.mouseX(), graphics.mouseY()));
            graphics.requestCursor(CursorTypes.CROSSHAIR);
        }
        graphics.pose().popMatrix();
    }

    /** Shows what a click would paint. */
    private void extractTip(GuiGraphicsExtractor graphics, Point middle) {
        for (int y = middle.y() - tip.radius(); y <= middle.y() + tip.radius(); y++) {
            for (int x = middle.x() - tip.radius(); x <= middle.x() + tip.radius(); x++) {
                if (tip.covers(x - middle.x(), y - middle.y()) && Canvas.contains(x, y)) {
                    graphics.fill(x, y, x + 1, y + 1, color.argb());
                }
            }
        }
    }

    private void drawTexture() {
        Canvas canvas = menu.canvas();
        if (texture == null) {
            texture = createTexture();
            Minecraft.getInstance().getTextureManager().registerProvider(TEXTURE, new ExternalTextureProvider(texture));
        } else if (drawnChanges == canvas.changes()) {
            return;
        }
        drawnChanges = canvas.changes();
        try (NativeImage image = new NativeImage(Canvas.SIZE, Canvas.SIZE, false)) {
            for (int y = 0; y < Canvas.SIZE; y++) {
                for (int x = 0; x < Canvas.SIZE; x++) {
                    image.setPixel(x, y, MapColor.getColorFromPackedId(canvas.get(x, y)));
                }
            }
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        }
    }

    private static TextureResources createTexture() {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = device.createTexture(TEXTURE::toString, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM, Canvas.SIZE, Canvas.SIZE, 1, 1);
        return new TextureResources(texture, device.createTextureView(texture),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
    }

    void close() {
        finishStroke();
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(TEXTURE);
            texture.close();
            texture = null;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
