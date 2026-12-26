package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonMath;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block that a Variable Piston moves by one block. It pushes everybody who is in its way. The server and the client both do
 * this, because the client decides where its own player is.
 */
public class VariablePistonMovingBlockEntity extends BlockEntity {
    /** A little more than necessary, so that the entity does not touch the block. */
    private static final double GAP = 0.01;
    /** How far above a honey block an entity still sticks to it. */
    private static final double HONEY_HEIGHT = 0.5;
    /** The direction in which this thread pushes an entity right now. Blocks that move the same way must not stop it. */
    private static final ThreadLocal<Direction> PUSHING = new ThreadLocal<>();

    private BlockPos piston = BlockPos.ZERO;
    private BlockState movedState = Blocks.AIR.defaultBlockState();
    /** The plate of a sticky piston that leaves this position while the block that it pulls arrives. Otherwise air. */
    private BlockState plate = Blocks.AIR.defaultBlockState();
    private Direction direction = Direction.NORTH;
    /** Whether the block ends up at this position. Otherwise it starts here and leaves. */
    private boolean arrives = true;
    private int ticksPerBlock = 1;
    private int ticks;
    private int previousTicks;

    public VariablePistonMovingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VARIABLE_PISTON_MOVING.get(), pos, state);
    }

    /**
     * @param isContinued whether the block was already moving in the same way. The client then draws it without a stop: it is
     *     still on the last bit of the way before
     */
    void start(BlockPos piston, BlockState movedState, Direction direction, boolean arrives, int ticksPerBlock,
            boolean isContinued) {
        this.piston = piston.immutable();
        this.movedState = movedState;
        plate = Blocks.AIR.defaultBlockState();
        this.direction = direction;
        this.arrives = arrives;
        this.ticksPerBlock = ticksPerBlock;
        ticks = 0;
        previousTicks = isContinued ? -1 : 0;
        setChanged();
    }

    /** Takes the plate along that pulls this block. */
    void addPlate(BlockState plate) {
        this.plate = plate;
        setChanged();
    }

    boolean hasPlate() {
        return !plate.isAir();
    }

    boolean arrives() {
        return arrives;
    }

    public BlockState movedState() {
        return movedState;
    }

    /** The plate that pulls the block, or air. It is always one block ahead of it. */
    public BlockState plate() {
        return plate;
    }

    public Direction direction() {
        return direction;
    }

    boolean isMovedBy(BlockPos pos) {
        return piston.equals(pos);
    }

    boolean isDone() {
        return ticks >= ticksPerBlock;
    }

    /** Where the block is, compared to its position in the world. */
    public Vec3 offset(float partialTicks) {
        return offset(Mth.lerp((double) partialTicks, previousTicks, ticks));
    }

    private Vec3 offset(double atTicks) {
        return direction.getUnitVec3().scale(atTicks / ticksPerBlock - (arrives ? 1 : 0));
    }

    void advance() {
        previousTicks = ticks;
        if (level == null || isDone()) {
            return;
        }
        pushEntities(level);
        carryEntities(level);
        ticks++;
        setChanged();
    }

    private void pushEntities(Level level) {
        VoxelShape shape = shapeWithPlate(level);
        if (shape.isEmpty()) {
            return;
        }
        double distance = 1.0 / ticksPerBlock;
        List<AABB> ways = shape.toAabbs().stream()
                .map(box -> PistonMath.getMovementArea(box.move(worldPosition).move(offset((double) ticks)), direction, distance)).toList();
        AABB everything = ways.stream().reduce(AABB::minmax).orElseThrow();
        for (Entity entity : level.getEntities(null, everything)) {
            if (entity.getPistonPushReaction() == PushReaction.IGNORE_ENTITY) {
                continue;
            }
            AABB box = entity.getBoundingBox();
            double needed = 0;
            for (AABB way : ways) {
                if (way.intersects(box)) {
                    needed = Math.max(needed, overlap(way, box));
                }
            }
            if (needed <= 0) {
                continue;
            }
            // The plate is in front of a block that is pulled.
            if (movedState.isSlimeBlock() && !hasPlate() && entity.canSimulateMovement()) {
                entity.setDeltaMovement(entity.getDeltaMovement().with(direction.getAxis(), direction.getAxisDirection().getStep()));
            }
            push(entity, Math.min(needed, distance) + GAP);
        }
    }

    /** How far an entity has to move to be out of the way. */
    private double overlap(AABB way, AABB entity) {
        Direction.Axis axis = direction.getAxis();
        return direction.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? way.max(axis) - entity.min(axis) : entity.max(axis) - way.min(axis);
    }

    /** Honey takes along who stands on it, as on a normal piston. */
    private void carryEntities(Level level) {
        if (!movedState.is(Blocks.HONEY_BLOCK) || direction.getAxis().isVertical()) {
            return;
        }
        double top = movedState.getCollisionShape(level, worldPosition).max(Direction.Axis.Y);
        AABB above = new AABB(0, top, 0, 1, top + HONEY_HEIGHT, 1).move(worldPosition).move(offset((double) ticks));
        for (Entity entity : level.getEntities(null, above)) {
            if (entity.getPistonPushReaction() == PushReaction.PUSH_PULL && entity.onGround()
                    && entity.getX() >= above.minX && entity.getX() <= above.maxX
                    && entity.getZ() >= above.minZ && entity.getZ() <= above.maxZ) {
                push(entity, 1.0 / ticksPerBlock);
            }
        }
    }

    private void push(Entity entity, double distance) {
        PUSHING.set(direction);
        try {
            Vec3 before = entity.position();
            entity.move(MoverType.PISTON, direction.getUnitVec3().scale(distance));
            entity.applyEffectsFromBlocks(before, entity.position());
            entity.removeLatestMovementRecording();
        } finally {
            PUSHING.remove();
        }
    }

    VoxelShape collisionShape(BlockGetter level) {
        if (PUSHING.get() == direction && !isDone()) {
            return Shapes.empty();
        }
        Vec3 offset = offset((double) ticks);
        return shapeWithPlate(level).move(offset.x, offset.y, offset.z);
    }

    private VoxelShape shapeWithPlate(BlockGetter level) {
        VoxelShape shape = movedState.getCollisionShape(level, worldPosition);
        return hasPlate() ? Shapes.or(shape, plate.getCollisionShape(level, worldPosition)
                .move(direction.getStepX(), direction.getStepY(), direction.getStepZ())) : shape;
    }

    /** Turns into the block that has moved here. It drops if it cannot stay. */
    void land(ServerLevel level) {
        BlockPos pos = worldPosition;
        BlockState state = movedState;
        BlockState fitting = Block.updateFromNeighbourShapes(state, level, pos);
        if (fitting.isAir()) {
            level.setBlock(pos, state, Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_INVISIBLE);
            Block.updateOrDestroy(state, fitting, level, pos, Block.UPDATE_ALL);
            return;
        }
        // The water stays behind.
        if (fitting.getValueOrElse(BlockStateProperties.WATERLOGGED, false)) {
            fitting = fitting.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        level.setBlock(pos, fitting, Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
        level.neighborChanged(pos, fitting.getBlock(), null);
    }

    /** If its piston does not know about it, for example after a command has copied it, nobody else would ever do this. */
    void landWithoutPiston(ServerLevel level) {
        if (level.isLoaded(piston)
                && !(level.getBlockEntity(piston) instanceof VariablePistonBlockEntity owner && owner.moves(worldPosition))) {
            land(level);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("piston", BlockPos.CODEC, piston);
        output.store("block_state", BlockState.CODEC, movedState);
        output.store("plate", BlockState.CODEC, plate);
        output.store("direction", Direction.CODEC, direction);
        output.putBoolean("arrives", arrives);
        output.putInt("ticks_per_block", ticksPerBlock);
        output.putInt("ticks", ticks);
        output.putInt("previous_ticks", previousTicks);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        piston = input.read("piston", BlockPos.CODEC).orElse(BlockPos.ZERO);
        movedState = input.read("block_state", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
        plate = input.read("plate", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
        direction = input.read("direction", Direction.CODEC).orElse(Direction.NORTH);
        arrives = input.getBooleanOr("arrives", true);
        ticksPerBlock = Math.max(1, input.getIntOr("ticks_per_block", 1));
        ticks = input.getIntOr("ticks", 0);
        previousTicks = input.getIntOr("previous_ticks", ticks);
    }
}
