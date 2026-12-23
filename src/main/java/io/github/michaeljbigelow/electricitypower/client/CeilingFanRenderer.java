package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.CeilingFanBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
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

/** Draws the blades of the ceiling fan and the hub that holds them. The rest of it is a normal block model. */
public class CeilingFanRenderer implements BlockEntityRenderer<CeilingFanBlockEntity, CeilingFanRenderer.State> {
    public static final ModelLayerLocation BLADES = new ModelLayerLocation(ElectricityPower.id("ceiling_fan"), "blades");
    private static final Identifier TEXTURE = ElectricityPower.id("textures/entity/ceiling_fan_blades.png");

    private static final int BLADE_COUNT = 5;
    /** Every blade is tilted around its length, like the ones that move air. */
    private static final float TILT = 12 * Mth.DEG_TO_RAD;
    /** The middle of the blades above the bottom of the block, in blocks. */
    private static final float HEIGHT = 4 / 16F;

    /** What the game has to know to draw one fan. */
    public static class State extends BlockEntityRenderState {
        private float angle;
    }

    private final ModelPart blades;

    public CeilingFanRenderer(BlockEntityRendererProvider.Context context) {
        blades = context.bakeLayer(BLADES);
    }

    /** The hub with the blades around it. The axis goes through the origin. */
    public static LayerDefinition createBlades() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hub", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -1, -3, 6, 2, 6), PartPose.ZERO);
        for (int i = 0; i < BLADE_COUNT; i++) {
            root.addOrReplaceChild("arm_" + i, CubeListBuilder.create(), PartPose.rotation(0, Mth.TWO_PI * i / BLADE_COUNT, 0))
                    .addOrReplaceChild("blade", CubeListBuilder.create().texOffs(0, 8).addBox(2, -0.5F, -2, 12, 1, 4),
                            PartPose.rotation(TILT, 0, 0));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CeilingFanBlockEntity fan, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(fan, state, partialTicks, cameraPosition, breakProgress);
        state.angle = fan.angle(partialTicks);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, HEIGHT, 0.5F);
        poseStack.rotateDegrees(Axis.YP, state.angle);
        collector.submitModelPart(blades, poseStack, RenderTypes.entitySolid(TEXTURE), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }

    /** The blades are longer than the block is wide. */
    @Override
    public AABB getRenderBoundingBox(CeilingFanBlockEntity fan) {
        return new AABB(fan.getBlockPos()).inflate(0.5);
    }
}
