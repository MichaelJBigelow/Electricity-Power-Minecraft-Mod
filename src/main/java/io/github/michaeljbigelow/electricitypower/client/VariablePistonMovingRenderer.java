package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.michaeljbigelow.electricitypower.block.VariablePistonMovingBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a block, or the plate of a Variable Piston, on its way. */
public class VariablePistonMovingRenderer
        implements BlockEntityRenderer<VariablePistonMovingBlockEntity, VariablePistonMovingRenderer.State> {
    /** What the game has to know to draw one block. */
    public static class State extends BlockEntityRenderState {
        private Vec3 offset = Vec3.ZERO;
        private @Nullable MovingBlockRenderState block;
        private Vec3 plateOffset = Vec3.ZERO;
        private @Nullable MovingBlockRenderState plate;
    }

    public VariablePistonMovingRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(VariablePistonMovingBlockEntity moving, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(moving, state, partialTicks, cameraPosition, breakProgress);
        state.offset = moving.offset(partialTicks);
        state.block = createBlock(moving, moving.movedState());
        state.plateOffset = state.offset.add(moving.direction().getUnitVec3());
        state.plate = createBlock(moving, moving.plate());
    }

    private static @Nullable MovingBlockRenderState createBlock(VariablePistonMovingBlockEntity moving, BlockState blockState) {
        if (moving.getLevel() instanceof ClientLevel level && !blockState.isAir()) {
            BlockPos pos = moving.getBlockPos();
            MovingBlockRenderState block = new MovingBlockRenderState();
            block.randomSeedPos = pos;
            block.blockPos = pos;
            block.blockState = blockState;
            block.biome = level.getBiome(pos);
            block.cardinalLighting = level.cardinalLighting();
            block.lightEngine = level.getLightEngine();
            return block;
        }
        return null;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        submit(state.block, state.offset, poseStack, collector);
        submit(state.plate, state.plateOffset, poseStack, collector);
    }

    private static void submit(@Nullable MovingBlockRenderState block, Vec3 offset, PoseStack poseStack,
            SubmitNodeCollector collector) {
        if (block != null) {
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            collector.submitMovingBlock(poseStack, block, 0);
            poseStack.popPose();
        }
    }

    /** It can be up to one block away from its position. */
    @Override
    public AABB getRenderBoundingBox(VariablePistonMovingBlockEntity moving) {
        return new AABB(moving.getBlockPos()).inflate(1);
    }
}
