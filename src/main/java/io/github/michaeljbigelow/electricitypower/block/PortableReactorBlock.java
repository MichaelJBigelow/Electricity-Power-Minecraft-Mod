package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.item.HazmatSuit;
import io.github.michaeljbigelow.electricitypower.power.Faces;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.power.PowerSettings;
import io.github.michaeljbigelow.electricitypower.power.core.FaceSetting;
import io.github.michaeljbigelow.electricitypower.power.core.NodeDescriptor;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModDamageTypes;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Makes a lot of power on all sides except the front, without any fuel. A right-click turns it on and off. While it runs, it
 * hurts the players who are close to it, unless they wear a {@link HazmatSuit}.
 */
public class PortableReactorBlock extends PowerNodeBlock implements EntityBlock {
    /** The side with the window. No power comes out there. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the reactor runs. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** How many blocks there have to be between the reactor and a player who is safe. A player can just reach it from there. */
    public static final int RADIATION_RANGE = 3;
    /** A hazmat suit already wears out a little further away than the radiation hurts. */
    public static final int SUIT_RANGE = 4;
    /** One and a half hearts. In peaceful mode, the game heals about half of it again. */
    public static final float RADIATION_DAMAGE = 3;
    public static final int TICKS_BETWEEN_DAMAGE = 20;

    /** How likely the hum starts each time {@link #animateTick} is called, which is about every two seconds. */
    private static final double HUM_CHANCE = 0.4;

    private static final Map<Direction, NodeDescriptor> RUNNING = new EnumMap<>(Direction.class);
    private static final Map<Direction, NodeDescriptor> NOT_RUNNING = new EnumMap<>(Direction.class);

    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            RUNNING.put(front, NodeDescriptor.emitter(Faces.allExcept(front)));
            NOT_RUNNING.put(front, NodeDescriptor.idleEmitter(Faces.allExcept(front)));
        }
    }

    public PortableReactorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public NodeDescriptor describeNode(BlockState state) {
        return (state.getValue(LIT) ? RUNNING : NOT_RUNNING).get(state.getValue(FACING));
    }

    @Override
    public long supply(BlockState state, PowerSettings settings) {
        return settings.portableReactorSupply();
    }

    @Override
    public Set<FaceSetting> faceOptions(BlockState state, Direction side) {
        return side == state.getValue(FACING) ? FaceSetting.LOCKED : FaceSetting.OUTPUT_ONLY;
    }

    @Override
    public Direction front(BlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    /** A wire or a charging station is placed next to the reactor. With anything else, a click turns it on or off. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        return isPlacedAtGenerators(stack) ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            boolean on = !state.getValue(LIT);
            level.setBlockAndUpdate(pos, state.setValue(LIT, on));
            level.playSound(null, pos, on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS);
            level.gameEvent(player, on ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Hums while the reactor runs. Only called on the client, for blocks near the player. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextDouble() < HUM_CHANCE) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BEACON_AMBIENT,
                    SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PowerNodeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != ModBlockEntityTypes.POWER_NODE.get() || !state.getValue(LIT)
                || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> radiate(serverLevel, pos);
    }

    /** All reactors do this in the same tick. The game then only counts one of them, so two do not hurt more than one. */
    private static void radiate(ServerLevel level, BlockPos pos) {
        if (level.getGameTime() % TICKS_BETWEEN_DAMAGE != 0) {
            return;
        }
        DamageSource radiation = level.damageSources().source(ModDamageTypes.RADIATION);
        AABB dangerZone = new AABB(pos).inflate(RADIATION_RANGE);
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(SUIT_RANGE))) {
            if (player.getAbilities().invulnerable || player.isInvulnerableTo(level, radiation) || !player.isAlive()) {
                continue;
            }
            float damage = RADIATION_DAMAGE * HazmatSuit.exposure(player);
            HazmatSuit.wearOut(player);
            if (damage > 0 && dangerZone.intersects(player.getBoundingBox())) {
                player.hurtServer(level, radiation, damage);
            }
        }
    }
}
