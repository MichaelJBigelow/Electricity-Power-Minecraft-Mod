package io.github.michaeljbigelow.electricitypower.gametest;

import io.github.michaeljbigelow.electricitypower.ElectricityPower;
import io.github.michaeljbigelow.electricitypower.block.PowerNodeBlock;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerListener;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * A block that only exists for the tests. It takes power on every side but the east, writes down what the network tells
 * it, and emits power to the east while it has any.
 */
@EventBusSubscriber(modid = ElectricityPower.MOD_ID)
public class TestListenerBlock extends PowerNodeBlock implements PowerListener, EntityBlock {
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Not the namespace of the mod, so that the mod's data generation does not ask for a model and a loot table. */
    private static final Identifier ID = Identifier.fromNamespaceAndPath("electricitypower_test", "listener");
    private static final int INPUTS = Faces.allExcept(Direction.EAST);
    private static final NodeDescriptor OFF = NodeDescriptor.receiver(INPUTS);
    private static final NodeDescriptor ON = new NodeDescriptor(INPUTS, Faces.mask(Direction.EAST), true, false, false);

    private static final Map<BlockPos, List<Set<Direction>>> CALLS = new HashMap<>();
    private static TestListenerBlock instance;
    private static BlockEntityType<TestBlockEntity> blockEntityType;

    private static final class TestBlockEntity extends PowerNodeBlockEntity {
        TestBlockEntity(BlockPos pos, BlockState state) {
            super(blockEntityType, pos, state);
        }
    }

    private TestListenerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    static TestListenerBlock get() {
        return instance;
    }

    /** What the listener at this position was told so far, oldest first. */
    static List<Set<Direction>> calls(BlockPos pos) {
        return CALLS.getOrDefault(pos, List.of());
    }

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            instance = new TestListenerBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ID)));
            helper.register(ID, instance);
        });
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> {
            blockEntityType = new BlockEntityType<>(TestBlockEntity::new, Set.of(instance));
            helper.register(ID, blockEntityType);
        });
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return state.getValue(POWERED) ? ON : OFF;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestBlockEntity(pos, state);
    }

    @Override
    public void onPowerChanged(ServerLevel level, BlockPos pos, BlockState state, Set<Direction> poweredInputs) {
        CALLS.computeIfAbsent(pos.immutable(), key -> new ArrayList<>()).add(poweredInputs);
        level.setBlockAndUpdate(pos, state.setValue(POWERED, !poweredInputs.isEmpty()));
    }
}
