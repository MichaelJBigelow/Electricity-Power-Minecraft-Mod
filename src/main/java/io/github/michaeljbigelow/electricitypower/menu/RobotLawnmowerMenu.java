package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import io.github.michaeljbigelow.electricitypower.robot.MowerPlants;
import io.github.michaeljbigelow.electricitypower.robot.RobotLawnmower;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** The dialog of the Robot Lawnmower. After the buttons of every robot, it has the ones that choose the plants. */
public class RobotLawnmowerMenu extends RobotMenu {
    /** There is room for one more row of buttons than in the usual dialog. */
    public static final int EXTRA_HEIGHT = 18;

    public static final int ALL_BUTTON = BUTTONS;
    public static final int NONE_BUTTON = BUTTONS + 1;
    public static final int DEFAULT_BUTTON = BUTTONS + 2;
    private static final int PLANT_BUTTONS = BUTTONS + 3;
    /** A number is sent to the client with 16 bits. The first one is the sign. */
    private static final int PLANTS_PER_NUMBER = 15;

    private final @Nullable RobotLawnmower mower;
    private final List<Block> plants = MowerPlants.selectable();
    /** One bit for each plant. */
    private final List<DataSlot> cut = IntStream.range(0, Math.ceilDiv(plants.size(), PLANTS_PER_NUMBER))
            .mapToObj(i -> addDataSlot(DataSlot.standalone())).toList();

    /** On the client. */
    public RobotLawnmowerMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(RobotLawnmower.BIN_SIZE), null);
    }

    public RobotLawnmowerMenu(int containerId, Inventory inventory, Container bin, @Nullable RobotLawnmower mower) {
        super(ModMenuTypes.ROBOT_LAWNMOWER.get(), containerId, inventory, bin, EXTRA_HEIGHT, mower);
        this.mower = mower;
        show(mower == null ? MowerPlants.DEFAULT : mower.plants());
    }

    /** The plants to choose from. */
    public List<Block> plants() {
        return plants;
    }

    /** @param index the number of a plant in {@link #plants} */
    public static int plantButton(int index) {
        return PLANT_BUTTONS + index;
    }

    public boolean isCut(int index) {
        return (cut.get(index / PLANTS_PER_NUMBER).get() >> index % PLANTS_PER_NUMBER & 1) != 0;
    }

    private void show(MowerPlants chosen) {
        for (int number = 0; number < cut.size(); number++) {
            int bits = 0;
            for (int bit = 0; bit < PLANTS_PER_NUMBER; bit++) {
                int index = number * PLANTS_PER_NUMBER + bit;
                if (index < plants.size() && chosen.cuts(plants.get(index).defaultBlockState())) {
                    bits |= 1 << bit;
                }
            }
            cut.get(number).set(bits);
        }
    }

    /** Somebody else may change the plants while the dialog is open. */
    @Override
    public void broadcastChanges() {
        if (mower != null) {
            show(mower.plants());
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < BUTTONS) {
            return super.clickMenuButton(player, buttonId);
        }
        int clicked = buttonId - PLANT_BUTTONS;
        if (clicked >= plants.size()) {
            return false;
        }
        MowerPlants chosen;
        if (buttonId == ALL_BUTTON) {
            chosen = MowerPlants.of(plant -> true);
        } else if (buttonId == NONE_BUTTON) {
            chosen = MowerPlants.of(plant -> false);
        } else if (buttonId == DEFAULT_BUTTON) {
            chosen = MowerPlants.DEFAULT;
        } else {
            chosen = MowerPlants.of(plant -> {
                int index = plants.indexOf(plant);
                return index >= 0 && isCut(index) != (index == clicked);
            });
        }
        if (mower != null) {
            mower.setPlants(chosen);
        }
        show(chosen);
        return true;
    }
}
