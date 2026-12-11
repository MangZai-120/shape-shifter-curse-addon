package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.Optional;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitInteraction;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.BlockStateParticleEffect;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Direction;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation.LoopType;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class BrainFruitEntity extends MobEntity implements GeoEntity {
    private static final TrackedData<Integer> PHASE = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final int ROOTED = 0, OPEN = 1, CLOSE = 2, BURROW = 3, TRAVEL = 4, SURFACE = 5, GROW = 6, EMPTY = 7, SHRINK = 8, CLOSE_AFTER_BIRTH = 9, NEST_CLOSE = 10, WITHER = 11;
    private static final int OPEN_TICKS = BrainFruitOccupant.OPEN, CLOSE_TICKS = BrainFruitOccupant.CLOSE, SHRINK_TICKS = 26;
    private static final TrackedData<Byte> OCCUPANT = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Long> OCCUPANT_START = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<Long> PHASE_START = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<Float> BURROW_YAW = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Long> SHRINK_TIME = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.LONG);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("brain_fruit_closed_idle");
    private static final RawAnimation BLOOM = RawAnimation.begin().then("brain_fruit_open", LoopType.PLAY_ONCE)
            .then("brain_fruit_open_2", LoopType.PLAY_ONCE).thenLoop("brain_fruit_open_idle_2");
    private static final RawAnimation FOLD = RawAnimation.begin().then("brain_fruit_close_2", LoopType.PLAY_ONCE)
            .then("brain_fruit_close", LoopType.PLAY_ONCE).thenLoop("brain_fruit_closed_idle");
    private static final RawAnimation NEST_FOLD = RawAnimation.begin().then("brain_fruit_nest_close_2", LoopType.PLAY_ONCE)
            .then("brain_fruit_close", LoopType.PLAY_ONCE).thenLoop("brain_fruit_closed_idle");
    private static final RawAnimation DIG = RawAnimation.begin().thenPlayAndHold("Drill_in");
    private static final RawAnimation RISE = RawAnimation.begin().thenPlayAndHold("Drill_Out");
    private static final RawAnimation GROWING = RawAnimation.begin().thenLoop("brain_fruit_writhing");
    private static final RawAnimation EMPTY_PETALS = RawAnimation.begin().then("brain_fruit_open_2_(no_brain_fruit)", LoopType.PLAY_ONCE)
            .thenPlayAndHold("brain_fruit_close_2_(no_brain_fruit)");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final SimpleInventory storage = new SimpleInventory(27) {
        @Override public void onClose(PlayerEntity player) { requestClose(); }
        @Override public boolean canPlayerUse(PlayerEntity player) {
            return isAlive() && player.getUuid().equals(owner()) && squaredDistanceTo(player) <= 64 && !isMigrating();
        }
    };
    private static final TrackedData<Optional<UUID>> OWNER = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private int ticksLeft;
    private Vec3d destination;
    private long nextMeal;
    private boolean packing;
    private boolean tending;
    private long openedAt;
    private static final TrackedData<Boolean> WAIT_FOR_DEPARTURE =
            DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    // The gold petals slope up from the center. Use their height at the rider's feet.
    private static final double FLOWER_BED_HEIGHT = .60;
    private static final double CURLED_RIDER_HEIGHT = .69;

    public BrainFruitEntity(EntityType<? extends MobEntity> type, World world) {
        super(type, world);
        setAiDisabled(true);
        setNoGravity(true);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 50)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0);
    }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(PHASE, ROOTED);
        dataTracker.startTracking(OWNER, Optional.empty());
        dataTracker.startTracking(SHRINK_TIME, 0L);
        dataTracker.startTracking(OCCUPANT, (byte)0);
        dataTracker.startTracking(OCCUPANT_START, 0L);
        dataTracker.startTracking(PHASE_START, 0L);
        dataTracker.startTracking(BURROW_YAW, 0f);
        dataTracker.startTracking(WAIT_FOR_DEPARTURE, false);
    }

    public BrainFruitOccupant occupant() { return BrainFruitOccupant.fromId(dataTracker.get(OCCUPANT)); }
    public float occupantAge(float delta) { return Math.max(0, getWorld().getTime() - dataTracker.get(OCCUPANT_START) + delta); }
    public float occupantScale(float delta) { return occupant().scale(occupantAge(delta)); }
    public static boolean locksControls(Entity entity) {
        return entity != null && entity.getVehicle() instanceof BrainFruitEntity fruit && (fruit.occupant().locked() || fruit.occupant() == BrainFruitOccupant.RESTING);
    }
    private void setOccupant(BrainFruitOccupant state, long started) {
        dataTracker.set(OCCUPANT, (byte)state.ordinal());
        dataTracker.set(OCCUPANT_START, started);
    }
    public UUID owner() { return dataTracker.get(OWNER).orElse(null); }
    public void bind(UUID player) { dataTracker.set(OWNER, Optional.ofNullable(player)); }
    public SimpleInventory storage() { return storage; }
    public long nextMeal() { return nextMeal; }
    public void fed(long next) { nextMeal = next; }
    public boolean isMigrating() { int phase = dataTracker.get(PHASE); return phase >= BURROW && phase <= SURFACE; }
    public boolean busy() { return packing || occupant().locked() || occupant() == BrainFruitOccupant.WAITING_TO_ENTER || isMigrating() || dataTracker.get(PHASE) == EMPTY; }
    private boolean waitingForDeparture() { return dataTracker.get(WAIT_FOR_DEPARTURE); }
    public boolean hideCore() {
        int phase = dataTracker.get(PHASE);
        return hasPassengers() || waitingForDeparture() || phase == CLOSE_AFTER_BIRTH || phase == EMPTY;
    }

    @Override protected Box calculateBoundingBox() {
        if (dataTracker != null) {
            if (waitingForDeparture()) return new Box(getX()-.73,getY(),getZ()-.73,getX()+.73,getY()+FLOWER_BED_HEIGHT,getZ()+.73);
            float mound = moundStrength(0);
            if (mound > 0) return OrcafisBurrowProfile.collision(getPos(), burrowYaw(), age, mound, MOUND_SCALE);
        }
        return super.calculateBoundingBox();
    }

    @Override public void onTrackedDataSet(TrackedData<?> key) {
        super.onTrackedDataSet(key);
        if (WAIT_FOR_DEPARTURE.equals(key) || PHASE.equals(key) || PHASE_START.equals(key) || BURROW_YAW.equals(key)) setBoundingBox(calculateBoundingBox());
    }

    @Override public boolean isCollidable() { return isAlive() && (waitingForDeparture() || moundStrength(0) > 0); }
    public boolean regrowing() { return dataTracker.get(PHASE) == GROW; }
    private boolean withering() { return dataTracker.get(PHASE) == WITHER; }
    public boolean shrinking() { return dataTracker.get(PHASE) == SHRINK || withering(); }
    public void wither() {
        if (withering()) return;
        removeAllPassengers();
        setOccupant(BrainFruitOccupant.NONE, getWorld().getTime());
        dataTracker.set(WAIT_FOR_DEPARTURE, false);
        destination = null;
        packing = false;
        dataTracker.set(SHRINK_TIME, getWorld().getTime());
        phase(WITHER, SHRINK_TICKS);
        scatterStorage();
    }
    public float packScale(float delta) {
        if (!shrinking()) return 1;
        float t = MathHelper.clamp((getWorld().getTime() - dataTracker.get(SHRINK_TIME) + delta) / SHRINK_TICKS, 0, 1);
        return 1 - (withering() ? 1f : .86f) * t * t * (3 - 2*t);
    }
    public void grow() { if (!packing && !regrowing()) phase(GROW, 0); }
    public void bloom() {
        if (busy()) return;
        if (dataTracker.get(PHASE) != OPEN) phase(OPEN, OPEN_TICKS + 60);
    }
    public void tend() { bloom(); tending = true; }

    public void enter(ServerPlayerEntity player) {
        if (!player.getUuid().equals(owner()) || player.getVehicle() == this) return;
        dataTracker.set(WAIT_FOR_DEPARTURE, false);
        tend();
        setOccupant(BrainFruitOccupant.WAITING_TO_ENTER, getWorld().getTime());
    }

    public void requestClose() {
        tending = false;
        if (!waitingForDeparture() && !occupant().locked() && dataTracker.get(PHASE) == OPEN) {
            // Finish both authored opening clips before folding the inner and then outer petals.
            ticksLeft = Math.max(1, OPEN_TICKS - (int)(getWorld().getTime() - openedAt));
        }
    }
    public void startPacking() {
        packing = true;
        dataTracker.set(WAIT_FOR_DEPARTURE, false);
        setOccupant(BrainFruitOccupant.NONE, getWorld().getTime());
        removeAllPassengers();
        if (dataTracker.get(PHASE) == OPEN) requestClose();
        else if (dataTracker.get(PHASE) != CLOSE && dataTracker.get(PHASE) != CLOSE_AFTER_BIRTH) shrink();
    }
    public void retryPacking() { ticksLeft = 1; }
    private void shrink() {
        dataTracker.set(SHRINK_TIME, getWorld().getTime());
        phase(SHRINK, SHRINK_TICKS);
    }
    public void startBirth(ServerPlayerEntity player, int remaining) {
        packing = false;
        dataTracker.set(WAIT_FOR_DEPARTURE, true);
        tending = false;
        if (player.getVehicle() != this) player.startRiding(this, true);
        phase(OPEN, OPEN_TICKS + 60);
        long started = getWorld().getTime() - MathHelper.clamp(BrainFruitOccupant.BIRTH - remaining, 0, BrainFruitOccupant.BIRTH);
        setOccupant(BoughForm.isProne(player) ? BrainFruitOccupant.BIRTH_PRONE : BrainFruitOccupant.BIRTH_STANDING, started);
    }

    @Override protected void updatePassengerPosition(Entity passenger, PositionUpdater updater) {
        if (!hasPassenger(passenger)) return;
        float curl = (1 - occupantScale(0)) / (1 - BrainFruitOccupant.REST_SCALE);
        // A fixed contact point on the flower also works when the prone stance changes the rider's scale.
        double y = MathHelper.lerp(curl, flowerBedY(), getY() + CURLED_RIDER_HEIGHT);
        updater.accept(passenger, getX(), y, getZ());
    }

    private boolean withinPetals(PlayerEntity player) {
        if (player == null || player.getWorld() != getWorld() || !player.isAlive()) return false;
        Box body = player.getBoundingBox();
        double dx = MathHelper.clamp(getX(), body.minX, body.maxX) - getX();
        double dz = MathHelper.clamp(getZ(), body.minZ, body.maxZ) - getZ();
        // The outermost vertices of the open petals are 3.07 blocks from the stem.
        return dx*dx + dz*dz <= 3.1*3.1 && body.minY <= getY()+3.1 && body.maxY >= getY()-.6;
    }

    private void tickOccupant(ServerWorld world) {
        BrainFruitOccupant state = occupant();
        if (state == BrainFruitOccupant.NONE && !waitingForDeparture()) {
            if (getFirstPassenger() instanceof ServerPlayerEntity rider && rider.getUuid().equals(owner()))
                setOccupant(BrainFruitOccupant.RESTING, world.getTime());
            return;
        }
        var player = owner() == null ? null : world.getServer().getPlayerManager().getPlayer(owner());
        long now = world.getTime();
        if (state == BrainFruitOccupant.WAITING_TO_ENTER) {
            if (player == null || player.getWorld() != world || !player.isAlive() || player.isSpectator()
                    || !BrainFruitLife.isBough(player) || squaredDistanceTo(player) > 36) {
                setOccupant(BrainFruitOccupant.NONE, now);
                requestClose();
            } else if (now - openedAt >= OPEN_TICKS && player.startRiding(this, true)) {
                setOccupant(BoughForm.isProne(player) ? BrainFruitOccupant.ENTER_PRONE : BrainFruitOccupant.ENTER_STANDING, now);
                BrainFruitInteraction.feed(player, this);
            }
            return;
        }
        if (state != BrainFruitOccupant.NONE && (player == null || player.getVehicle() != this)) {
            if (state.birthing() && player != null && player.isAlive() && player.getWorld() == world
                    && withinPetals(player) && occupantAge(0) < BrainFruitOccupant.BIRTH) player.startRiding(this, true);
            else setOccupant(BrainFruitOccupant.NONE, now);
        } else if (state.entering()) {
            float elapsed = occupantAge(0);
            if (elapsed >= BrainFruitOccupant.LOWER && dataTracker.get(PHASE) == OPEN) phase(NEST_CLOSE, CLOSE_TICKS);
            if (elapsed >= BrainFruitOccupant.LOWER + CLOSE_TICKS) setOccupant(BrainFruitOccupant.RESTING, now);
        } else if (state.birthing() && occupantAge(0) >= BrainFruitOccupant.BIRTH) {
            finishBirth(player);
        }
        if (waitingForDeparture() && !occupant().birthing() && !withinPetals(player)) {
            dataTracker.set(WAIT_FOR_DEPARTURE, false);
            if (dataTracker.get(PHASE) == OPEN) phase(CLOSE_AFTER_BIRTH, CLOSE_TICKS);
        }
    }

    public double flowerBedY() { return getY() + FLOWER_BED_HEIGHT + .002; }

    public void finishBirth(ServerPlayerEntity player) {
        if (!occupant().birthing()) return;
        setOccupant(BrainFruitOccupant.NONE, getWorld().getTime());
        if (player.getVehicle() == this) player.stopRiding();
        player.teleport((ServerWorld)getWorld(), getX(), flowerBedY(), getZ(), player.getYaw(), player.getPitch());
    }

    private void phase(int value, int ticks) {
        dataTracker.set(PHASE, value);
        dataTracker.set(PHASE_START, getWorld().getTime());
        ticksLeft = ticks;
        if (value != OPEN) tending = false;
        if (value == OPEN) openedAt = getWorld().getTime();
    }

    public boolean canMigrateTo(Vec3d end) {
        Vec3d start = getPos();
        double distance = start.distanceTo(end);
        if (distance < 0.5 || distance > 48 || !canRootAt(end)) return false;
        int steps = Math.max(1, (int)Math.ceil(distance * 3));
        Vec3d previous = start;
        for (int i = 1; i <= steps; i++) {
            Vec3d sample = start.lerp(end, (double)i / steps);
            previous = groundStep(previous, sample.x, sample.z);
            if (previous == null) return false;
        }
        return Math.abs(previous.y-end.y) < 0.08;
    }

    private Vec3d groundStep(Vec3d previous, double x, double z) {
        Vec3d top = new Vec3d(x, previous.y + 1.01, z);
        var hit = getWorld().raycast(new RaycastContext(top, top.add(0,-2.05,0),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        if (hit.getType() == HitResult.Type.MISS || hit.isInsideBlock() || hit.getSide() != Direction.UP) return null;
        Vec3d point = new Vec3d(x, hit.getPos().y, z);
        // Only the underground stem travels. The full spread of the petals needs clearance at the destination.
        var overhead = getWorld().raycast(new RaycastContext(point.add(0,.018,0), point.add(0,1.0,0),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        return overhead.getType() == HitResult.Type.MISS ? point : null;
    }

    private boolean clearAt(Vec3d point) {
        Box body = getDimensions(getPose()).getBoxAt(point).contract(0.015);
        BlockPos pos = BlockPos.ofFloored(point);
        return getWorld().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) && getWorld().getWorldBorder().contains(body)
                && !getWorld().getBlockCollisions(this, body).iterator().hasNext();
    }

    public boolean canRootAt(Vec3d point) {
        Box feet = getDimensions(getPose()).getBoxAt(point);
        return clearAt(point) && getWorld().findSupportingBlockPos(this,
                new Box(feet.minX, feet.minY - 0.05, feet.minZ, feet.maxX, feet.minY, feet.maxZ)).isPresent();
    }

    public void migrate(Vec3d end) {
        destination = end;
        Vec3d direction = end.subtract(getPos());
        dataTracker.set(BURROW_YAW, (float)Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        dataTracker.set(WAIT_FOR_DEPARTURE, false);
        phase(BURROW, 20);
        AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_DIG_IN, .84f, 1f);
    }
    public static final float MOUND_SCALE = .53f;
    public boolean hasBurrowSound() {
        return underground() || dataTracker.get(PHASE) == BURROW && getWorld().getTime() - dataTracker.get(PHASE_START) >= 9;
    }

    public boolean underground() { return dataTracker.get(PHASE) == TRAVEL; }
    public float burrowYaw() { return dataTracker.get(BURROW_YAW); }
    public float moundStrength(float delta) {
        float age = getWorld().getTime() - dataTracker.get(PHASE_START) + delta;
        return switch (dataTracker.get(PHASE)) {
            case BURROW -> .54f * MathHelper.clamp(age / 20, 0, 1);
            case TRAVEL -> .54f;
            case SURFACE -> .54f * MathHelper.clamp(1 - age / 14, 0, 1);
            default -> 0;
        };
    }
    public void emerge() {
        phase(SURFACE, 30);
        AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_BREAK_GROUND, .90f, 1f);
    }

    @Override public void tick() {
        super.tick();
        if (isMigrating()) setBoundingBox(calculateBoundingBox());
        if (!(getWorld() instanceof ServerWorld world) || !isAlive()) return;
        if (owner() != null && !withering() && age % 20 == 1 && !BrainFruitLife.isCurrent(this)) wither();
        if (tending && age % 20 == 0) {
            var keeper = world.getServer().getPlayerManager().getPlayer(owner());
            if (keeper == null || keeper.getWorld() != world || squaredDistanceTo(keeper) > 64 || !keeper.isAlive())
                requestClose();
        }
        tickOccupant(world);
        int current = dataTracker.get(PHASE);
        playPetalSounds(current, world.getTime() - dataTracker.get(PHASE_START));
        if (current == OPEN && ticksLeft == 1 && !packing) {
            if (tending || waitingForDeparture() || occupant().locked()) return;
            if (owner() != null && withinPetals(world.getServer().getPlayerManager().getPlayer(owner()))) return;
        }
        if (ticksLeft > 0 && --ticksLeft == 0) {
            switch (current) {
                case OPEN -> phase(CLOSE, CLOSE_TICKS);
                case BURROW -> phase(TRAVEL, 0);
                case CLOSE, CLOSE_AFTER_BIRTH, NEST_CLOSE, SURFACE -> { if (packing) shrink(); else phase(ROOTED, 0); }
                case SHRINK -> BrainFruitLife.finishPacking(this);
                case EMPTY, WITHER -> discard();
            }
        } else if (current == TRAVEL) {
            if (destination == null) { emerge(); return; }
            Vec3d delta = destination.subtract(getPos()).multiply(1, 0, 1);
            boolean arrived = delta.lengthSquared() <= 0.1 * 0.1;
            Vec3d next = arrived ? destination : getPos().add(delta.normalize().multiply(0.1));
            next = groundStep(getPos(), next.x, next.z);
            if (next == null) { destination = null; emerge(); return; }
            BlockPos previous = getBlockPos();
            setPosition(next);
            if (!previous.equals(getBlockPos()) || arrived) BrainFruitLife.positionChanged(this);
            long movingTicks = world.getTime() - dataTracker.get(PHASE_START);
            if (movingTicks % 5 == 0) {
                var surface = OrcafisBurrowProfile.surface(world, getX(), getZ(), getY());
                if (surface != null) world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, surface.state()),
                        getX(), surface.y()+.20, getZ(), 3, .25, .08, .25, .035);
            }
            if (arrived) { destination = null; emerge(); }
        }
    }

    private void playPetalSounds(int phase, long elapsed) {
        // Cue each layer as its bones start to move. A phase change cancels the remaining cues.
        switch (phase) {
            case OPEN -> {
                if (elapsed == 8) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_OUTER_OPEN, .78f, 1f);
                if (elapsed == BrainFruitOccupant.OUTER_OPEN + 8) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_INNER_OPEN, .72f, 1f);
            }
            case CLOSE, CLOSE_AFTER_BIRTH, NEST_CLOSE -> {
                if (elapsed == (phase == NEST_CLOSE ? 4 : 2)) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_INNER_CLOSE, .74f, 1f);
                if (elapsed == BrainFruitOccupant.INNER_CLOSE + 12) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_OUTER_CLOSE, .76f, 1f);
            }
            case EMPTY -> {
                if (elapsed == 8) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_INNER_OPEN, .72f, 1f);
                if (elapsed == 52) AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_INNER_CLOSE, .74f, 1f);
            }
        }
    }

    @Override public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!getWorld().isClient && owner() == null) return ActionResult.PASS;
        if (player instanceof ServerPlayerEntity serverPlayer) BrainFruitLife.interact(serverPlayer, this);
        return ActionResult.success(getWorld().isClient);
    }

    public void scatterStorage() {
        for (ItemStack stack : storage.clearToList()) dropStack(stack);
    }

    @Override public void onDeath(DamageSource source) {
        if (!getWorld().isClient && !isRemoved()) {
            scatterStorage();
            BrainFruitLife.destroyed(this);
        }
        super.onDeath(source);
    }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.isOf(DamageTypes.IN_WALL) || withering() || super.isInvulnerableTo(source);
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public boolean canUsePortals() { return false; }
    @Override public boolean canBreatheInWater() { return true; }
    @Override public void move(MovementType type, Vec3d movement) {}
    @Override public void setVelocity(Vec3d velocity) { super.setVelocity(Vec3d.ZERO); }

    public void saveContents(NbtCompound nbt) {
        nbt.putFloat("FruitHealth", getHealth());
        nbt.put("Storage", storage.toNbtList());
        nbt.putLong("NextMeal", nextMeal);
    }

    public void restoreContents(NbtCompound nbt) {
        if (nbt.contains("FruitHealth")) setHealth(nbt.getFloat("FruitHealth"));
        storage.readNbtList(nbt.getList("Storage", NbtElement.COMPOUND_TYPE));
        nextMeal = nbt.getLong("NextMeal");
    }

    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (owner() != null) nbt.putUuid("FruitOwner", owner());
        saveContents(nbt);
        nbt.putBoolean("Packing", packing);
        nbt.putByte("Occupant", dataTracker.get(OCCUPANT));
        nbt.putLong("OccupantStart", dataTracker.get(OCCUPANT_START));
        nbt.putBoolean("WaitForDeparture", waitingForDeparture());
        nbt.putLong("PhaseStart", dataTracker.get(PHASE_START));
        nbt.putFloat("BurrowYaw", dataTracker.get(BURROW_YAW));
        nbt.putLong("OpenedAt", openedAt);
        nbt.putInt("Phase", dataTracker.get(PHASE));
        nbt.putInt("TicksLeft", ticksLeft);
        if (destination != null) {
            nbt.putDouble("DestX", destination.x); nbt.putDouble("DestY", destination.y); nbt.putDouble("DestZ", destination.z);
        }
    }

    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        bind(nbt.containsUuid("FruitOwner") ? nbt.getUuid("FruitOwner") : null);
        restoreContents(nbt);
        phase(nbt.getInt("Phase"), nbt.getInt("TicksLeft"));
        packing = nbt.getBoolean("Packing");
        dataTracker.set(WAIT_FOR_DEPARTURE, nbt.getBoolean("WaitForDeparture"));
        setOccupant(BrainFruitOccupant.fromId(nbt.getByte("Occupant")), nbt.getLong("OccupantStart"));
        if (!nbt.contains("Occupant") && nbt.getInt("BirthTicks") > 0) {
            setOccupant(BrainFruitOccupant.BIRTH_STANDING, getWorld().getTime() - OPEN_TICKS + nbt.getInt("BirthTicks"));
            dataTracker.set(WAIT_FOR_DEPARTURE, true);
        }
        if (nbt.contains("PhaseStart")) dataTracker.set(PHASE_START, nbt.getLong("PhaseStart"));
        dataTracker.set(BURROW_YAW, nbt.getFloat("BurrowYaw"));
        openedAt = nbt.getLong("OpenedAt");
        if (shrinking()) dataTracker.set(SHRINK_TIME, getWorld().getTime() - SHRINK_TICKS + ticksLeft);
        if (nbt.contains("DestX")) destination = new Vec3d(nbt.getDouble("DestX"), nbt.getDouble("DestY"), nbt.getDouble("DestZ"));
        setAiDisabled(true);
        setNoGravity(true);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "petals", 0, state -> state.setAndContinue(switch (dataTracker.get(PHASE)) {
            case OPEN -> BLOOM;
            case CLOSE, CLOSE_AFTER_BIRTH -> FOLD;
            case NEST_CLOSE -> NEST_FOLD;
            case BURROW, TRAVEL -> DIG;
            case SURFACE -> RISE;
            case GROW -> GROWING;
            case EMPTY -> EMPTY_PETALS;
            default -> IDLE;
        })));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
