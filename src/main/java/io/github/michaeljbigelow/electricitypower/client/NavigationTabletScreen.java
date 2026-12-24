package io.github.michaeljbigelow.electricitypower.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.BatteryItem;
import io.github.michaeljbigelow.electricitypower.menu.NavigationTabletMenu;
import io.github.michaeljbigelow.electricitypower.navigation.TerrainMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * The dialog of the Navigation Tablet: a map with the player in the middle, the charge of the battery above it and the
 * coordinates below it.
 */
public class NavigationTabletScreen extends AbstractContainerScreen<NavigationTabletMenu> {
    private static final String KEY = "container.electricitypower.navigation_tablet.";
    public static final String BATTERY_KEY = KEY + "battery";
    /** %s are the coordinates. */
    public static final String POSITION_KEY = KEY + "position";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/navigation_tablet.png");
    private static final Identifier MAP = ElectricityPower.id("navigation_tablet_map");
    /** An arrow that points up. */
    private static final Identifier PLAYER = ElectricityPower.id("container/navigation_tablet/player");
    private static final int PLAYER_SIZE = 11;
    private static final int TEXTURE_SIZE = 256;
    private static final int HEIGHT = 197;
    private static final int TEXT_COLOR = 0xFF404040;

    // The map has to be at the same place in the texture.
    private static final int MAP_X = 8;
    private static final int MAP_Y = 18;
    /** One pixel for each block. */
    private static final int MAP_SIZE = 160;
    private static final int POSITION_Y = 183;

    private static final int BATTERY_WIDTH = 18;
    private static final int BATTERY_HEIGHT = 9;
    private static final int BATTERY_Y = 5;
    private static final int BATTERY_GAP = 4;
    private static final int BATTERY_EMPTY_COLOR = 0xFF8B8B8B;

    /** The world can change without a step of the player. */
    private static final int TICKS_PER_UPDATE = 20;

    private @Nullable TextureResources map;
    private BlockPos mapCenter = BlockPos.ZERO;
    private int ticks;

    public NavigationTabletScreen(NavigationTabletMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, DEFAULT_IMAGE_WIDTH, HEIGHT);
    }

    /** Also called when the window changes its size. */
    @Override
    protected void init() {
        super.init();
        if (map == null) {
            map = createMap();
            minecraft.getTextureManager().registerProvider(MAP, new ExternalTextureProvider(map));
            drawMap();
        }
    }

    private static TextureResources createMap() {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = device.createTexture(MAP::toString, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM, MAP_SIZE, MAP_SIZE, 1, 1);
        return new TextureResources(texture, device.createTextureView(texture),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
    }

    private void drawMap() {
        mapCenter = minecraft.player.blockPosition();
        int[] colors = TerrainMap.draw(minecraft.level, mapCenter, MAP_SIZE);
        try (NativeImage image = new NativeImage(MAP_SIZE, MAP_SIZE, false)) {
            for (int i = 0; i < colors.length; i++) {
                image.setPixel(i % MAP_SIZE, i / MAP_SIZE, colors[i]);
            }
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), map.texture());
        }
    }

    /** The player cannot walk while the dialog is open, but a boat or a minecart moves on. */
    @Override
    protected void containerTick() {
        super.containerTick();
        ticks++;
        if (ticks % TICKS_PER_UPDATE == 0 || !minecraft.player.blockPosition().equals(mapCenter)) {
            drawMap();
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (map != null) {
            minecraft.getTextureManager().release(MAP);
            map.close();
            map = null;
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        graphics.blit(GuiPipeline.TEXTURED, MAP, leftPos + MAP_X, topPos + MAP_Y, 0, 0, MAP_SIZE, MAP_SIZE, MAP_SIZE, MAP_SIZE);
        extractPlayer(graphics);
    }

    /** An arrow that points to where the player looks. North is at the top. */
    private void extractPlayer(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        // In the middle of the pixel for the block where the player is
        graphics.pose().translate(leftPos + MAP_X + MAP_SIZE / 2 + 0.5F, topPos + MAP_Y + MAP_SIZE / 2 + 0.5F);
        graphics.pose().rotate((float) Math.toRadians(minecraft.player.getYRot() + 180));
        graphics.pose().translate(-PLAYER_SIZE / 2F, -PLAYER_SIZE / 2F);
        graphics.blitSprite(GuiPipeline.TEXTURED, PLAYER, 0, 0, PLAYER_SIZE, PLAYER_SIZE);
        graphics.pose().popMatrix();
    }

    /** There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        extractBattery(graphics);
        graphics.text(font, Component.translatable(POSITION_KEY, minecraft.player.blockPosition().toShortString()),
                MAP_X, POSITION_Y, TEXT_COLOR, false);
    }

    /** A small battery at the right edge, with the percentage next to it. The color is that of the bar below the item. */
    private void extractBattery(GuiGraphicsExtractor graphics) {
        int right = MAP_X + MAP_SIZE;
        int left = right - BATTERY_WIDTH;
        int bottom = BATTERY_Y + BATTERY_HEIGHT;
        graphics.fill(left, BATTERY_Y, right - 1, bottom, TEXT_COLOR);
        graphics.fill(right - 1, BATTERY_Y + 3, right, bottom - 3, TEXT_COLOR);
        int inside = BATTERY_WIDTH - 3;
        int filled = Mth.ceil(inside * menu.charge() / 100F);
        graphics.fill(left + 1, BATTERY_Y + 1, left + 1 + inside, bottom - 1, BATTERY_EMPTY_COLOR);
        graphics.fill(left + 1, BATTERY_Y + 1, left + 1 + filled, bottom - 1, BatteryItem.barColor(menu.charge() / 100F));
        Component percent = Component.translatable(BATTERY_KEY, menu.charge());
        graphics.text(font, percent, left - BATTERY_GAP - font.width(percent), titleLabelY, TEXT_COLOR, false);
    }
}
