package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.client.RobotRenderer;
import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.Set;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Robot Lawnmower: a flat shell on two large wheels at the back and two small ones at the front, with a light at
 * the top. It is as large as a slab, and its front is in the north. RobotRenderer draws the same models in the world.
 */
final class RobotLawnmowerModels {
    /** A view of the whole shell from above. Every part of it shows the pixels at its own place. */
    private static final TextureSlot TOP = TextureSlot.TOP;
    private static final TextureSlot SHELL = TextureSlot.create("shell");
    private static final TextureSlot BASE = TextureSlot.create("base");
    private static final TextureSlot WHEEL = TextureSlot.create("wheel");
    private static final TextureSlot CONTACT = TextureSlot.create("contact");

    /** The large wheels: where their axle is, and their radius. */
    private static final float AXLE = 11.5F;
    private static final float RADIUS = 3;

    private RobotLawnmowerModels() {
    }

    static void create(ItemModelGenerators itemModels) {
        RobotModels.create(itemModels, ModItems.ROBOT_LAWNMOWER.get(), RobotLawnmowerModels::shape, TOP, SHELL, BASE, WHEEL, CONTACT);
    }

    /** @param glow how much the light at the top glows */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TOP).requiredTextureSlot(SHELL).requiredTextureSlot(BASE).requiredTextureSlot(WHEEL)
                .requiredTextureSlot(CONTACT).requiredTextureSlot(RobotModels.LIGHT);
        RobotModels.box(model, 2, 1.5F, 1, 14, 3, 15, BASE);
        // The knives turn in here.
        RobotModels.box(model, 4, 0.5F, 4, 12, 1.5F, 10, BASE);
        // The bumper.
        RobotModels.box(model, 1, 2, 0, 15, 4, 1.5F, BASE);
        shell(model, 1.5F, 3, 1, 14.5F, 5.5F, 15);
        shell(model, 2.5F, 5.5F, 2.5F, 13.5F, 7, 14);
        // The field with the buttons and the light.
        shell(model, 5, 7, 4, 11, 7.5F, 11);
        model.element(light -> light.from(6, 7.5F, 4.5F).to(10, 8, 5.5F).lightEmission(glow)
                .allFacesExcept((side, face) -> face.texture(RobotModels.LIGHT).uvs(0, 0, 16, 16), Set.of(Direction.DOWN)));
        // It charges through these.
        RobotModels.box(model, 5, 3.5F, 15, 7, 4.5F, 16, CONTACT);
        RobotModels.box(model, 9, 3.5F, 15, 11, 4.5F, 16, CONTACT);
        largeWheel(model, 0, 1.5F);
        largeWheel(model, 14.5F, 16);
        RobotModels.box(model, 2.5F, 0, 1.5F, 4, 1.5F, 3.5F, BASE);
        RobotModels.box(model, 12, 0, 1.5F, 13.5F, 1.5F, 3.5F, BASE);
        return model.build();
    }

    private static void shell(ExtendedModelTemplateBuilder model, float x0, float y0, float z0, float x1, float y1, float z1) {
        model.element(shell -> shell.from(x0, y0, z0).to(x1, y1, z1)
                .allFacesExcept((side, face) -> face.texture(side == Direction.UP ? TOP : SHELL), Set.of(Direction.DOWN)));
    }

    /** Four bars through the axle, each one turned a little further, make a wheel with eight corners. */
    private static void largeWheel(ExtendedModelTemplateBuilder model, float x0, float x1) {
        float half = RADIUS * (float) Math.tan(Math.toRadians(22.5));
        for (int bar = 0; bar < 4; bar++) {
            // The sides of the bars must not be at the same place, because they would flicker.
            float inset = bar * 0.02F;
            float angle = bar == 3 ? 0 : 45 * (bar - 1);
            float height = bar == 3 ? half : RADIUS;
            float length = bar == 3 ? RADIUS : half;
            model.element(part -> part.from(x0 + inset, RADIUS - height, AXLE - length)
                    .to(x1 - inset, RADIUS + height, AXLE + length)
                    .rotation(turn -> turn.origin(8, RADIUS, AXLE).singleAxis(Direction.Axis.X, angle))
                    .allFaces((side, face) -> {
                        if (side.getAxis() == Direction.Axis.X) {
                            // The hub is in the middle of the texture.
                            face.texture(WHEEL).uvs(8 - length * 8 / RADIUS, 8 - height * 8 / RADIUS,
                                    8 + length * 8 / RADIUS, 8 + height * 8 / RADIUS);
                        } else {
                            face.texture(WHEEL).uvs(0, 0, 16, 2);
                        }
                    }));
        }
    }
}
