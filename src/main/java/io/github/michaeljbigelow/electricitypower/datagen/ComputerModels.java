package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.block.ComputerBlock;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.Set;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Computer: a silver case that leans back, with a screen in a black frame and two floppy drives, and a keyboard
 * in front of it. The front is in the north, and the plug in the south. ComputerBlock has the same shape.
 */
final class ComputerModels {
    /** A view of the whole front. Every part of it shows the pixels at its own place. */
    private static final TextureSlot FRONT = TextureSlot.FRONT;
    private static final TextureSlot VENTS = TextureSlot.create("vents");
    private static final TextureSlot KEYBOARD = TextureSlot.create("keyboard");
    private static final TextureSlot SCREEN = TextureSlot.create("screen");

    private static final int GLOW = 15;
    /** How far the front leans back, in degrees. */
    private static final float FRONT_ANGLE = 11;
    /** How far the keyboard rises to the back. */
    private static final float KEYBOARD_ANGLE = -7;
    /** Keeps parts that go through each other from flickering. */
    private static final float TINY = 0.02F;

    private ComputerModels() {
    }

    static void create(BlockModelGenerators blockModels) {
        Block computer = ModBlocks.COMPUTER.get();
        TextureMapping off = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(computer, "_side"))
                .put(FRONT, TextureMapping.getBlockTexture(computer, "_front"))
                .put(TextureSlot.BACK, TextureMapping.getBlockTexture(computer, "_back"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(computer, "_side"))
                .put(VENTS, TextureMapping.getBlockTexture(computer, "_side_vents"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(computer, "_top"))
                .put(KEYBOARD, TextureMapping.getBlockTexture(computer, "_keyboard"))
                .put(SCREEN, TextureMapping.getBlockTexture(computer, "_screen"));
        TextureMapping on = off.copyAndUpdate(SCREEN, TextureMapping.getBlockTexture(computer, "_screen_on"));
        MultiVariant idle = BlockModelGenerators.plainVariant(shape(0).create(computer, off, blockModels.modelOutput));
        MultiVariant running = BlockModelGenerators.plainVariant(
                shape(GLOW).createWithSuffix(computer, "_on", on, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(computer)
                .with(PropertyDispatch.initial(ComputerBlock.POWERED, ComputerBlock.ON)
                        .generate((powered, isOn) -> powered && isOn ? running : idle))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    /** @param glow how much the screen glows, or 0 while the Computer is off */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(FRONT).requiredTextureSlot(TextureSlot.BACK).requiredTextureSlot(TextureSlot.SIDE)
                .requiredTextureSlot(VENTS).requiredTextureSlot(TextureSlot.TOP).requiredTextureSlot(KEYBOARD)
                .requiredTextureSlot(SCREEN);
        // The base is lower below the keyboard.
        model.element(base -> base.from(0, 0, 0).to(16, 2, 7).allFacesExcept((side, face) -> {
            face.texture(side == Direction.NORTH ? FRONT : TextureSlot.SIDE);
            if (side != Direction.UP) {
                face.cullface(side);
            }
        }, Set.of(Direction.SOUTH)));
        model.element(base -> base.from(0, 0, 7).to(16, 3, 16).allFacesExcept((side, face) -> {
            face.texture(side == Direction.SOUTH ? TextureSlot.BACK : TextureSlot.SIDE);
            if (side != Direction.NORTH) {
                face.cullface(side);
            }
        }, Set.of(Direction.UP)));
        // A little wider than the base, because the top of the base would show up as a dashed line next to it.
        model.element(keyboard -> keyboard.from(-TINY, 0.8F, -TINY).to(16 + TINY, 2, 7.2F)
                .rotation(turn -> turn.origin(8, 2, 0).singleAxis(Direction.Axis.X, KEYBOARD_ANGLE))
                .allFacesExcept((side, face) -> {
                    if (side == Direction.UP) {
                        // As the player in front of it sees it, and not from the back.
                        face.texture(KEYBOARD).uvs(16, 7.5F, 0, 0);
                    } else {
                        face.texture(TextureSlot.SIDE);
                    }
                }, Set.of(Direction.DOWN, Direction.SOUTH)));
        // The case behind the front.
        model.element(housing -> housing.from(0, 3, 9.2F).to(16, 14, 16).allFacesExcept((side, face) -> {
            face.texture(switch (side) {
                case SOUTH -> TextureSlot.BACK;
                case UP -> TextureSlot.TOP;
                default -> VENTS;
            });
            if (side != Direction.UP) {
                face.cullface(side);
            }
        }, Set.of(Direction.NORTH, Direction.DOWN)));

        // The front.
        front(model, TINY, 3, 16 - TINY, 14.2F, 7, 12);
        // The frame around the screen.
        front(model, 5.5F, 12.25F, 15, 13, 6.5F, 7);
        front(model, 5.5F, 4, 15, 4.75F, 6.5F, 7);
        front(model, 14.25F, 4.75F, 15, 12.25F, 6.5F, 7);
        front(model, 5.5F, 4.75F, 6.25F, 12.25F, 6.5F, 7);
        // The floppy drives.
        front(model, 0.75F, 9, 4.75F, 12.75F, 6.7F, 7);
        front(model, 0.75F, 4.25F, 4.75F, 8, 6.7F, 7);
        model.element(screen -> screen.from(6.25F, 4.75F, 6.95F).to(14.25F, 12.25F, 6.95F).lightEmission(glow)
                .rotation(turn -> turn.origin(8, 3, 7).singleAxis(Direction.Axis.X, FRONT_ANGLE))
                .face(Direction.NORTH, face -> face.texture(SCREEN).uvs(0, 0, 16, 15)));
        return model.build();
    }

    /** A box that leans back. */
    private static void front(ExtendedModelTemplateBuilder model, float x0, float y0, float x1, float y1, float z0, float z1) {
        model.element(part -> part.from(x0, y0, z0).to(x1, y1, z1)
                .rotation(turn -> turn.origin(8, 3, 7).singleAxis(Direction.Axis.X, FRONT_ANGLE))
                .allFacesExcept((side, face) -> face.texture(side == Direction.NORTH || z1 <= 7 ? FRONT : TextureSlot.SIDE),
                        Set.of(Direction.SOUTH)));
    }
}
