package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.michaeljbigelow.electricitypower.robot.Robot;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Draws a robot with the model of its item, which has a light in a different color for what the robot is doing. */
public class RobotRenderer extends EntityRenderer<Robot, RobotRenderer.State> {
    /** What the game has to know to draw one robot. */
    public static class State extends EntityRenderState {
        private final ItemStackRenderState model = new ItemStackRenderState();
        private float yRot;
    }

    private final ItemModelResolver models;
    /** One item for each light. It is only there to choose the model. */
    private final Map<RobotStatus.Light, ItemStack> items = new EnumMap<>(RobotStatus.Light.class);

    private final float scale;

    /** @param scale how large the robot is compared to the model of its item */
    public RobotRenderer(EntityRendererProvider.Context context, float scale) {
        super(context);
        models = context.getItemModelResolver();
        this.scale = scale;
        shadowRadius = 0.5F * scale;
    }

    /** What the model of the item calls a light. */
    public static String lightName(RobotStatus.Light light) {
        return light.name().toLowerCase(Locale.ROOT);
    }

    private static ItemStack itemWith(Robot robot, RobotStatus.Light light) {
        ItemStack stack = new ItemStack(robot.item());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(lightName(light)), List.of()));
        return stack;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Robot robot, State state, float partialTicks) {
        super.extractRenderState(robot, state, partialTicks);
        state.yRot = Mth.rotLerp(partialTicks, robot.yRotO, robot.getYRot());
        models.updateForNonLiving(state.model, items.computeIfAbsent(robot.status().light(), light -> itemWith(robot, light)),
                ItemDisplayContext.NONE, robot);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        poseStack.pushPose();
        // The front of the model is in the north, and an entity that is not turned looks south.
        poseStack.rotateDegrees(Axis.YP, 180 - state.yRot);
        // The game draws items around their middle.
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0, 0.5F, 0);
        state.model.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
