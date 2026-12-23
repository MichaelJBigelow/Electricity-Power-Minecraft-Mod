package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlock;
import io.github.michaeljbigelow.electricitypower.block.VintageTvBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Shows the picture of the video and the number of the channel on the screen of the Vintage TV. The static, which can be seen
 * without a video, is a part of the block model.
 */
public class VintageTvRenderer implements BlockEntityRenderer<VintageTvBlockEntity, VintageTvRenderer.State> {
    public static final String NO_VIDEO_KEY = "block.electricitypower.vintage_tv.no_video";

    private static final int TEXT_COLOR = 0xFF9CFF7A;

    // Everything below is in blocks. The screen has to be at the same place in VintageTvModels.
    /** The middle of the screen, measured from the middle of the block, as somebody in front of the TV sees it. */
    private static final float SCREEN_X = -1.75F / 16;
    private static final float SCREEN_Y = 2.5F / 16;
    private static final float SCREEN_WIDTH = 9 / 16F;
    private static final float SCREEN_HEIGHT = 7 / 16F;
    /** How far the picture is in front of the middle of the block: right in front of the screen. */
    private static final float DISTANCE = 7.62F / 16;
    /** How far the text is in front of the picture. */
    private static final float TEXT_DISTANCE = 0.03F / 16;
    private static final float MAX_WIDTH = 7.5F / 16;
    /** The number is in the upper right corner of the screen. */
    private static final float NUMBER_X = 3 / 16F;
    private static final float NUMBER_TOP = 2.9F / 16;
    private static final float NUMBER_SCALE = 0.2F / 16;
    /** The number would be in the way of a video, so it disappears after this many ticks. */
    private static final int NUMBER_TICKS = 60;
    private static final float MESSAGE_TOP = 0.5F / 16;
    private static final float MESSAGE_SCALE = 0.13F / 16;

    /** What the game has to know to draw one TV. */
    public static class State extends BlockEntityRenderState {
        private float facing;
        private boolean running;
        private boolean noSignal;
        private boolean showsNumber;
        private @Nullable Identifier picture;
        private Component channel = Component.empty();
    }

    private final DisplayWriter writer;

    public VintageTvRenderer(BlockEntityRendererProvider.Context context) {
        writer = new DisplayWriter(context.font(), MAX_WIDTH, TEXT_COLOR);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VintageTvBlockEntity tv, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tv, state, partialTicks, cameraPosition, breakProgress);
        BlockState block = tv.getBlockState();
        int channel = block.getValue(VintageTvBlock.CHANNEL);
        state.facing = block.getValue(VintageTvBlock.FACING).toYRot();
        state.running = VintageTvBlock.isRunning(block);
        boolean plays = VintageTvBlock.playing(block) != null;
        state.noSignal = !plays && !tv.channels().hasVideo(channel);
        state.showsNumber = !plays || tv.getLevel() == null || tv.getLevel().getGameTime() - tv.startedAt() < NUMBER_TICKS;
        state.picture = plays ? TvPlayers.picture(tv) : null;
        state.channel = Component.literal(Integer.toString(channel));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.running) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.facing);
        poseStack.translate(SCREEN_X, SCREEN_Y, DISTANCE);
        if (state.picture != null) {
            collector.submitCustomGeometry(poseStack, RenderTypes.textPolygonOffset(state.picture), VintageTvRenderer::drawPicture);
        }
        poseStack.translate(0, 0, TEXT_DISTANCE);
        if (state.noSignal) {
            writer.write(Component.translatable(NO_VIDEO_KEY), MESSAGE_TOP, MESSAGE_SCALE, LightCoordsUtil.FULL_BRIGHT, poseStack,
                    collector);
        }
        if (state.showsNumber) {
            poseStack.translate(NUMBER_X, 0, 0);
            writer.write(state.channel, NUMBER_TOP, NUMBER_SCALE, LightCoordsUtil.FULL_BRIGHT, poseStack, collector);
        }
        poseStack.popPose();
    }

    private static void drawPicture(PoseStack.Pose pose, VertexConsumer buffer) {
        corner(pose, buffer, 0, 1);
        corner(pose, buffer, 1, 1);
        corner(pose, buffer, 1, 0);
        corner(pose, buffer, 0, 0);
    }

    /** @param u 0 for the left and 1 for the right. @param v 0 for the top and 1 for the bottom */
    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, float u, float v) {
        buffer.addVertex(pose, (u - 0.5F) * SCREEN_WIDTH, (0.5F - v) * SCREEN_HEIGHT, 0).setColor(-1).setUv(u, v)
                .setLight(LightCoordsUtil.FULL_BRIGHT);
    }
}
