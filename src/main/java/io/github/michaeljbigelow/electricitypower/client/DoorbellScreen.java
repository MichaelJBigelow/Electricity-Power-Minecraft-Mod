package io.github.michaeljbigelow.electricitypower.client;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.DoorbellChime;
import io.github.michaeljbigelow.electricitypower.menu.DoorbellMenu;
import io.github.michaeljbigelow.electricitypower.registry.ModSounds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** The dialog of the Doorbell: a button for each chime. A click chooses the chime and plays it, but only for this player. */
public class DoorbellScreen extends AbstractContainerScreen<DoorbellMenu> {
    private static final String KEY = "container.electricitypower.doorbell.";
    public static final String CHOOSE_KEY = KEY + "choose";
    public static final String POWER_KEY = KEY + "power";
    public static final String NO_POWER_KEY = KEY + "no_power";

    private static final Identifier BACKGROUND = ElectricityPower.id("textures/gui/container/doorbell.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int WARNING_COLOR = 0xFFA02020;
    private static final int CHOSEN_COLOR = 0xFFD9722E;

    private static final int LEFT = 8;
    private static final int CHOOSE_Y = 21;
    private static final int BUTTONS_Y = 36;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_DISTANCE = 26;
    /** The frame around the chosen chime. */
    private static final int EDGE = 2;
    private static final int STATUS_Y = 147;
    private static final float PREVIEW_VOLUME = 0.6F;

    private final Map<DoorbellChime, ChimeButton> buttons = new EnumMap<>(DoorbellChime.class);
    private @Nullable SoundInstance preview;

    public DoorbellScreen(DoorbellMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    public static String nameKey(DoorbellChime chime) {
        return KEY + "chime." + chime.getSerializedName();
    }

    @Override
    protected void init() {
        super.init();
        for (DoorbellChime chime : DoorbellChime.values()) {
            buttons.put(chime, addRenderableWidget(new ChimeButton(leftPos + LEFT + EDGE,
                    topPos + BUTTONS_Y + chime.ordinal() * BUTTON_DISTANCE, imageWidth - 2 * (LEFT + EDGE), chime)));
        }
        setInitialFocus(buttons.get(menu.chime()));
    }

    /** Also plays the chime that is chosen already, so that the player can hear it again. */
    private void choose(DoorbellChime chime) {
        if (menu.clickMenuButton(minecraft.player, chime.ordinal())) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, chime.ordinal());
        }
        stopPreview();
        preview = SimpleSoundInstance.forUI(ModSounds.DOORBELL.get(chime), 1.0F, PREVIEW_VOLUME);
        minecraft.getSoundManager().play(preview);
    }

    private void stopPreview() {
        if (preview != null) {
            minecraft.getSoundManager().stop(preview);
            preview = null;
        }
    }

    @Override
    public void removed() {
        super.removed();
        stopPreview();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
        ChimeButton chosen = buttons.get(menu.chime());
        graphics.fill(chosen.getX() - EDGE, chosen.getY() - EDGE, chosen.getRight() + EDGE, chosen.getBottom() + EDGE, CHOSEN_COLOR);
    }

    /** There is no inventory, so its title is left out. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        graphics.text(font, Component.translatable(CHOOSE_KEY), titleLabelX, CHOOSE_Y, TEXT_COLOR, false);
        String status = menu.isPowered() ? POWER_KEY : menu.isOverloaded() ? MachineScreen.OVERLOADED_KEY : NO_POWER_KEY;
        graphics.text(font, Component.translatable(status), titleLabelX, STATUS_Y, menu.isPowered() ? TEXT_COLOR : WARNING_COLOR, false);
    }

    private final class ChimeButton extends Button.Plain {
        ChimeButton(int x, int y, int width, DoorbellChime chime) {
            super(x, y, width, BUTTON_HEIGHT, Component.translatable(nameKey(chime)), button -> choose(chime), DEFAULT_NARRATION);
        }

        /** The chime plays instead. */
        @Override
        public void playDownSound(SoundManager soundManager) {
        }
    }
}
