package io.github.michaeljbigelow.electricitypower.robot;

import io.github.michaeljbigelow.electricitypower.block.AutomaticTimerBlock;
import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlock;
import io.github.michaeljbigelow.electricitypower.block.ChargingStationBlockEntity;
import io.github.michaeljbigelow.electricitypower.item.Battery;
import io.github.michaeljbigelow.electricitypower.registry.ModBlocks;
import io.github.michaeljbigelow.electricitypower.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A machine that drives around on its own battery, and to a Charging Station when that gets low. It collects items in a bin, and
 * empties that into the station. A right-click turns it on and
 * off, and sneaking opens the dialog. A player who hits it picks it up.
 *
 * <p>It is a mob only because mobs can move through the world. Nothing else about it is alive.
 */
public abstract class Robot extends PathfinderMob {
    /** How many seconds a full battery lasts. A Robot Lawnmower gets once over its whole lawn in about four minutes. */
    public static final int BATTERY_CAPACITY = 300;
    /** The robot drives to a Charging Station when this much of the charge is left. */
    public static final float LOW_BATTERY = 0.2F;

    /** How many slots the bin has. */
    public static final int BIN_SIZE = 9;

    private static final String KEY = "entity.electricitypower.robot.";
    public static final String TURNED_ON_KEY = KEY + "turned_on";
    public static final String TURNED_OFF_KEY = KEY + "turned_off";
    public static final String EMPTY_KEY = KEY + "empty";

    private static final int TICKS_PER_CHARGE = 20;
    /** How long to wait before looking for a Charging Station again, in ticks. */
    private static final int SEARCH_INTERVAL = 100;
    /** How long to wait if no part of the place where it works can be reached. */
    private static final int BLOCKED_INTERVAL = 200;
    /** The robot gives up if it did not get anywhere for this many ticks. It needs 12 to turn around. */
    private static final int MAX_STALLED = 60;
    /** How far it has to get in that time, in blocks. Less than that is only driving to and fro. */
    private static final double MIN_PROGRESS = 0.4;

    /** How far the robot reaches items from its side. The lanes are a block wide, so it has to reach the edge of the block. */
    private static final double REACH = 0.3;

    private static final EntityDataAccessor<Integer> DATA_STATUS = SynchedEntityData.defineId(Robot.class, EntityDataSerializers.INT);

    /** How it goes on the way to somewhere. */
    protected enum Drive {
        ON_THE_WAY, ARRIVED, LOST
    }

    private Battery battery = Battery.full(BATTERY_CAPACITY);
    private RobotSettings settings = RobotSettings.DEFAULT;
    private boolean on = true;
    /** Set while the battery is low, and until it is full again. */
    private boolean needsCharge;
    /** The place where the robot was put down. */
    protected @Nullable BlockPos home;
    private final SimpleContainer bin = new SimpleContainer(BIN_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            binFull = false;
        }
    };
    /** Set when an item did not fit, and until somebody takes something out. */
    private boolean binFull;

    // The rest is worked out again after loading.
    /** The Charging Station that the robot is driving to. */
    private @Nullable BlockPos station;
    private int searchDelay;
    private int blockedDelay;
    private int drivenTicks;
    private int stalledTicks;
    /** Where the robot was when it last got somewhere. */
    private Vec3 lastProgress = Vec3.ZERO;

    protected Robot(EntityType<? extends Robot> type, Level level) {
        super(type, level);
        moveControl = new RobotMoveControl(this);
        setPathfindingMalus(PathType.WATER, -1);
        setPathfindingMalus(PathType.FIRE, -1);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
    }

    protected static AttributeSupplier.Builder createRobotAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** What the robot is while a player carries it. It also has the model of the robot. */
    public abstract Item item();

    /** Works for a tick at the place where the robot was put down. */
    protected abstract RobotStatus clean(ServerLevel level);

    /** Forgets the way to the place where it wanted to work. The robot stops, or drives to a station instead. */
    protected abstract void forgetWay();

    /**
     * Chooses the closest Charging Station that the robot can get to, and finds the way there. One without power only counts if
     * there is no other one.
     *
     * @param onlyWithPower whether to leave out the ones without power
     */
    protected abstract @Nullable BlockPos chooseStation(ServerLevel level, boolean onlyWithPower);

    /** Drives on for a tick, on the way that {@link #chooseStation} found. */
    protected abstract Drive driveToStation(BlockPos station);

    /** What a player should know who turns the robot on, or null if everything is fine. */
    public @Nullable Component warning() {
        return battery.isEmpty() ? Component.translatable(EMPTY_KEY) : null;
    }

    protected abstract AbstractContainerMenu createMenu(int containerId, Inventory inventory);

    /** What the robot has collected. */
    public Container bin() {
        return bin;
    }

    protected boolean isBinFull() {
        return binFull;
    }

    /** Puts something into the bin, or as much as fits. Returns the rest. */
    protected ItemStack putIntoBin(ItemStack stack) {
        ItemStack rest = bin.addItem(stack.copy());
        if (!rest.isEmpty()) {
            binFull = true;
        }
        return rest;
    }

    /** Picks up the items around the robot. */
    protected void collectItems(ServerLevel level) {
        AABB reach = getBoundingBox().inflate(REACH, 0.2, REACH);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, reach,
                entity -> entity.isAlive() && !entity.hasPickUpDelay())) {
            int count = item.getItem().getCount();
            ItemStack rest = putIntoBin(item.getItem());
            if (rest.getCount() < count) {
                take(item, count - rest.getCount());
                playSound(SoundEvents.ITEM_PICKUP, 0.2F, 0.8F);
            }
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
                leaveBehind(item);
            }
        }
    }

    /** Called for an item that does not fit into the bin. */
    protected void leaveBehind(ItemEntity item) {
    }

    /** Leaves everything in the Charging Station below, or as much as fits. That needs no power. */
    private void emptyBin(ServerLevel level) {
        BlockPos current = bin.isEmpty() ? null : currentStation();
        if (current != null && level.getBlockEntity(current) instanceof ChargingStationBlockEntity station
                && station.collectDust(bin)) {
            playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.5F, 0.8F);
        }
    }

    /** The item cannot keep what is in the bin. */
    private void dropContents(ServerLevel level) {
        bin.removeAllItems().forEach(stack -> spawnAtLocation(level, stack));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_STATUS, RobotStatus.OFF.ordinal());
    }

    /** The client knows it as well. */
    public RobotStatus status() {
        return RobotStatus.byId(entityData.get(DATA_STATUS));
    }

    public Battery battery() {
        return battery;
    }

    public void setBattery(Battery battery) {
        this.battery = battery;
    }

    public RobotSettings settings() {
        return settings;
    }

    /** Takes effect right away. */
    public void setSettings(RobotSettings settings) {
        this.settings = settings;
    }

    public boolean isOn() {
        return on;
    }

    public void setOn(boolean on) {
        this.on = on;
        searchDelay = 0;
        blockedDelay = 0;
    }

    /** The space above the block that the robot stands on, also if that block is not a full one. */
    protected BlockPos feet() {
        return BlockPos.containing(getX(), getY() + 0.5, getZ());
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (home == null) {
            home = feet();
        }
        RobotStatus status = work(level);
        entityData.set(DATA_STATUS, status.ordinal());
        if (status.isDriving()) {
            if (++drivenTicks >= TICKS_PER_CHARGE) {
                drivenTicks = 0;
                battery = battery.withCharge(battery.charge() - 1);
            }
        } else {
            getNavigation().stop();
            forgetWay();
            station = null;
            if (on) {
                emptyBin(level);
            }
        }
    }

    private RobotStatus work(ServerLevel level) {
        if (!on) {
            return RobotStatus.OFF;
        }
        BlockPos current = currentStation();
        if (battery.isFull()) {
            needsCharge = false;
        } else if (battery.level() <= LOW_BATTERY || isResting() && current != null && hasPower(level, current)) {
            // It also waits for a full battery if it only came to the station because of the time, or was put down there.
            needsCharge = true;
        }
        if (battery.isEmpty() && current == null) {
            return RobotStatus.EMPTY;
        }
        if (binFull) {
            // It waits for help at the station, where a player finds it.
            RobotStatus parked = park(level);
            return parked.isDriving() ? parked : RobotStatus.BIN_FULL;
        }
        if (needsCharge || !settings.isActiveAt(AutomaticTimerBlock.minuteOfDay(level))) {
            return park(level);
        }
        if (station != null) {
            forgetWay();
            station = null;
        }
        searchDelay = 0;
        if (blockedDelay > 0) {
            blockedDelay--;
            return RobotStatus.BLOCKED;
        }
        return clean(level);
    }

    /** There is nothing that the robot can get to. It tries again after a while. */
    protected void waitUntilUnblocked() {
        blockedDelay = BLOCKED_INTERVAL;
    }

    private RobotStatus park(ServerLevel level) {
        if (station == null) {
            forgetWay();
            BlockPos current = currentStation();
            if (battery.isFull() && current != null) {
                return RobotStatus.WAITING;
            }
            if (current != null && hasPower(level, current)) {
                return RobotStatus.CHARGING;
            }
            if (searchDelay > 0) {
                searchDelay--;
            } else {
                searchDelay = SEARCH_INTERVAL;
                station = chooseStation(level, current != null);
            }
            if (station == null) {
                return current != null ? RobotStatus.NO_POWER : needsCharge ? RobotStatus.NO_STATION : RobotStatus.WAITING;
            }
        }
        if (!isFree(level, station)) {
            station = null;
            return RobotStatus.RETURNING;
        }
        Drive drive = driveToStation(station);
        if (drive != Drive.ON_THE_WAY) {
            station = null;
            searchDelay = drive == Drive.LOST ? SEARCH_INTERVAL : 0;
        }
        return RobotStatus.RETURNING;
    }

    protected static boolean isStation(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CHARGING_STATION.get());
    }

    protected static boolean hasPower(Level level, BlockPos station) {
        return level.getBlockState(station).getValue(ChargingStationBlock.POWERED);
    }

    /** The Charging Station that the robot stands on. */
    public @Nullable BlockPos currentStation() {
        BlockPos below = feet().below();
        return isStation(level(), below) ? below : null;
    }

    /** Whether the robot stands still. Until the first tick, nothing else is known about it. */
    private boolean isResting() {
        return !status().isDriving();
    }

    /** Whether the Charging Station below has something to do. It does not charge a robot that only drives across it. */
    public boolean wantsCharge() {
        return !battery.isFull() && isResting();
    }

    /** Whether there is a Charging Station without another robot. */
    protected boolean isFree(ServerLevel level, BlockPos station) {
        return isStation(level, station) && level.getEntitiesOfClass(Robot.class, new AABB(station).inflate(0, 1, 0),
                other -> other != this && station.equals(other.currentStation())).isEmpty();
    }

    /** Has to be called at the beginning of a new way. */
    protected void startDriving() {
        stalledTicks = 0;
        lastProgress = position();
    }

    /**
     * Whether the robot has been pushing against something or turning around in one place for a while. It has to be called once in
     * every tick on the way.
     */
    protected boolean isStuck() {
        if (position().distanceTo(lastProgress) > MIN_PROGRESS) {
            startDriving();
        } else {
            stalledTicks++;
        }
        return stalledTicks > MAX_STALLED;
    }

    /** How far it is to there, without the height. */
    protected double distanceTo(Vec3 place) {
        return Math.hypot(place.x - getX(), place.z - getZ());
    }

    /** Stops at once. Otherwise, it would roll on into the next block, and up on it if that is not high. */
    void stopRolling() {
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    protected void steerTo(Vec3 place) {
        // With its own height, because it never has to jump.
        getMoveControl().setWantedPosition(place.x, getY(), place.z, 1);
    }

    /** It could not get back up a wall that it fell from. */
    @Override
    public int getMaxFallDistance() {
        return 1;
    }

    @Override
    public void jumpFromGround() {
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            if (player.isSecondaryUseActive()) {
                player.openMenu(new SimpleMenuProvider((containerId, inventory, user) ->
                        createMenu(containerId, inventory), getDisplayName()));
            } else {
                setOn(!on);
                playSound(SoundEvents.LEVER_CLICK, 0.3F, on ? 1.6F : 1.4F);
                Component warning = on ? warning() : null;
                player.sendOverlayMessage(warning != null ? warning
                        : Component.translatable(on ? TURNED_ON_KEY : TURNED_OFF_KEY, Math.round(battery.level() * 100)));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** The item keeps the charge, the settings and the name. */
    protected ItemStack asItem() {
        ItemStack stack = new ItemStack(item());
        stack.set(ModDataComponents.BATTERY.get(), battery);
        if (!settings.equals(RobotSettings.DEFAULT)) {
            stack.set(ModDataComponents.ROBOT_SETTINGS.get(), settings);
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(item());
    }

    /** Called with the item that places the robot. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        applyImplicitComponentIfPresent(components, ModDataComponents.BATTERY.get());
        applyImplicitComponentIfPresent(components, ModDataComponents.ROBOT_SETTINGS.get());
    }

    @Override
    protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
        if (type == ModDataComponents.BATTERY.get()) {
            battery = castComponentValue(ModDataComponents.BATTERY.get(), value);
            return true;
        }
        if (type == ModDataComponents.ROBOT_SETTINGS.get()) {
            settings = castComponentValue(ModDataComponents.ROBOT_SETTINGS.get(), value);
            return true;
        }
        return super.applyImplicitComponent(type, value);
    }

    /** One hit of a player picks the robot up. Only fire, explosions and the end of the world can break it. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getDirectEntity() instanceof Player player) {
            if (isRemoved() || !player.mayBuild()) {
                return false;
            }
            dropContents(level);
            if (!player.hasInfiniteMaterials()) {
                spawnAtLocation(level, asItem());
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 1);
            gameEvent(GameEvent.ENTITY_DIE, player);
            discard();
            return true;
        }
        return (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_EXPLOSION)) && super.hurtServer(level, source, damage);
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return true;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        dropContents(level);
        spawnAtLocation(level, asItem());
    }

    /** It does not fall over like an animal. */
    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            level.broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ITEM_BREAK.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ITEM_BREAK.value();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    /** Monsters leave it alone. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("battery", Battery.CODEC, battery);
        output.store("settings", RobotSettings.CODEC, settings);
        output.putBoolean("on", on);
        output.putBoolean("needs_charge", needsCharge);
        output.storeNullable("home", BlockPos.CODEC, home);
        ContainerHelper.saveAllItems(output.child("bin"), bin.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        battery = input.read("battery", Battery.CODEC).orElse(Battery.full(BATTERY_CAPACITY));
        settings = input.read("settings", RobotSettings.CODEC).orElse(RobotSettings.DEFAULT);
        on = input.getBooleanOr("on", true);
        needsCharge = input.getBooleanOr("needs_charge", false);
        home = input.read("home", BlockPos.CODEC).orElse(null);
        bin.clearContent();
        ContainerHelper.loadAllItems(input.childOrEmpty("bin"), bin.getItems());
    }
}
