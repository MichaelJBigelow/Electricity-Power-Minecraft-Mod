package io.github.michaeljbigelow.electricitypower.datagen;

import io.github.michaeljbigelow.electricitypower.client.RobotRenderer;
import io.github.michaeljbigelow.electricitypower.robot.RobotStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.CustomModelDataProperty;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.template.ExtendedModelTemplateBuilder;

/** What the models of all robots have in common: there is one for each color of the light, and RobotRenderer chooses it. */
final class RobotModels {
    /** The texture of the light at the top. */
    static final TextureSlot LIGHT = TextureSlot.create("light");

    private static final int GLOW = 15;

    private RobotModels() {
    }

    /**
     * @param shape makes the model from how much its light glows. It needs the texture slot {@link #LIGHT}
     * @param slots the other texture slots. The textures have the same names
     */
    static void create(ItemModelGenerators itemModels, Item robot, IntFunction<ModelTemplate> shape, TextureSlot... slots) {
        List<SelectItemModel.SwitchCase<String>> cases = new ArrayList<>();
        for (RobotStatus.Light light : RobotStatus.Light.values()) {
            if (light != RobotStatus.Light.NONE) {
                String name = RobotRenderer.lightName(light);
                cases.add(ItemModelUtils.when(name, model(itemModels, robot, "_" + name, name, shape.apply(GLOW), slots)));
            }
        }
        // The item itself has no light.
        itemModels.itemModelOutput.accept(robot, ItemModelUtils.select(new CustomModelDataProperty(0),
                model(itemModels, robot, "", RobotRenderer.lightName(RobotStatus.Light.NONE), shape.apply(0), slots), cases));
    }

    private static ItemModel.Unbaked model(ItemModelGenerators itemModels, Item robot, String suffix, String light,
            ModelTemplate shape, TextureSlot... slots) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getItemTexture(robot, "_base"))
                .put(LIGHT, TextureMapping.getItemTexture(robot, "_light_" + light));
        for (TextureSlot slot : slots) {
            textures.put(slot, TextureMapping.getItemTexture(robot, "_" + slot.getId()));
        }
        return ItemModelUtils.plainModel(
                shape.create(ModelLocationUtils.getModelLocation(robot, suffix), textures, itemModels.modelOutput));
    }

    static void box(ExtendedModelTemplateBuilder model, float x0, float y0, float z0, float x1, float y1, float z1,
            TextureSlot texture) {
        model.element(box -> box.from(x0, y0, z0).to(x1, y1, z1).allFaces((side, face) -> face.texture(texture)));
    }
}
