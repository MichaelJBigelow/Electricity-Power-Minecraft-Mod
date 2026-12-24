package io.github.michaeljbigelow.electricitypower.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Draws one side of a placed block flat into a dialog, as if somebody had unwrapped the block. */
final class BlockFacePicture {
    /** The size of the picture before it is moved to its place. Any number would do. */
    private static final int UNIT = 16;
    private static final float TOLERANCE = 0.001F;

    private final Direction side;
    /** Where the right and the lower edge of the picture are at the block. */
    private final Vector3f right;
    private final Vector3f down;

    /**
     * @param look the direction in which somebody looks who sees the front of the block. The bottom edge of the top and the top
     *     edge of the bottom are at the front
     */
    BlockFacePicture(Direction side, Direction look) {
        this.side = side;
        Direction rightEdge = side.getAxis().isVertical() ? look.getClockWise() : side.getOpposite().getClockWise();
        Direction lowerEdge = side == Direction.UP ? look.getOpposite() : side == Direction.DOWN ? look : Direction.DOWN;
        right = new Vector3f(rightEdge.getUnitVec3f());
        down = new Vector3f(lowerEdge.getUnitVec3f());
    }

    void extract(GuiGraphicsExtractor graphics, Level level, BlockPos pos, BlockState state, int x, int y, int size) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(
                (BlockAndTintGetter) level, pos, state, RandomSource.create(state.getSeed(pos)), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(side));
            part.getQuads(null).stream().filter(quad -> quad.direction() == side && isInside(quad)).forEach(quads::add);
        }
        // What is further inside of the block comes first. The order of the others stays the same, and markers are the last.
        quads.sort(Comparator.comparingDouble(quad -> quad.position(0).dot(side.getUnitVec3f())));
        quads.forEach(quad -> extract(graphics, quad, x, y, size));
    }

    /** Whether a quad is a part of the block and not, for example, the light below a UV Light. */
    private static boolean isInside(BakedQuad quad) {
        for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
            Vector3fc position = quad.position(vertex);
            if (Math.min(position.x(), Math.min(position.y(), position.z())) < -TOLERANCE
                    || Math.max(position.x(), Math.max(position.y(), position.z())) > 1 + TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    private Vector2f project(Vector3fc position) {
        Vector3f fromCenter = new Vector3f(position).sub(0.5F, 0.5F, 0.5F);
        return new Vector2f(fromCenter.dot(right) + 0.5F, fromCenter.dot(down) + 0.5F);
    }

    /** The texture may be turned or mirrored on the block, so find out where its corners are and stretch it between them. */
    private void extract(GuiGraphicsExtractor graphics, BakedQuad quad, int x, int y, int size) {
        float minU = Float.MAX_VALUE;
        float maxU = -Float.MAX_VALUE;
        float minV = Float.MAX_VALUE;
        float maxV = -Float.MAX_VALUE;
        for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
            float u = UVPair.unpackU(quad.packedUV(vertex));
            float v = UVPair.unpackV(quad.packedUV(vertex));
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
            minV = Math.min(minV, v);
            maxV = Math.max(maxV, v);
        }
        Vector2f origin = corner(quad, minU, minV);
        Vector2f alongU = corner(quad, maxU, minV).sub(origin);
        Vector2f alongV = corner(quad, minU, maxV).sub(origin);
        float startU = minU;
        float endU = maxU;
        if (alongU.x * alongV.y - alongU.y * alongV.x < 0) {
            // The game leaves out everything that is seen from behind, so begin at the other end of a mirrored texture.
            origin.add(alongU);
            alongU.negate();
            startU = maxU;
            endU = minU;
        }
        float scale = (float) size / UNIT;
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        graphics.pose().pushMatrix();
        graphics.pose().mul(new Matrix3x2f(alongU.x * scale, alongU.y * scale, alongV.x * scale, alongV.y * scale,
                x + origin.x * size, y + origin.y * size));
        graphics.blit(sprite.atlasLocation(), 0, 0, UNIT, UNIT, startU, endU, minV, maxV);
        graphics.pose().popMatrix();
    }

    /** Where the vertex with the given place in the texture is in the picture, from 0 to 1. */
    private Vector2f corner(BakedQuad quad, float u, float v) {
        int nearest = 0;
        float smallest = Float.MAX_VALUE;
        for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
            float distance = Math.abs(UVPair.unpackU(quad.packedUV(vertex)) - u) + Math.abs(UVPair.unpackV(quad.packedUV(vertex)) - v);
            if (distance < smallest) {
                smallest = distance;
                nearest = vertex;
            }
        }
        return project(quad.position(nearest));
    }
}
