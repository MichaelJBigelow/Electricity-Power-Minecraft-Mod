package io.github.michaeljbigelow.electricitypower.menu;

import io.github.michaeljbigelow.electricitypower.power.FaceWirings;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNode;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.registry.ModMenuTypes;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * The dialog of the Config Tool. It has no slots, only buttons that change the block right away. The client reads the settings
 * from its own world, which is always up to date.
 */
public class ConfigToolMenu extends AbstractContainerMenu {
    private static final Direction[] SIDES = Direction.values();
    private static final int SETTINGS = FaceSetting.values().length;
    /** As for the dialogs of other blocks. */
    private static final double EXTRA_DISTANCE = 4;

    private final Level level;
    private final BlockPos pos;

    /** Opens the dialog, and tells the client which block it is about. */
    public record Provider(Component getDisplayName, BlockPos pos) implements MenuProvider {
        @Override
        public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
            return new ConfigToolMenu(containerId, inventory, pos);
        }

        @Override
        public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
            buffer.writeBlockPos(pos);
        }
    }

    /** On the client. */
    public ConfigToolMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public ConfigToolMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.CONFIG_TOOL.get(), containerId);
        this.level = inventory.player.level();
        this.pos = pos.immutable();
    }

    /** The button that gives a side a setting. */
    public static int button(Direction side, FaceSetting setting) {
        return side.ordinal() * SETTINGS + setting.ordinal();
    }

    public Level level() {
        return level;
    }

    public BlockPos pos() {
        return pos;
    }

    public BlockState state() {
        return level.getBlockState(pos);
    }

    /** What a side does right now. */
    public FaceSetting setting(Direction side) {
        BlockState state = state();
        return state.getBlock() instanceof PowerNode node
                ? FaceSetting.of(node.describeNode(state, FaceWirings.at(level, pos)), Faces.face(side)) : FaceSetting.DISABLED;
    }

    /** What the player can choose for a side, or nothing if it is locked. */
    public Set<FaceSetting> options(Direction side) {
        BlockState state = state();
        return state.getBlock() instanceof PowerNode node ? node.faceOptions(state, side) : FaceSetting.LOCKED;
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId < 0 || buttonId >= SIDES.length * SETTINGS || !player.mayBuild()
                || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        FaceSetting setting = FaceSetting.byIndex(buttonId % SETTINGS);
        if (!FaceWirings.choose(serverLevel, pos, SIDES[buttonId / SETTINGS], setting)) {
            return false;
        }
        // The same as turning a wire with the wrench.
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state()));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockState state = state();
        return state.getBlock() instanceof PowerNode node && node.isConfigurable(state)
                && player.isWithinBlockInteractionRange(pos, EXTRA_DISTANCE);
    }

    /** There are no slots to move anything from. */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }
}
