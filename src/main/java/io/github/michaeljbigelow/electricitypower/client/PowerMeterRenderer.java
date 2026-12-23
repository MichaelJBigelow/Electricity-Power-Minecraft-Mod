package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerMeterBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Writes on the display of the Power Meter. The rest of it is a normal block model. */
public class PowerMeterRenderer implements BlockEntityRenderer<PowerMeterBlockEntity, PowerMeterRenderer.State> {
    private static final int TEXT_COLOR = 0xFF1C2A26;

    // Everything below is in blocks, measured from the middle of the block.
    /** How far the text is in front of the middle: right in front of the display. */
    private static final float DISTANCE = 6.06F / 16;
    private static final float MAX_WIDTH = 6.4F / 16;
    private static final float READING_TOP = 2.65F / 16;
    private static final float STATUS_TOP = 0.3F / 16;
    /** The size of one pixel of the font. */
    private static final float READING_SCALE = 0.24F / 16;
    private static final float STATUS_SCALE = 0.11F / 16;

    /** What the game has to know to draw one meter. */
    public static class State extends BlockEntityRenderState {
        private float facing;
        private Component reading = Component.empty();
        private Component status = Component.empty();
    }

    private final Font font;

    public PowerMeterRenderer(BlockEntityRendererProvider.Context context) {
        font = context.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PowerMeterBlockEntity meter, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(meter, state, partialTicks, cameraPosition, breakProgress);
        state.facing = meter.getBlockState().getValue(PowerMeterBlock.FACING).toYRot();
        state.reading = meter.reading();
        state.status = Component.translatable(meter.status().key());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.facing);
        poseStack.translate(0, 0, DISTANCE);
        write(state, state.reading, READING_TOP, READING_SCALE, poseStack, collector);
        write(state, state.status, STATUS_TOP, STATUS_SCALE, poseStack, collector);
        poseStack.popPose();
    }

    /** Writes a line in the middle of the display. It gets smaller if there is not enough room. */
    private void write(State state, Component text, float top, float maxScale, PoseStack poseStack, SubmitNodeCollector collector) {
        // The last column of pixels of every letter is empty.
        int width = font.width(text) - 1;
        float scale = Math.min(maxScale, MAX_WIDTH / width);
        poseStack.pushPose();
        poseStack.translate(0, top, 0);
        poseStack.scale(scale, -scale, scale);
        collector.submitText(poseStack, -width / 2F, 0, text.getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET,
                state.lightCoords, TEXT_COLOR, 0, 0);
        poseStack.popPose();
    }
}
