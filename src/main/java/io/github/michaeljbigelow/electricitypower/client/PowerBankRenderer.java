package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlock;
import io.github.michaeljbigelow.electricitypower.block.PowerBankBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Writes on the display of the Power Bank. The bars below the text are a part of the block model. */
public class PowerBankRenderer implements BlockEntityRenderer<PowerBankBlockEntity, PowerBankRenderer.State> {
    private static final int TEXT_COLOR = 0xFFD6F5E3;

    // Everything below is in blocks, measured from the middle of the block.
    /** How far the text is in front of the middle: right in front of the block. */
    private static final float DISTANCE = 8.02F / 16;
    private static final float MAX_WIDTH = 9.4F / 16;
    private static final float PERCENT_TOP = 4.4F / 16;
    private static final float STATUS_TOP = 0.4F / 16;
    /** The size of one pixel of the font. */
    private static final float PERCENT_SCALE = 0.42F / 16;
    private static final float STATUS_SCALE = 0.17F / 16;

    /** What the game has to know to draw one bank. */
    public static class State extends BlockEntityRenderState {
        private float facing;
        private Component percent = Component.empty();
        private Component status = Component.empty();
    }

    private final DisplayWriter writer;

    public PowerBankRenderer(BlockEntityRendererProvider.Context context) {
        writer = new DisplayWriter(context.font(), MAX_WIDTH, TEXT_COLOR);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PowerBankBlockEntity bank, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(bank, state, partialTicks, cameraPosition, breakProgress);
        state.facing = bank.getBlockState().getValue(PowerBankBlock.FACING).toYRot();
        state.percent = Component.literal(bank.percent() + "%");
        state.status = Component.translatable(bank.status().key());
    }

    /** The display shines, so that it can be read when the lights are out. */
    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.facing);
        poseStack.translate(0, 0, DISTANCE);
        writer.write(state.percent, PERCENT_TOP, PERCENT_SCALE, LightCoordsUtil.FULL_BRIGHT, poseStack, collector);
        writer.write(state.status, STATUS_TOP, STATUS_SCALE, LightCoordsUtil.FULL_BRIGHT, poseStack, collector);
        poseStack.popPose();
    }
}
