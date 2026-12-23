package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.registry.ModItems;
import java.util.Set;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/**
 * The look of the Robotic Vacuum: a flat disc with a turret that looks around, a light at the front and a brush at a corner. The
 * front is in the north. RobotRenderer draws the same models in the world, but smaller.
 */
final class RoboticVacuumModels {
    /** Rings around the middle. Every bar of a disc is turned, so the texture has to look the same from everywhere. */
    private static final TextureSlot TOP = TextureSlot.TOP;
    private static final TextureSlot SIDE = TextureSlot.SIDE;
    private static final TextureSlot BASE = TextureSlot.create("base");
    private static final TextureSlot CONTACT = TextureSlot.create("contact");

    private static final int CENTER = 8;

    private RoboticVacuumModels() {
    }

    static void create(ItemModelGenerators itemModels) {
        RobotModels.create(itemModels, ModItems.ROBOTIC_VACUUM.get(), RoboticVacuumModels::shape, TOP, SIDE, BASE, CONTACT);
    }

    /** @param glow how much the light at the top glows */
    private static ModelTemplate shape(int glow) {
        ExtendedModelTemplateBuilder model = ExtendedModelTemplateBuilder.builder()
                .parent(Identifier.withDefaultNamespace("block/block")).requiredTextureSlot(TextureSlot.PARTICLE)
                .requiredTextureSlot(TOP).requiredTextureSlot(SIDE).requiredTextureSlot(BASE)
                .requiredTextureSlot(CONTACT).requiredTextureSlot(RobotModels.LIGHT);
        // It is flat, so it would be small and at the bottom of its slot.
        model.transform(ItemDisplayContext.GUI, slot -> slot.rotation(40, 225, 0).translation(0, 3.5F, 0).scale(0.85F));
        disc(model, CENTER, 8, 1, 4.5F, TOP, SIDE);
        disc(model, CENTER, 7, 4.5F, 5, TOP, SIDE);
        // The turret with the sensor is a bit behind the middle.
        disc(model, 10, 2, 5, 6.2F, BASE, BASE);
        model.element(light -> light.from(6.5F, 5, 2.5F).to(9.5F, 5.3F, 3.5F).lightEmission(glow)
                .allFacesExcept((side, face) -> face.texture(RobotModels.LIGHT).uvs(0, 0, 16, 16), Set.of(Direction.DOWN)));
        // It charges through these.
        RobotModels.box(model, 5, 1.5F, 15.5F, 7, 2.5F, 16.1F, CONTACT);
        RobotModels.box(model, 9, 1.5F, 15.5F, 11, 2.5F, 16.1F, CONTACT);
        // The wheels, and the brush that sweeps the corners.
        RobotModels.box(model, 3, 0, 6.5F, 4, 1, 9.5F, BASE);
        RobotModels.box(model, 12, 0, 6.5F, 13, 1, 9.5F, BASE);
        RobotModels.box(model, 11.5F, 0.2F, 2, 15.5F, 0.5F, 2.5F, BASE);
        RobotModels.box(model, 13.25F, 0.2F, 0.25F, 13.75F, 0.5F, 4.25F, BASE);
        return model.build();
    }

    /** Eight bars through the middle, each one turned a little further, make a disc with sixteen corners. */
    private static void disc(ExtendedModelTemplateBuilder model, float centerZ, float radius, float y0, float y1, TextureSlot top,
            TextureSlot side) {
        float half = radius * (float) Math.tan(Math.toRadians(11.25));
        for (int bar = 0; bar < 8; bar++) {
            // A model can only be turned by up to 45 degrees, so the last three bars lie across.
            boolean across = bar >= 5;
            float angle = 22.5F * (across ? bar - 6 : bar - 2);
            float x = across ? radius : half;
            float z = across ? half : radius;
            // The tops of the bars must not be at the same place, because they would flicker.
            float inset = bar * 0.01F;
            Direction.Axis hidden = across ? Direction.Axis.Z : Direction.Axis.X;
            Set<Direction> hiddenSides = Set.of(Direction.get(Direction.AxisDirection.NEGATIVE, hidden),
                    Direction.get(Direction.AxisDirection.POSITIVE, hidden));
            model.element(part -> part.from(CENTER - x, y0 + inset, centerZ - z).to(CENTER + x, y1 - inset, centerZ + z)
                    .rotation(turn -> turn.origin(CENTER, 0, centerZ).singleAxis(Direction.Axis.Y, angle))
                    .allFacesExcept((face, builder) -> builder.texture(face == Direction.UP ? top : face == Direction.DOWN ? BASE : side),
                            hiddenSides));
        }
    }
}
