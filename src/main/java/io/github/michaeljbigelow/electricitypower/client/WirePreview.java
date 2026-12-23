package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.WireToolItem;
import io.github.michaeljbigelow.electricitypower.wiring.WireEnd;
import io.github.michaeljbigelow.electricitypower.wiring.WirePlan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

/** Shows the line that the Wire Tool in the player's hand would build: green if it can, red if it cannot. */
final class WirePreview {
    private static final ContextKey<WirePreview> KEY = new ContextKey<>(ElectricityPower.id("wire_preview"));

    /** The blocks along the line can change, so it is worked out again after this many ticks. */
    private static final int REFRESH_TICKS = 5;
    /** To find out that there is no way takes much longer than to find one, so that is not tried as often. */
    private static final int NO_WAY_REFRESH_TICKS = 20;
    /** Messages above the hotbar fade after a while. */
    private static final int MESSAGE_TICKS = 20;

    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    /** The color that the wires are multiplied with. They are half transparent. */
    private static final int GHOST = 0xB0FFFFFF;
    private static final int RED_GHOST = 0xB0FF6060;
    private static final float LINE_WIDTH = 2;

    /** What is shown right now. */
    private static @Nullable WirePreview current;
    private static int ticks;

    private final WireEnd start;
    /** The side that the player looks at, or null if they look at the first one or at nothing. */
    private final @Nullable WireEnd end;
    private final @Nullable WirePlan plan;

    private WirePreview(WireEnd start, @Nullable WireEnd end, @Nullable WirePlan plan) {
        this.start = start;
        this.end = end;
        this.plan = plan;
    }

    static void register(IEventBus gameEventBus) {
        gameEventBus.addListener((ClientTickEvent.Post event) -> tick());
        gameEventBus.addListener((ExtractLevelRenderStateEvent event) -> event.getRenderState().setRenderData(KEY, current));
        gameEventBus.addListener((SubmitCustomGeometryEvent event) -> {
            WirePreview preview = event.getLevelRenderState().getRenderData(KEY);
            if (preview != null) {
                preview.submit(event.getSubmitNodeCollector(), event.getPoseStack(),
                        event.getLevelRenderState().cameraRenderState.pos);
            }
        });
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        Level level = minecraft.level;
        WireEnd start = player == null || level == null ? null : findStart(player, level);
        if (start == null) {
            current = null;
            return;
        }
        WireEnd end = null;
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            end = WireEnd.clicked(level, hit.getBlockPos(), hit.getDirection(), hit.getLocation());
        }
        if (start.equals(end)) {
            end = null;
        }
        ticks++;
        boolean isNew = current == null || !start.equals(current.start) || end == null != (current.end == null)
                || end != null && !end.equals(current.end);
        boolean hasNoWay = !isNew && current.plan != null && current.plan.problem() == WirePlan.Problem.NO_WAY;
        if (isNew || ticks % (hasNoWay ? NO_WAY_REFRESH_TICKS : REFRESH_TICKS) == 0) {
            current = new WirePreview(start, end, end == null ? null : WirePlan.create(level, player, start, end));
        }
        if (current.plan != null && (isNew || ticks % MESSAGE_TICKS == 0)) {
            player.sendOverlayMessage(current.plan.describe(player));
        }
    }

    private static @Nullable WireEnd findStart(LocalPlayer player, Level level) {
        WireEnd start = WireToolItem.start(player.getMainHandItem(), level);
        return start != null ? start : WireToolItem.start(player.getOffhandItem(), level);
    }

    private void submit(SubmitNodeCollector collector, PoseStack poseStack, Vec3 camera) {
        boolean isPossible = plan == null || plan.problem() == null;
        int color = isPossible ? GREEN : RED;
        if (plan == null || plan.pieces().isEmpty()) {
            submitOutline(collector, poseStack, camera, start.wirePos(), Shapes.block(), color);
            if (end != null) {
                submitOutline(collector, poseStack, camera, end.wirePos(), Shapes.block(), color);
            }
            return;
        }
        for (WirePlan.Piece piece : plan.pieces()) {
            submitOutline(collector, poseStack, camera, piece.pos(),
                    piece.state().getShape(EmptyBlockGetter.INSTANCE, piece.pos()), color);
            List<BakedQuad> quads = quads(piece.state());
            move(poseStack, camera, piece.pos());
            collector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(),
                    (pose, buffer) -> draw(quads, pose, buffer, isPossible ? GHOST : RED_GHOST));
            poseStack.popPose();
        }
    }

    private static void submitOutline(SubmitNodeCollector collector, PoseStack poseStack, Vec3 camera, BlockPos pos,
            VoxelShape shape, int color) {
        move(poseStack, camera, pos);
        collector.submitShapeOutline(poseStack, shape, RenderTypes.lines(), color, LINE_WIDTH, false);
        poseStack.popPose();
    }

    private static void move(PoseStack poseStack, Vec3 camera, BlockPos pos) {
        poseStack.pushPose();
        poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
    }

    private static List<BakedQuad> quads(BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state)
                .collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, state, RandomSource.create(0), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            // The others are where the cable is cut off. Between two wires, they are inside of it and must not shine through.
            quads.addAll(part.getQuads(null));
        }
        return quads;
    }

    /** As bright as in daylight, so the line can also be seen in a cave. */
    private static void draw(List<BakedQuad> quads, PoseStack.Pose pose, VertexConsumer buffer, int color) {
        QuadInstance look = new QuadInstance();
        look.setColor(color);
        quads.forEach(quad -> buffer.putBakedQuad(pose, quad, look));
    }
}
