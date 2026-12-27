package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.Optional;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BoughTransformation;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitLife;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitInteraction;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitJourney;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitPath;
import net.jackcooper.shapeShifterCurseAddon.ability.bough.BrainFruitProjection;
import net.jackcooper.shapeShifterCurseAddon.client.model.BrainFruitPetals;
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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.util.math.MathHelper;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation.LoopType;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class BrainFruitEntity extends MobEntity implements GeoEntity {
    private static final TrackedData<Integer> PHASE = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final int ROOTED = 0, OPEN = 1, CLOSE = 2, BURROW = 3, TRAVEL = 4, SURFACE = 5, GROW = 6, EMPTY = 7, SHRINK = 8, CLOSE_AFTER_BIRTH = 9, NEST_CLOSE = 10, WITHER = 11;
    private static final int SPROUT = 12;
    private static final int OPEN_TICKS = BrainFruitOccupant.OPEN, CLOSE_TICKS = BrainFruitOccupant.CLOSE, SHRINK_TICKS = 26;
    private static final int HEAL_INTERVAL = 3 * 20;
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
    private int injuredTicks;
    private BrainFruitJourney journey;
    private long nextMeal;
    private boolean packing;
    private boolean tending;
    private long openedAt;
    private static final TrackedData<Boolean> WAIT_FOR_DEPARTURE =
            DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Direction> BURROW_FACE = DataTracker.registerData(BrainFruitEntity.class, TrackedDataHandlerRegistry.FACING);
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
        dataTracker.startTracking(BURROW_FACE, Direction.UP);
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
        journey = null;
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
    public boolean sprouting() { return dataTracker.get(PHASE) == SPROUT; }

    public float sproutAge(float delta) {
        return MathHelper.clamp(getWorld().getTime() - dataTracker.get(PHASE_START) + delta, 0, BrainFruitOccupant.SPROUT);
    }

    public void prepareSprout(ServerPlayerEntity owner) {
        phase(SPROUT, 0);
        // The rider is already locked and curled. Its birth clock starts when the petals open.
        prepareBirth(owner, getWorld().getTime() + BrainFruitOccupant.SPROUT);
    }

    private void prepareBirth(ServerPlayerEntity player, long started) {
        packing = false;
        dataTracker.set(WAIT_FOR_DEPARTURE, true);
        tending = false;
        setOccupant(BoughForm.isProne(player) ? BrainFruitOccupant.BIRTH_PRONE : BrainFruitOccupant.BIRTH_STANDING, started);
    }

    public void startBirth(ServerPlayerEntity player, int remaining) {
        long started = getWorld().getTime() - MathHelper.clamp(BrainFruitOccupant.BIRTH - remaining, 0, BrainFruitOccupant.BIRTH);
        prepareBirth(player, started);
        if (player.getVehicle() != this) player.startRiding(this, true);
        phase(OPEN, OPEN_TICKS + 60);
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

    public void migrate(BrainFruitPath route) {
        journey = new BrainFruitJourney(route);
        faceRoute();
        dataTracker.set(WAIT_FOR_DEPARTURE, false);
        phase(BURROW, 20);
        AddonSoundRange.play(this, RegAddonSounds.BRAIN_FRUIT_DIG_IN, .84f, 1f);
    }

    private void faceRoute() {
        Vec3d direction = journey.heading(getPos());
        if (Math.abs(direction.y) > 1e-6) {
            dataTracker.set(BURROW_FACE, wallFace(direction.y));
            return;
        }
        dataTracker.set(BURROW_FACE, Direction.UP);
        if (direction.horizontalLengthSquared() < 1e-10) return;
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        if (Math.abs(MathHelper.wrapDegrees(yaw - burrowYaw())) > .01f) dataTracker.set(BURROW_YAW, yaw);
    }

    private Direction wallFace(double vertical) {
        // On an oblique approach use the grid edge being crossed, even if the other
        // component of motion is larger. Descending exposes the opposite face.
        Vec3d outward = Vec3d.fromPolar(0, burrowYaw()).multiply(vertical > 0 ? -1 : 1);
        boolean edgeX = Math.abs(getX() - Math.rint(getX())) < 1e-5 && Math.abs(outward.x) > 1e-5;
        boolean edgeZ = Math.abs(getZ() - Math.rint(getZ())) < 1e-5 && Math.abs(outward.z) > 1e-5;
        if (edgeX == edgeZ) return Direction.getFacing(outward.x, 0, outward.z);
        if (edgeX) return outward.x > 0 ? Direction.EAST : Direction.WEST;
        return outward.z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void finishJourney() {
        if (journey == null) return;
        journey = null;
        BrainFruitLife.positionChanged(this);
        BrainFruitProjection.landed(this);
    }

    public boolean stopForRegrowth() {
        if (journey == null) return true;
        if (!journey.retreat(this)) return false;
        finishJourney();
        phase(ROOTED, 0);
        return true;
    }

    public static final float MOUND_SCALE = .53f;
    public boolean hasBurrowSound() {
        return underground() || dataTracker.get(PHASE) == BURROW && getWorld().getTime() - dataTracker.get(PHASE_START) >= 9;
    }

    public boolean underground() { return dataTracker.get(PHASE) == TRAVEL; }
    public Direction burrowFace() {
        if (!underground()) return Direction.UP;
        Direction face = dataTracker.get(BURROW_FACE);
        // The tracked turn can arrive a few frames before position interpolation reaches the ledge.
        if (face == Direction.UP && getWorld().isClient && Math.abs(getY() - prevY) > 1e-5)
            return wallFace(getY() - prevY);
        return face;
    }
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
        if (sprouting()) tickSprout(world);
        tickOccupant(world);
        int current = dataTracker.get(PHASE);
        if (current == WITHER || current == EMPTY || getHealth() >= getMaxHealth()) {
            injuredTicks = 0;
        } else if (++injuredTicks >= HEAL_INTERVAL) {
            injuredTicks = 0;
            heal(1f);
        }
        playPetalSounds(current, world.getTime() - dataTracker.get(PHASE_START));
        if (current == OPEN && ticksLeft == 1 && !packing) {
            if (tending || waitingForDeparture() || occupant().locked()) return;
            if (owner() != null && withinPetals(world.getServer().getPlayerManager().getPlayer(owner()))) return;
        }
        if (ticksLeft > 0 && --ticksLeft == 0) {
            switch (current) {
                case OPEN -> phase(CLOSE, CLOSE_TICKS);
                case BURROW -> phase(TRAVEL, 0);
                case SURFACE -> {
                    if (journey != null && !journey.retreat(this)) { ticksLeft = 10; return; }
                    finishJourney();
                    phase(ROOTED, 0);
                }
                case CLOSE, CLOSE_AFTER_BIRTH, NEST_CLOSE -> { if (packing) shrink(); else phase(ROOTED, 0); }
                case SHRINK -> BrainFruitLife.finishPacking(this);
                case EMPTY, WITHER -> discard();
            }
        } else if (current == TRAVEL) {
            if (journey == null) { emerge(); return; }
            BlockPos previous = getBlockPos();
            boolean arrived = journey.advance(this);
            if (!arrived) faceRoute();
            if (!previous.equals(getBlockPos()) || arrived) BrainFruitLife.positionChanged(this);
            long movingTicks = world.getTime() - dataTracker.get(PHASE_START);
            if (movingTicks % 5 == 0 && burrowFace() != Direction.UP) {
                Direction face = burrowFace();
                int dx = face.getOffsetX(), dz = face.getOffsetZ();
                var wall = world.getBlockState(BlockPos.ofFloored(getX() - dx * .02, getY(), getZ() - dz * .02));
                if (!wall.isAir()) world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, wall),
                        getX() + dx * .24, getY(), getZ() + dz * .24, 3, .09 + Math.abs(dz) * .16, .20,
                        .09 + Math.abs(dx) * .16, .035);
            } else if (movingTicks % 5 == 0) {
                var surface = OrcafisBurrowProfile.surface(world, getX(), getZ(), getY());
                if (surface != null) world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, surface.state()),
                        getX(), surface.y()+.20, getZ(), 3, .25, .08, .25, .035);
            }
            if (arrived) emerge();
        }
    }

    private void tickSprout(ServerWorld world) {
        long elapsed = world.getTime() - dataTracker.get(PHASE_START);
        if (elapsed >= BrainFruitOccupant.SPROUT) {
            if (occupant().birthing()) {
                dataTracker.set(OCCUPANT_START, world.getTime());
                phase(OPEN, OPEN_TICKS + 60);
            } else {
                dataTracker.set(WAIT_FOR_DEPARTURE, false);
                phase(ROOTED, 0);
            }
            return;
        }
        if (elapsed == 4) AddonSoundRange.play(this, RegAddonSounds.BOUGH_SPROUT, .86f, 1f);
        if (elapsed == 4 || elapsed == 9 || elapsed == 15) {
            var ground = world.getBlockState(getSteppingPos());
            if (!ground.isAir()) world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, ground),
                    getX(), getY() + .06, getZ(), 8, .16 + elapsed * .02, .06, .16 + elapsed * .02, .09);
        }
    }

    private void playPetalSounds(int phase, long elapsed) {
        // Cue each layer as its bones start to move. A phase change cancels the remaining cues.
        switch (phase) {
            case OPEN -> {
                if (elapsed != 1 && elapsed != 8 && elapsed != BrainFruitOccupant.OUTER_OPEN + 8) return;
                boolean firstBloom = occupant().birthing() && BoughTransformation.openingForBirth(owner());
                // The outer leaves on first growth have a longer lead-in to the petal sweep.
                if (elapsed == (firstBloom ? 1 : 8)) AddonSoundRange.play(this,
                        firstBloom ? RegAddonSounds.BOUGH_UNFURL : RegAddonSounds.BRAIN_FRUIT_OUTER_OPEN, .78f, 1f);
                if (elapsed == BrainFruitOccupant.OUTER_OPEN + 8) AddonSoundRange.play(this,
                        firstBloom ? RegAddonSounds.BOUGH_BLOOM : RegAddonSounds.BRAIN_FRUIT_INNER_OPEN, .72f, 1f);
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

    @Override public boolean damage(DamageSource source, float amount) {
        float health = getHealth();
        float absorption = getAbsorptionAmount();
        boolean hit = super.damage(source, amount);
        if (hit && !getWorld().isClient && owner() != null && !packing && !shrinking() && !isMigrating()
                && dataTracker.get(PHASE) != EMPTY && (getHealth() < health || getAbsorptionAmount() < absorption)) {
            BrainFruitLife.hurt(this, health);
        }
        return hit;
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
        if (journey != null) journey.save(nbt);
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
        journey = isMigrating() && nbt.contains("DestX") ? new BrainFruitJourney(nbt) : null;
        if (journey != null) faceRoute();
        setAiDisabled(true);
        setNoGravity(true);
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new BrainFruitPetals<>(this, "petals", this::petalAnimation));
    }

    public RawAnimation petalAnimation() {
        return switch (dataTracker.get(PHASE)) {
            case OPEN -> BLOOM;
            case CLOSE, CLOSE_AFTER_BIRTH -> FOLD;
            case NEST_CLOSE -> NEST_FOLD;
            case BURROW, TRAVEL -> DIG;
            case SURFACE -> RISE;
            case GROW -> GROWING;
            case EMPTY -> EMPTY_PETALS;
            default -> IDLE;
        };
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
