package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.robot.MowerPlants;
import io.github.michaeljbigelow.electricitypower.robot.RobotSettings;
import io.github.michaeljbigelow.electricitypower.wiring.WireEnd;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The kinds of data that the mod's items store. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ElectricityPower.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Battery>> BATTERY =
            DATA_COMPONENTS.registerComponentType("battery",
                    builder -> builder.persistent(Battery.CODEC).networkSynchronized(Battery.STREAM_CODEC));

    /** Present on a tool that is switched on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> SWITCHED_ON =
            DATA_COMPONENTS.registerComponentType("switched_on",
                    builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** The first side that was picked with a Wire Tool. Not saved, because it only matters until the second click. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WireEnd>> WIRE_START =
            DATA_COMPONENTS.registerComponentType("wire_start", builder -> builder.networkSynchronized(WireEnd.STREAM_CODEC));

    /** The vanilla block whose look a Paintbrush applies. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> FACADE =
            DATA_COMPONENTS.registerComponentType("facade",
                    builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));

    /** What a player chose in the dialog of a robot, while it is an item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RobotSettings>> ROBOT_SETTINGS =
            DATA_COMPONENTS.registerComponentType("robot_settings",
                    builder -> builder.persistent(RobotSettings.CODEC).networkSynchronized(RobotSettings.STREAM_CODEC));

    /** The plants that a player chose in the dialog of a Robot Lawnmower, while it is an item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MowerPlants>> MOWER_PLANTS =
            DATA_COMPONENTS.registerComponentType("mower_plants",
                    builder -> builder.persistent(MowerPlants.CODEC).networkSynchronized(MowerPlants.STREAM_CODEC));

    private ModDataComponents() {
    }
}
