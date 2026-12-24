package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.robot.RoboticVacuum;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** The dialog of the Robotic Vacuum. It has only what every robot has. */
public class RoboticVacuumMenu extends RobotMenu {
    /** On the client. */
    public RoboticVacuumMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(RoboticVacuum.BIN_SIZE), null);
    }

    public RoboticVacuumMenu(int containerId, Inventory inventory, Container bin, @Nullable RoboticVacuum vacuum) {
        super(ModMenuTypes.ROBOTIC_VACUUM.get(), containerId, inventory, bin, 0, vacuum);
    }
}
