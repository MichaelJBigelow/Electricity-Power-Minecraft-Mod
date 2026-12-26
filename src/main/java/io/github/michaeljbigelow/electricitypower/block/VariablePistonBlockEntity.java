package io.github.michaeljbigelow.electricitypower.block;

import io.github.michaeljbigelow.electricitypower.piston.PistonSettings;
import io.github.michaeljbigelow.electricitypower.power.PowerNetwork;
import io.github.michaeljbigelow.electricitypower.power.PowerNodeBlockEntity;
import io.github.michaeljbigelow.electricitypower.registry.ModBlockEntityTypes;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Moves a Variable Piston, one block at a time. Before each of these steps, it looks at what is in front of the plate, in the
 * same way as a normal piston. A sticky one does that on the way back as well. During a step, everything that moves is a {@link VariablePistonMovingBlockEntity}. If something
 * cannot be pushed, the piston waits where it is and tries again.
 */
public class VariablePistonBlockEntity extends PowerNodeBlockEntity {
    /** How many game ticks pass until a piston that is blocked tries again. */
    public static final int TICKS_BETWEEN_TRIES = 5;

    // The arm does not tell the blocks around it when it changes, because that would break the piston.
    private static final int CHANGE_ARM = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int START_MOVING = CHANGE_ARM | Block.UPDATE_MOVE_BY_PISTON;

    /** What the piston is doing. */
    public enum Status {
        /** No power arrives. */
        NO_POWER,
        /** The circuit has too little power. */
        OVERLOADED,
        /** Something is in the way that it cannot push. */
        BLOCKED,
        POWERED
    }

    private enum Motion {
        NONE, OUT, IN
    }

    private PistonSettings settings = PistonSettings.DEFAULT;
    /** How many blocks in front of the piston belong to its arm, together with the one that the plate is moving in. */
    private int extension;
    private Motion motion = Motion.NONE;
    /** Where the blocks are that move at the moment. The plate is the last one. */
    private List<BlockPos> moving = List.of();

    private boolean powered;
    /** Whether the network has already said if there is power. Just after loading, it has not. */
    private boolean knowsPower;
    private boolean blocked;
    private long nextTry;

    public VariablePistonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.VARIABLE_PISTON.get(), pos, state);
    }

    public PistonSettings settings() {
        return settings;
    }

    /** A new speed counts from the next block on. */
    public void setSettings(PistonSettings settings) {
        this.settings = settings;
        nextTry = 0;
        setChanged();
        if (level instanceof ServerLevel serverLevel && !isRemoved()) {
            showSticky(serverLevel);
        }
    }

    /** Lets the plate look as it should. One that moves follows when it arrives. */
    private void showSticky(ServerLevel level) {
        BlockState state = getBlockState();
        if (state.getValue(VariablePistonBlock.STICKY) != settings.sticky()) {
            level.setBlock(worldPosition, state.setValue(VariablePistonBlock.STICKY, settings.sticky()), CHANGE_ARM);
        }
        BlockPos plate = inFront(extension);
        BlockState plateState = level.getBlockState(plate);
        if (extension > 0 && plateState.is(ModBlocks.VARIABLE_PISTON_ARM) && !plateState.equals(arm(true))) {
            level.setBlock(plate, arm(true), CHANGE_ARM);
        }
    }

    void setPowered(boolean powered) {
        this.powered = powered;
        knowsPower = true;
        nextTry = 0;
    }

    public Status status(ServerLevel level) {
        PowerNetwork network = PowerNetwork.get(level);
        if (network.poweredInputs(worldPosition).isEmpty()) {
            return Status.NO_POWER;
        }
        if (!network.canSupplyAppliances(worldPosition)) {
            return Status.OVERLOADED;
        }
        return blocked ? Status.BLOCKED : Status.POWERED;
    }

    /** How many blocks the arm takes up. */
    public int extension() {
        return extension;
    }

    public boolean isMoving() {
        return motion != Motion.NONE;
    }

    private Direction facing() {
        return getBlockState().getValue(VariablePistonBlock.FACING);
    }

    private BlockPos inFront(int distance) {
        return worldPosition.relative(facing(), distance);
    }

    boolean hasArmAt(BlockPos pos) {
        int distance = pos.distManhattan(worldPosition);
        return distance >= 1 && distance <= extension && inFront(distance).equals(pos);
    }

    boolean moves(BlockPos pos) {
        return moving.contains(pos);
    }

    void tick(ServerLevel level) {
        Motion before = motion;
        if (motion != Motion.NONE && !continueStep(level)) {
            return;
        }
        // Something that has just been pushed may have broken the piston.
        if (isRemoved() || !knowsPower || level.getGameTime() < nextTry) {
            return;
        }
        int wanted = powered ? settings.distance() : 0;
        blocked = false;
        if (extension < wanted) {
            if (startOut(level, before == Motion.OUT)) {
                started(level, Motion.OUT, before);
            } else {
                blocked = true;
                nextTry = level.getGameTime() + TICKS_BETWEEN_TRIES;
            }
        } else if (extension > wanted) {
            if (startIn(level, before == Motion.IN)) {
                started(level, Motion.IN, before);
            } else {
                nextTry = level.getGameTime() + TICKS_BETWEEN_TRIES;
            }
        }
    }

    /** Moves everything on by one tick. Returns whether that was the last one of this step. */
    private boolean continueStep(ServerLevel level) {
        for (BlockPos pos : moving) {
            if (!level.isLoaded(pos)) {
                return false;
            }
        }
        boolean isDone = true;
        for (VariablePistonMovingBlockEntity block : movingBlocks(level)) {
            block.advance();
            isDone &= block.isDone();
        }
        setChanged();
        if (isDone) {
            finishStep(level);
        }
        return isDone;
    }

    private List<VariablePistonMovingBlockEntity> movingBlocks(ServerLevel level) {
        List<VariablePistonMovingBlockEntity> blocks = new ArrayList<>();
        for (BlockPos pos : moving) {
            if (level.getBlockEntity(pos) instanceof VariablePistonMovingBlockEntity block && block.isMovedBy(worldPosition)) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    private void finishStep(ServerLevel level) {
        List<VariablePistonMovingBlockEntity> blocks = movingBlocks(level);
        Motion finished = motion;
        motion = Motion.NONE;
        moving = List.of();
        if (finished == Motion.OUT) {
            blocks.forEach(block -> block.land(level));
            if (!isRemoved()) {
                showSticky(level);
            }
            return;
        }
        BlockPos end = inFront(extension);
        extension--;
        List<VariablePistonMovingBlockEntity> pulled = blocks.stream().filter(VariablePistonMovingBlockEntity::arrives).toList();
        if (pulled.isEmpty() && level.getBlockState(end).is(ModBlocks.VARIABLE_PISTON_MOVING)) {
            level.setBlockAndUpdate(end, Blocks.AIR.defaultBlockState());
        }
        if (isRemoved()) {
            return;
        }
        if (extension > 0) {
            level.setBlock(inFront(extension), arm(true), CHANGE_ARM);
        } else {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(VariablePistonBlock.EXTENDED, false));
        }
        pulled.forEach(block -> block.land(level));
    }

    private void started(ServerLevel level, Motion started, Motion before) {
        motion = started;
        setChanged();
        if (before != started) {
            boolean out = started == Motion.OUT;
            level.playSound(null, worldPosition, out ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS,
                    0.5F, level.getRandom().nextFloat() * 0.2F + 0.6F);
            level.gameEvent(out ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, worldPosition,
                    GameEvent.Context.of(getBlockState()));
        }
    }

    private BlockState arm(boolean isHead) {
        return ModBlocks.VARIABLE_PISTON_ARM.get().defaultBlockState()
                .setValue(VariablePistonArmBlock.FACING, facing()).setValue(VariablePistonArmBlock.HEAD, isHead)
                .setValue(VariablePistonArmBlock.STICKY, isHead && settings.sticky());
    }

    /** Begins to push the plate out by one block, together with everything in front of it. Returns false if that is impossible. */
    private boolean startOut(ServerLevel level, boolean isContinued) {
        Direction facing = facing();
        BlockPos plate = inFront(extension);
        if (!isLoadedInFrontOf(level, plate)) {
            return false;
        }
        PistonStructureResolver resolver = new PistonStructureResolver(level, plate, facing, true);
        if (!resolver.resolve()) {
            return false;
        }
        move(level, resolver, true, isContinued);
        return true;
    }

    /** Looking at a block would load its chunk. */
    private boolean isLoadedInFrontOf(ServerLevel level, BlockPos plate) {
        for (int distance = 1; distance <= PistonStructureResolver.MAX_PUSH_DEPTH + 1; distance++) {
            if (!level.isLoaded(plate.relative(facing(), distance))) {
                return false;
            }
        }
        return true;
    }

    /** Begins to move the plate by one block, together with everything that the game has found. */
    private void move(ServerLevel level, PistonStructureResolver resolver, boolean out, boolean isContinued) {
        Direction direction = out ? facing() : facing().getOpposite();
        BlockPos plate = inFront(extension);
        List<BlockPos> destroyed = resolver.getToDestroy().reversed();
        List<BlockState> destroyedStates = destroyed.stream().map(level::getBlockState).toList();
        for (int i = 0; i < destroyed.size(); i++) {
            destroy(level, destroyed.get(i), destroyedStates.get(i), direction);
        }

        // From the far end on, so that every block finds an empty place. All are read before the first one moves.
        Map<BlockPos, BlockState> pushed = new LinkedHashMap<>();
        resolver.getToPush().reversed().forEach(pos -> pushed.put(pos, level.getBlockState(pos)));
        Map<BlockPos, BlockState> vacated = new LinkedHashMap<>(pushed);
        List<BlockPos> nowMoving = new ArrayList<>();
        int ticks = settings.ticksPerBlock(out);
        pushed.forEach((pos, state) -> {
            BlockPos target = pos.relative(direction);
            startMoving(level, target, state, direction, true, ticks, isContinued);
            vacated.remove(target);
            nowMoving.add(target);
        });
        BlockPos end = out ? plate.relative(direction) : plate;
        if (out) {
            startMoving(level, end, arm(true), direction, true, ticks, isContinued);
            vacated.remove(end);
            nowMoving.add(end);
            if (extension == 0) {
                level.setBlock(worldPosition, getBlockState().setValue(VariablePistonBlock.EXTENDED, true), CHANGE_ARM);
            } else {
                level.setBlock(plate, arm(false), CHANGE_ARM);
            }
            extension++;
        } else if (level.getBlockEntity(end) instanceof VariablePistonMovingBlockEntity pulled) {
            // The first block comes to where the plate still is, so both share that position.
            pulled.addPlate(arm(true));
        }
        moving = List.copyOf(nowMoving);

        // Only now, when everything is in its place, the blocks around hear about it.
        BlockState air = Blocks.AIR.defaultBlockState();
        vacated.keySet().forEach(pos -> level.setBlock(pos, air, START_MOVING));
        vacated.forEach((pos, state) -> {
            state.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            air.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            air.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
        });
        for (int i = 0; i < destroyed.size(); i++) {
            destroyedStates.get(i).updateIndirectNeighbourShapes(level, destroyed.get(i), Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(destroyed.get(i), destroyedStates.get(i).getBlock());
        }
        pushed.forEach((pos, state) -> level.updateNeighborsAt(pos, state.getBlock()));
        level.updateNeighborsAt(end, ModBlocks.VARIABLE_PISTON_ARM.get());
    }

    private static void destroy(ServerLevel level, BlockPos pos, BlockState state, Direction direction) {
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        Block.dropResources(state, level, pos, blockEntity);
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(state));
        state.onDestroyedByPushReaction(level, pos, direction, level.getFluidState(pos));
    }

    /**
     * Begins to pull the plate back by one block. A sticky one takes the block in front of it along if it can, and otherwise
     * leaves it there, like a normal piston. Returns false if it has to wait.
     */
    private boolean startIn(ServerLevel level, boolean isContinued) {
        BlockPos end = inFront(extension);
        if (level.getBlockState(end).is(ModBlocks.VARIABLE_PISTON_ARM)) {
            if (settings.sticky()) {
                if (!isLoadedInFrontOf(level, end)) {
                    return false;
                }
                if (canPull(level, end.relative(facing()))) {
                    // The game looks at what is in the way, and that must not be the plate.
                    level.setBlock(end, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_INVISIBLE);
                    PistonStructureResolver resolver =
                            new PistonStructureResolver(level, end.relative(facing(), -1), facing(), false);
                    if (resolver.resolve() && !resolver.getToPush().isEmpty()) {
                        move(level, resolver, false, isContinued);
                        return true;
                    }
                }
            }
            startMoving(level, end, arm(true), facing().getOpposite(), false, settings.ticksPerBlock(false), isContinued);
        }
        moving = List.of(end);
        return true;
    }

    /** The same blocks as for the sticky piston of the game. */
    private boolean canPull(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && PistonBaseBlock.isPushable(state, level, pos, facing().getOpposite(), false, facing())
                && (state.getPistonPushReaction() == PushReaction.PUSH_PULL || state.is(Blocks.PISTON)
                        || state.is(Blocks.STICKY_PISTON));
    }

    private void startMoving(ServerLevel level, BlockPos pos, BlockState state, Direction direction, boolean arrives, int ticks,
            boolean isContinued) {
        level.setBlock(pos, ModBlocks.VARIABLE_PISTON_MOVING.get().defaultBlockState(), arrives ? START_MOVING : CHANGE_ARM);
        if (level.getBlockEntity(pos) instanceof VariablePistonMovingBlockEntity block) {
            block.start(worldPosition, state, direction, arrives, ticks, isContinued);
        }
    }

    /** Puts down what is being pushed, and removes the arm. The piston itself is already gone. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        List<BlockPos> arm = new ArrayList<>();
        for (int distance = extension; distance > 0; distance--) {
            arm.add(inFront(distance));
        }
        List<VariablePistonMovingBlockEntity> blocks = movingBlocks(serverLevel);
        motion = Motion.NONE;
        moving = List.of();
        extension = 0;
        for (BlockPos part : arm) {
            if (serverLevel.getBlockEntity(part) instanceof VariablePistonMovingBlockEntity block && block.hasPlate()) {
                continue;
            }
            BlockState partState = serverLevel.getBlockState(part);
            if (partState.is(ModBlocks.VARIABLE_PISTON_ARM) || partState.is(ModBlocks.VARIABLE_PISTON_MOVING)) {
                serverLevel.setBlockAndUpdate(part, Blocks.AIR.defaultBlockState());
            }
        }
        for (VariablePistonMovingBlockEntity block : blocks) {
            if (!arm.contains(block.getBlockPos()) || block.hasPlate()) {
                block.land(serverLevel);
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("distance", settings.distance());
        output.putInt("outward", settings.outward());
        output.putInt("inward", settings.inward());
        output.putBoolean("sticky", settings.sticky());
        output.putInt("extension", extension);
        output.putInt("motion", motion.ordinal());
        output.store("moving", BlockPos.CODEC.listOf(), moving);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        PistonSettings standard = PistonSettings.DEFAULT;
        settings = new PistonSettings(input.getIntOr("distance", standard.distance()),
                input.getIntOr("outward", standard.outward()), input.getIntOr("inward", standard.inward()),
                input.getBooleanOr("sticky", standard.sticky()));
        extension = Math.clamp(input.getIntOr("extension", 0), 0, PistonSettings.MAX_DISTANCE);
        motion = Motion.values()[Math.clamp(input.getIntOr("motion", 0), 0, Motion.values().length - 1)];
        moving = List.copyOf(input.read("moving", BlockPos.CODEC.listOf()).orElse(List.of()));
    }
}
