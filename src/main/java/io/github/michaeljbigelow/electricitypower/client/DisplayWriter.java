package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;

/**
 * Writes lines on the display of a block. The origin of the pose has to be the middle of the display.
 *
 * @param maxWidth how wide the text can be, in blocks
 */
record DisplayWriter(Font font, float maxWidth, int color) {
    /**
     * Writes a line in the middle of the display. It gets smaller if there is not enough room.
     *
     * @param top where the line starts, in blocks above the middle
     * @param maxScale the size of one pixel of the font, in blocks
     */
    void write(Component text, float top, float maxScale, int lightCoords, PoseStack poseStack, SubmitNodeCollector collector) {
        // The last column of pixels of every letter is empty.
        int width = font.width(text) - 1;
        float scale = Math.min(maxScale, maxWidth / width);
        poseStack.pushPose();
        poseStack.translate(0, top, 0);
        poseStack.scale(scale, -scale, scale);
        collector.submitText(poseStack, -width / 2F, 0, text.getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET,
                lightCoords, color, 0, 0);
        poseStack.popPose();
    }
}
