package io.github.michaeljbigelow.electricitypower.registry;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.robot.RobotLawnmower;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Things of the mod that move through the world. */
public final class ModEntityTypes {
    private static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(ElectricityPower.MOD_ID);

    /** As big as a slab. It is a tiny bit narrower, so that it fits between two blocks. */
    public static final DeferredHolder<EntityType<?>, EntityType<RobotLawnmower>> ROBOT_LAWNMOWER =
            ENTITY_TYPES.registerEntityType("robot_lawnmower", RobotLawnmower::new, MobCategory.MISC,
                    builder -> builder.sized(0.96F, 0.5F).eyeHeight(0.4F).clientTrackingRange(8).noLootTable());

    /** Narrow enough for an open door, and flat like a real one. */
    public static final DeferredHolder<EntityType<?>, EntityType<RoboticVacuum>> ROBOTIC_VACUUM =
            ENTITY_TYPES.registerEntityType("robotic_vacuum", RoboticVacuum::new, MobCategory.MISC,
                    builder -> builder.sized(0.6F, 0.25F).eyeHeight(0.2F).clientTrackingRange(8).noLootTable());

    private ModEntityTypes() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ROBOT_LAWNMOWER.get(), RobotLawnmower.createAttributes().build());
            event.put(ROBOTIC_VACUUM.get(), RoboticVacuum.createAttributes().build());
        });
    }
}
