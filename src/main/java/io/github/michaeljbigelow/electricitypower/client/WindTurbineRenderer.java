package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlock;
import io.github.michaeljbigelow.electricitypower.block.WindTurbineBlockEntity;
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
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the blades of the wind turbines, which turn. The rest of them is a normal block model. */
public class WindTurbineRenderer implements BlockEntityRenderer<WindTurbineBlockEntity, WindTurbineRenderer.State> {
    private static final int BLADE_COUNT = 3;

    /** What is different about the two turbines. */
    public enum Size {
        SMALL("small_wind_turbine", 1, 12 / 16F, 5 / 16F),
        LARGE("large_wind_turbine", 2, 27 / 16F, 5.5F / 16F);

        public final ModelLayerLocation blades;
        private final Identifier texture;
        private final int blocksTall;
        /** Where the axis is: how high above the ground, and how far in front of the middle of the block. In blocks. */
        private final float axisHeight;
        private final float axisDistance;

        Size(String name, int blocksTall, float axisHeight, float axisDistance) {
            this.blades = new ModelLayerLocation(ElectricityPower.id(name), "blades");
            this.texture = ElectricityPower.id("textures/entity/" + name + "_blades.png");
            this.blocksTall = blocksTall;
            this.axisHeight = axisHeight;
            this.axisDistance = axisDistance;
        }
    }

    /** What the game has to know to draw one turbine. */
    public static class State extends BlockEntityRenderState {
        private float angle;
        private float facing;
    }

    private final Size size;
    private final ModelPart blades;

    public WindTurbineRenderer(Size size, BlockEntityRendererProvider.Context context) {
        this.size = size;
        blades = context.bakeLayer(size.blades);
    }

    public static LayerDefinition createSmallBlades() {
        return createBlades(CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3),
                CubeListBuilder.create().texOffs(0, 8).addBox(-1, 1, -0.5F, 2, 10, 1));
    }

    public static LayerDefinition createLargeBlades() {
        return createBlades(CubeListBuilder.create().texOffs(0, 0).addBox(-2, -2, -2, 4, 4, 4),
                CubeListBuilder.create().texOffs(0, 8).addBox(-1.5F, 1, -0.5F, 3, 14, 1));
    }

    /** The hub and the blades around it, seen from the front. The axis goes through the origin. */
    private static LayerDefinition createBlades(CubeListBuilder hub, CubeListBuilder blade) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("hub", hub, PartPose.ZERO);
        for (int i = 0; i < BLADE_COUNT; i++) {
            mesh.getRoot().addOrReplaceChild("blade_" + i, blade, PartPose.rotation(0, 0, Mth.TWO_PI * i / BLADE_COUNT));
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WindTurbineBlockEntity turbine, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(turbine, state, partialTicks, cameraPosition, breakProgress);
        // The light in the block that the axis is in
        if (turbine.getLevel() != null) {
            state.lightCoords = LightCoordsUtil.getLightCoords(turbine.getLevel(),
                    turbine.getBlockPos().above(size.blocksTall - 1));
        }
        state.angle = turbine.angle(partialTicks);
        state.facing = turbine.getBlockState().getValue(WindTurbineBlock.FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, size.axisHeight, 0.5F);
        poseStack.rotateDegrees(Axis.YP, -state.facing);
        poseStack.translate(0, 0, size.axisDistance);
        poseStack.rotateDegrees(Axis.ZP, -state.angle);
        collector.submitModelPart(blades, poseStack, RenderTypes.entitySolid(size.texture), state.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }

    /** The blades are longer than the block is wide. */
    @Override
    public AABB getRenderBoundingBox(WindTurbineBlockEntity turbine) {
        return new AABB(turbine.getBlockPos()).expandTowards(0, size.blocksTall - 1, 0).inflate(0.75);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
