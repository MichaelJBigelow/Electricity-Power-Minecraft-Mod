package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.SmallWindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.SmallWindTurbineBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the blades of the small wind turbine, which turn. The rest of it is a normal block model. */
public class SmallWindTurbineRenderer
        implements BlockEntityRenderer<SmallWindTurbineBlockEntity, SmallWindTurbineRenderer.State> {
    public static final ModelLayerLocation BLADES =
            new ModelLayerLocation(ElectricityPower.id("small_wind_turbine"), "blades");
    private static final Identifier TEXTURE = ElectricityPower.id("textures/entity/small_wind_turbine_blades.png");

    private static final int BLADE_COUNT = 3;
    /** Where the axis is: how high above the ground, and how far in front of the middle of the block. In blocks. */
    private static final float AXIS_HEIGHT = 12 / 16F;
    private static final float AXIS_DISTANCE = 5 / 16F;

    /** What the game has to know to draw one turbine. */
    public static class State extends BlockEntityRenderState {
        private float angle;
        private float facing;
    }

    private final ModelPart blades;

    public SmallWindTurbineRenderer(BlockEntityRendererProvider.Context context) {
        blades = context.bakeLayer(BLADES);
    }

    /** The hub and the blades around it, seen from the front. The axis goes through the origin. */
    public static LayerDefinition createBlades() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hub",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3), PartPose.ZERO);
        for (int i = 0; i < BLADE_COUNT; i++) {
            mesh.getRoot().addOrReplaceChild("blade_" + i,
                    CubeListBuilder.create().texOffs(0, 8).addBox(-1, 1, -0.5F, 2, 10, 1),
                    PartPose.rotation(0, 0, Mth.TWO_PI * i / BLADE_COUNT));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SmallWindTurbineBlockEntity turbine, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(turbine, state, partialTicks, cameraPosition, breakProgress);
        state.angle = turbine.angle(partialTicks);
        state.facing = turbine.getBlockState().getValue(SmallWindTurbineBlock.FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, AXIS_HEIGHT, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.facing);
        poseStack.translate(0, 0, AXIS_DISTANCE);
        poseStack.rotateDegrees(Axis.ZP, -state.angle);
        collector.submitModelPart(blades, poseStack, RenderTypes.entitySolid(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }

    /** The blades are longer than the block is wide. */
    @Override
    public AABB getRenderBoundingBox(SmallWindTurbineBlockEntity turbine) {
        return new AABB(turbine.getBlockPos()).inflate(0.5);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
