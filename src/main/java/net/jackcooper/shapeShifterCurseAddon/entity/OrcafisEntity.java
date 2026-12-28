package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.List;
import java.util.Locale;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.MancianimaSunset;
import net.jackcooper.shapeShifterCurseAddon.ability.NightmareFearManager;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.anomaly.FrozenControl;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import org.joml.Vector3f;

/** A coastal predator with authored locomotion and committed hunting attacks. */
public final class OrcafisEntity extends PathAwareEntity implements GeoEntity {
    private static final float MAX_HEALTH = 300;
    public static final float FATHER_SCALE = 1.15f;
    private static final Identifier FATHER_LOOT = new Identifier("ssc_addon", "entities/orcafis_father");
    private static final float PREVIOUS_MAX_HEALTH = 500;
    private static final double ARMOR = 12, ARMOR_TOUGHNESS = 6;
    public static final int UNDERTOW_DRAW_TICKS = 100;
    static final int JET_RANGE_SQUARED = 18 * 18;
    public static final int JET_START = 14, JET_END = JET_START + 40;
    // Front seam of the closed lips, shared by collision and rendering.
    public static final float LIP_Y = 99.79703f / 16, LIP_Z = 3.28202f / 16;
    static final String SURFACE_JET_CLIP = "water_jet_surface";
    private static final RawAnimation SURFACE_JET_ANIMATION = RawAnimation.begin().thenPlay("animation.orcafis." + SURFACE_JET_CLIP);
    private static final int STUDY_REST_TICKS = 25;
    public enum Motion {
        WALK("walk", 60), BURROW("burrow_swim", 80), BREACH("dolphin_breach", 166),
        SWEEP("tail_sweep", 51), DASH("water_dash", 83), WAVE("tidal_wall", 100),
        SWIM("swim", 100), REST("idle", 100), DIVE("dive", 32),
        RETURN("swim_return", 50), SURFACE("surface", 32),
        POUNCE("water_pounce", 166), PLOW("shore_plow", 74), TIDE("tidal_pulse", 146), RISE("breach_rise", 14),
        WATER_LUNGE("water_lunge", 26), LAND_BITE("land_bite", 20), WATER_BITE("water_bite", 20),
        BURROW_ENTER("burrow_enter", 24), ROCK_TOSS("rock_toss", 56),
        ROLL_LEFT("roll_left", 46), ROLL_RIGHT("roll_right", 46),
        UNDERTOW("undertow", UNDERTOW_DRAW_TICKS + 10), WATER_JET("water_jet", JET_END + 16),
        SWALLOW("swallow", 56), LAY("lay", 42), BURROW_EXIT("burrow_enter", 24);

        public final String clip;
        public final int ticks;
        final RawAnimation animation;

        Motion(String clip, int ticks) {
            this.clip = clip;
            this.ticks = ticks;
            this.animation = RawAnimation.begin().thenPlay("animation.orcafis." + clip);
        }

        boolean huntingAttack() {
            return this == POUNCE || this == PLOW || this == TIDE || this == WATER_LUNGE
                    || this == LAND_BITE || this == WATER_BITE;
        }

        Motion attackSkill() {
            return switch (this) {
                case ROLL_RIGHT -> ROLL_LEFT;
                case WATER_LUNGE -> DASH;
                case BREACH, SWEEP, DASH, WAVE, POUNCE, PLOW, TIDE, LAND_BITE, WATER_BITE,
                        ROCK_TOSS, ROLL_LEFT, UNDERTOW, WATER_JET -> this;
                default -> null;
            };
        }

        // Only the part AFTER all damage, sounds and collision windows can run at double speed.
        // A tidal wall is active through its final frame, so it recovers faster in the subsequent dive.
        int recoveryStart() {
            return switch (this) {
                case BREACH -> OrcafisLandAttacks.IMPACT + 30;
                case POUNCE -> OrcafisSplashWave.IMPACT + OrcafisSplashWave.MAIN.duration;
                case TIDE -> OrcafisTidePulse.END;
                case SWEEP -> 34;
                case PLOW -> 52;
                case ROLL_LEFT, ROLL_RIGHT -> OrcafisShoreAttack.ROLL_LAND;
                case LAND_BITE, WATER_BITE -> OrcafisHuntingAttack.BITE_IMPACT;
                case WATER_LUNGE -> 20;
                case DASH -> 49;
                case RETURN -> 12;
                case ROCK_TOSS -> OrcafisRockEntity.RELEASE;
                case UNDERTOW -> UNDERTOW_DRAW_TICKS;
                case WATER_JET -> JET_END;
                default -> ticks;
            };
        }

        static Motion fromName(String value) {
            if ("burrow_exit".equalsIgnoreCase(value)) return BURROW_EXIT;
            if ("cruise".equalsIgnoreCase(value)) return SWIM;
            if ("bubble_hunt".equalsIgnoreCase(value) || "water_vortex".equalsIgnoreCase(value)) return TIDE;
            for (Motion motion : values()) {
                if (motion.clip.equals(value.toLowerCase(Locale.ROOT))) return motion;
            }
            return null;
        }
    }

    private static final TrackedData<Integer> ACTION = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private Motion trackedMotion;
    private static final TrackedData<Long> START = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<Integer> DURATION = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> PAUSED_TICK = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Byte> BURROW_STATE = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Float> BURROW_YAW = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final BlockStateParticleEffect BLACK_SOIL = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE_POWDER.getDefaultState());
    private static final BlockStateParticleEffect MUD = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.MUD.getDefaultState());
    private static final TrackedData<Float> WATERLINE = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.FLOAT);
    public float tideWaterline() { return dataTracker.get(WATERLINE); }
    private static final TrackedData<NbtCompound> SPLASH_POINTS = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.NBT_COMPOUND);
    private final Vec3d[] wakePositions = new Vec3d[17];
    private int wakeHead, wakeCount;
    private float previousBurrowYaw, lastBurrowYaw;

    public Vec3d splashPoint(boolean landing) {
        NbtCompound points = dataTracker.get(SPLASH_POINTS);
        if (!points.contains("Y")) return null;
        return new Vec3d(points.getDouble(landing ? "EndX" : "StartX"), points.getDouble("Y"),
                points.getDouble(landing ? "EndZ" : "StartZ"));
    }

    /** Interpolated world-space points along the trail drawn by this particular animal. */
    public Vec3d wakePoint(int ticksAgo, float partial) {
        if (ticksAgo + 1 >= wakeCount) return null;
        int index = Math.floorMod(wakeHead - ticksAgo, wakePositions.length);
        return wakePositions[Math.floorMod(index - 1, wakePositions.length)].lerp(wakePositions[index], partial);
    }

    private void recordWake() {
        if (motion() != Motion.DASH && motion() != Motion.RETURN && motion() != Motion.WATER_LUNGE) { wakeCount = 0; return; }
        Vec3d pos = getPos();
        if (wakeCount > 0 && pos.squaredDistanceTo(wakePositions[wakeHead]) > 36) wakeCount = 0;
        wakeHead = (wakeHead + 1) % wakePositions.length;
        wakePositions[wakeHead] = pos;
        wakeCount = Math.min(wakeCount + 1, wakePositions.length);
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(getDisplayName(), BossBar.Color.BLUE, BossBar.Style.PROGRESS);
    private Motion solo;
    private final OrcafisEncounter encounter = new OrcafisEncounter(this);
    private final OrcafisParts parts = new OrcafisParts();
    private OrcafisCollisionRig.Pose pose;
    private PronePose prone;
    private record PronePose(Vec3d position, float yaw, OrcafisCollisionRig.Pose pose) {}
    private OrcafisShoreAttack shoreAttack;
    private static final TrackedData<Float> JET_PITCH = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> JET_LENGTH = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> DRAWING_WATER = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Vector3f> JET_ORIGIN = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
    private static final TrackedData<Vector3f> JET_DIRECTION = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
    private static final TrackedData<Boolean> SURFACE_JET = DataTracker.registerData(OrcafisEntity.class,TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Byte> NEST_STATE = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BYTE);
    // Append family data so the existing motion and projectile tracker indices remain stable.
    private static final TrackedData<Boolean> FAST_RECOVERY = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> FATHER = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> DOWNED = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Byte> SEA_HORIZON = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Integer> EGG_TARGET = DataTracker.registerData(OrcafisEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private OrcafisNest nest;
    private boolean offlinePlayerKill;
    private boolean rescueRise;
    private boolean guardStrike;
    public final OrcafisFamily family = new OrcafisFamily(this);

    public boolean isMotherTo(PlayerEntity player) { return family.isMotherTo(player); }
    public boolean isFather() { return dataTracker.get(FATHER); }
    public int seaHorizon() { return dataTracker.get(SEA_HORIZON); }
    void setSeaHorizon(int distance) { dataTracker.set(SEA_HORIZON, (byte)distance); }

    @Override public boolean canBeSpectated(ServerPlayerEntity viewer) {
        int horizon = seaHorizon();
        return super.canBeSpectated(viewer)
                && (horizon == 0 || OrcafisVoyage.inSight(viewer, getPos(), horizon));
    }
    public float bodyScale() { return isFather() ? FATHER_SCALE : 1; }
    public boolean isDowned() { return dataTracker.get(DOWNED); }
    boolean risingFromRescue() { return rescueRise; }

    public void setFather(boolean value) {
        if (value == isFather()) return;
        float fraction = getHealth() / getMaxHealth();
        dataTracker.set(FATHER, value);
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(MAX_HEALTH * bodyScale());
        setHealth(fraction * getMaxHealth());
        bossBar.setName(getDisplayName());
    }

    public void setDowned(boolean value) {
        if (value == isDowned()) return;
        if (value && nest != null) nest.cancelRetrieval();
        dataTracker.set(DOWNED, value);
        dataTracker.set(PAUSED_TICK, -1);
        if (value) setVelocity(Vec3d.ZERO);
        if (nest != null) setNestState(OrcafisNest.GUARD);
        begin(value ? Motion.LAY : Motion.RISE);
        rescueRise = !value;
    }

    @Override public EntityDimensions getDimensions(EntityPose pose) {
        EntityDimensions base = super.getDimensions(pose);
        if (!isFather() && !isDowned()) return base;
        // The registered dimensions are fixed, so EntityDimensions.scaled() would return them unchanged.
        float scale = bodyScale();
        return EntityDimensions.fixed(base.width * scale, (isDowned() ? 1.75f : base.height) * scale);
    }

    @Override protected Identifier getLootTableId() {
        return isFather() ? FATHER_LOOT : super.getLootTableId();
    }

    @Override protected Text getDefaultName() {
        return isFather() ? Text.translatable("entity.ssc_addon.orcafis.father") : super.getDefaultName();
    }

    public boolean attacking() {
        return switch (motion()) {
            case WALK, SWIM, BURROW, BURROW_ENTER, BURROW_EXIT, REST, LAY, SWALLOW -> false;
            default -> true;
        };
    }

    public @Nullable OrcafisNest nest() { return nest; }
    public byte nestState() { return dataTracker.get(NEST_STATE); }
    void setNestState(byte state) { dataTracker.set(NEST_STATE, state); }
    void retrieveEgg(@Nullable PlayerEntity egg) { dataTracker.set(EGG_TARGET, egg == null ? -1 : egg.getId()); }
    public boolean retrieving(PlayerEntity egg) { return dataTracker.get(EGG_TARGET) == egg.getId(); }
    public @Nullable PlayerEntity carriedEgg() {
        int id = dataTracker.get(EGG_TARGET);
        return id != -1 && getWorld().getEntityById(id) instanceof PlayerEntity egg
                && egg.getVehicle() instanceof OrcafisPartEntity part && part.belongsTo(this) ? egg : null;
    }

    OrcafisPartEntity headPart() { return parts.head(); }

    boolean surfaceJet() { return motion() == Motion.WATER_JET && dataTracker.get(SURFACE_JET); }
    boolean canReleaseJet() {
        LivingEntity target = attackTarget();
        return solo != null || target != null && encounter.rangedTarget(target,JET_RANGE_SQUARED);
    }
    void recoverJet() { dataTracker.set(START,getWorld().getTime()-JET_END); }
    void relaxJet(Vec3d aim,int elapsed) {
        float remaining = MathHelper.clamp((Motion.WATER_JET.ticks-elapsed)/(float)(Motion.WATER_JET.ticks-JET_END),0,1);
        dataTracker.set(JET_PITCH,(float)Math.asin(MathHelper.clamp(aim.y,-1,1))*remaining*remaining*(3-2*remaining));
        pose = null;
    }

    OrcafisCollisionRig.Pose bodyPose() {
        if (pose != null) return pose;
        // Only the held frame of the reversed rise is static. Movement or a rotation changes
        // its world-space boxes. Switching scale or leaving the downed state clears the cache.
        if (isDowned() && motion() == Motion.LAY && motionTick(0) >= Motion.RISE.ticks) {
            if (prone == null || bodyYaw != prone.yaw || !getPos().equals(prone.position))
                prone = new PronePose(getPos(), bodyYaw, OrcafisCollisionRig.sample(this));
            pose = prone.pose;
        } else pose = OrcafisCollisionRig.sample(this);
        return pose;
    }

    public Vec3d animatedMouth(float delta) {
        return OrcafisCollisionRig.sample(this, delta).mouth().add(getLerpedPos(delta).subtract(getPos()));
    }

    void lowerToEgg(float pitch) {
        begin(Motion.SWALLOW);
        dataTracker.set(JET_PITCH, pitch);
    }

    void liftEggFrom(int tick) {
        dataTracker.set(START, getWorld().getTime() - (OrcafisEggRetrieval.LIFT_END - tick));
        pose = null;
    }

    public float neckElevation(float delta) {
        if (motion() == Motion.SWALLOW && nestState() == OrcafisNest.RETRIEVING)
            return OrcafisEggRetrieval.neckPitch(motionTick(delta), dataTracker.get(JET_PITCH));
        if (motion() == Motion.SWIM && carriedEgg() != null)
            return OrcafisEggRetrieval.swimmingPitch(motionTick(delta));
        return jetElevation();
    }

    public float jetElevation() {
        if (motion() == Motion.REST && nestState() == OrcafisNest.ASLEEP) {
            return -.32f + .035f * MathHelper.cos(getWorld().getTime() % 50 * (MathHelper.TAU / 50));
        }
        return motion() == Motion.WATER_JET || motion() == Motion.UNDERTOW ? dataTracker.get(JET_PITCH) : 0;
    }
    public float jetLength() { return dataTracker.get(JET_LENGTH); }
    public float undertowOffset() {
        return motion() == Motion.UNDERTOW ? (float)Math.min(0, tideWaterline()-getY()-1.2) : 0;
    }
    void aimIntake(Vec3d target) {
        Vec3d delta = target.subtract(getPos().add(0,(.6+undertowOffset())*bodyScale(),0));
        face(delta,15);
        float pitch = (float)Math.atan2(delta.y,Math.max(1,delta.horizontalLength()));
        float previous = dataTracker.get(JET_PITCH);
        dataTracker.set(JET_PITCH,previous+MathHelper.clamp(pitch-previous,-.12f,.12f));
        pose = null;
    }
    void aimJet(Vec3d direction) {
        face(direction,180);
        dataTracker.set(JET_PITCH,(float)Math.asin(MathHelper.clamp(direction.y,-1,1)));
        pose = null;
    }
    void jetLength(float length) { dataTracker.set(JET_LENGTH,length); }
    public Vec3d jetOrigin() { return new Vec3d(dataTracker.get(JET_ORIGIN)); }
    public Vec3d jetDirection() { return new Vec3d(dataTracker.get(JET_DIRECTION)); }
    public boolean drawingWater() { return dataTracker.get(DRAWING_WATER); }
    void drawingWater(boolean wet) { dataTracker.set(DRAWING_WATER,wet); }
    void trackMouth(Vec3d offset, Vec3d direction) {
        dataTracker.set(JET_ORIGIN,offset.toVector3f());
        dataTracker.set(JET_DIRECTION,direction.toVector3f());
    }
    void jetRay(Vec3d offset, Vec3d direction, float length) {
        trackMouth(offset,direction);
        jetLength(length);
    }
    LivingEntity attackTarget() {
        return getTarget() != null ? getTarget() : solo != null ? nearbyTarget() : null;
    }
    private double startY, targetY;
    private OrcafisHuntingAttack hunt;

    static boolean isHuntTarget(PlayerEntity p) {
        // Recheck the current form on impact as well as acquisition, even for rocks already in flight.
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && !OrcafisBabyForm.is(p)
                && !OrcafisIncubation.active(p);
    }

    private boolean canHunt(PlayerEntity player) {
        return !isFather() && isHuntTarget(player) && (nest == null || family.canHunt(player));
    }

    boolean canPursue(PlayerEntity player) {
        return canHunt(player) && (nest == null || nest.inTerritory(player.getPos())) && canTrack(player);
    }

    private boolean canTrack(LivingEntity target) {
        return !target.hasStatusEffect(SscAddon.PLAYING_DEAD)
                && !target.hasStatusEffect(SscAddon.TRUE_INVISIBILITY)
                && !MancianimaSunset.isActive(this) && !DomainManager.blocksTargeting(this, target)
                && NightmareFearManager.isMobAggroAllowed(this, target);
    }

    boolean canDefendAgainst(LivingEntity target) {
        return target != this && target.isAlive() && !target.isSpectator() && target.getWorld() == getWorld()
                && (!(target instanceof PlayerEntity p) || !p.isCreative() && !OrcafisIncubation.active(p)
                        && !family.isParentOf(p))
                && canTrack(target);
    }

    private boolean canHitThreat(LivingEntity target) {
        return family.canHit(target) && canDefendAgainst(target);
    }

    // A mother can still capture an ordinary attacker in her nest. Keep that encounter
    // on the hunting path, but give its attacks the same collateral protection as defence.
    private boolean guardingAgainstPrey() {
        LivingEntity prey = getTarget();
        return nest != null && prey != null && family.canHit(prey);
    }

    boolean defendingFamily() {
        return guardStrike || encounter.defending() || family.restrictCombat() || guardingAgainstPrey();
    }

    List<? extends LivingEntity> attackTargets(Box area) {
        return attackTargets(area, defendingFamily());
    }

    List<? extends LivingEntity> attackTargets(Box area, boolean threatsOnly) {
        // Keep the cheaper player-only query during ordinary hunts. A launched rock retains its
        // defence restriction even if the family has already gone home when the rock lands.
        if (threatsOnly) return getWorld().getEntitiesByClass(LivingEntity.class, area, this::canHitThreat);
        if (nest == null && !isFather()) return getWorld().getEntitiesByClass(PlayerEntity.class, area, OrcafisEntity::isHuntTarget);
        return getWorld().getEntitiesByClass(PlayerEntity.class, area, this::canHunt);
    }

    boolean hit(LivingEntity victim, float damage) {
        return victim.damage(family.damageSource(victim, getDamageSources().mobAttack(this)), damage);
    }

    double travelSpeed(double speed) {
        return family.enraged() ? speed * 1.35 : speed;
    }

    double climbStroke(double rise) {
        // A web scales the next move to 5% vertically. A fraction of the remaining rise
        // would converge just below the lip. Keep taking finite, still slowed strokes.
        double scale = movementMultiplier.y;
        return Math.min(.35, scale > 0 && scale < 1 ? rise / scale : rise);
    }

    PlayerEntity nearbyTarget() {
        PlayerEntity closest = null;
        double range = 24 * 24;
        for (PlayerEntity p : getWorld().getPlayers()) {
            double d = squaredDistanceTo(p);
            if (d <= range && canPursue(p) && (nest == null || nest.canSpot(p))) {
                range = d;
                closest = p;
            }
        }
        return closest;
    }


    public OrcafisEntity(EntityType<? extends OrcafisEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setPersistent();
    }

    @Override public int getMinAmbientSoundDelay() { return 360; }

    @Override protected @Nullable SoundEvent getAmbientSound() {
        if (isAiDisabled() || isMotionPaused() || solo != null || getTarget() != null || !encounter.idle()) return null;
        if (nest != null && nestState() != OrcafisNest.GUARD) return null;
        return switch (motion()) {
            case REST, WALK, SWIM -> OrcafisSounds.AMBIENT;
            default -> null;
        };
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return OrcafisSounds.HURT; }
    @Override protected SoundEvent getDeathSound() { return OrcafisSounds.DEATH; }

    boolean idleForBait() {
        return nest == null && !isFather() && solo == null && !isAiDisabled() && !immobilizedByIce() && getTarget() == null && encounter.idle();
    }

    boolean followBait(PlayerEntity player, Vec3d bait) {
        return nest == null && !isFather() && encounter.followBait(player, bait);
    }

    @Override
    public int getXpToDrop() {
        return 500;
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_ARMOR, ARMOR)
                .add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, ARMOR_TOUGHNESS)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 96);
    }

    @Override protected EntityNavigation createNavigation(World world) {
        return new AmphibiousSwimNavigation(this, world);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.setPercent(getHealth() / getMaxHealth());
        bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Text name) {
        super.setCustomName(name);
        bossBar.setName(getDisplayName());
    }

    /** The thirty-second rescue window outlasts vanilla's five-second player credit. */
    void succumb(DamageSource source, boolean killedByPlayer) {
        if (!isAlive()) return;
        if (killedByPlayer) {
            playerHitTimer = 100;
            if (source.getAttacker() instanceof PlayerEntity killer) attackingPlayer = killer;
            // LAST_DAMAGE_PLAYER requires the actual entity. Only the egg pool needs an
            // offline fallback, and only for this death, never for a subsequent rescued life.
            offlinePlayerKill = attackingPlayer == null;
        } else if (source.getAttacker() instanceof LivingEntity killer) {
            setAttacker(killer);
        }
        setHealth(0);
        onDeath(source);
        offlinePlayerKill = false;
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!getWorld().isClient) bossBar.setVisible(false);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        trackedMotion = Motion.WALK;
        dataTracker.startTracking(ACTION, trackedMotion.ordinal());
        dataTracker.startTracking(START, -1L);
        dataTracker.startTracking(WATERLINE, 0f);
        dataTracker.startTracking(JET_PITCH, 0f);
        dataTracker.startTracking(JET_LENGTH, 0f);
        dataTracker.startTracking(SURFACE_JET,false);
        dataTracker.startTracking(NEST_STATE, (byte)0);
        dataTracker.startTracking(DRAWING_WATER,false);
        dataTracker.startTracking(JET_ORIGIN,new Vector3f());
        dataTracker.startTracking(JET_DIRECTION,new Vector3f(0,0,1));
        dataTracker.startTracking(SPLASH_POINTS, new NbtCompound());
        dataTracker.startTracking(DURATION, Motion.WALK.ticks);
        dataTracker.startTracking(PAUSED_TICK, -1);
        dataTracker.startTracking(FAST_RECOVERY, false);
        dataTracker.startTracking(FATHER, false);
        dataTracker.startTracking(DOWNED, false);
        dataTracker.startTracking(BURROW_STATE, (byte)0);
        dataTracker.startTracking(BURROW_YAW, 0f);
        dataTracker.startTracking(SEA_HORIZON, (byte)0);
        dataTracker.startTracking(EGG_TARGET, -1);
    }

    public Motion motion() {
        return trackedMotion;
    }

    public float motionTick(float partialTick) {
        float tick = elapsedTicks(partialTick);
        if (dataTracker.get(FAST_RECOVERY)) tick += Math.max(0, tick - motion().recoveryStart());
        return tick;
    }

    private float elapsedTicks(float partialTick) {
        int paused = dataTracker.get(PAUSED_TICK);
        if (paused >= 0) return paused;
        long start = dataTracker.get(START);
        return start < 0 ? 0 : Math.max(0, getWorld().getTime() - start + partialTick);
    }

    public boolean isMotionPaused() {
        return dataTracker.get(PAUSED_TICK) >= 0;
    }

    private boolean immobilizedByIce() {
        return isAlive() && (FrozenControl.blocked(this) || isFrozen());
    }

    private void updateMotionClock(boolean frozen) {
        long now = getWorld().getTime();
        long start = dataTracker.get(START);
        int paused = dataTracker.get(PAUSED_TICK);
        if (frozen && paused < 0) {
            // The current frame has not played yet. Remember the previous action frame.
            dataTracker.set(PAUSED_TICK, start < 0 ? 0 : (int)Math.max(0, now - start - 1));
        } else if (!frozen && paused >= 0) {
            if (start >= 0) dataTracker.set(START, now - paused - 1);
            dataTracker.set(PAUSED_TICK, -1);
        }
    }

    public void playStudy(Motion motion) {
        solo = motion;
        if (motion == null) begin(Motion.REST);
        else startSequence();
    }

    boolean begin(Motion motion) {
        if (!encounter.ready(motion)) return false;
        if (motion == Motion.BURROW) {
            if (motion() == Motion.BURROW_ENTER) {
                if (motionTick(0) < Motion.BURROW_ENTER.ticks) return true;
            } else if (!belowGround() && !waterAtFeet()) {
                motion = Motion.BURROW_ENTER;
            }
        }
        LivingEntity target = attackTarget();
        if (motion == Motion.WAVE && target != null) face(target.getPos().subtract(getPos()), 180);
        OrcafisHuntingAttack next = motion == Motion.RETURN && hunt != null ? hunt
                : motion.huntingAttack() || motion == Motion.DASH || motion == Motion.RETURN
                    || motion == Motion.BREACH || motion == Motion.SWEEP || motion == Motion.WAVE
                ? OrcafisHuntingAttack.lock(this, target, motion) : null;
        if (solo == null && motion == Motion.DASH && !next.hasDashRoute()) {
            if (target == null || squaredDistanceTo(target) > 64) return false;
            motion = Motion.WATER_LUNGE;
            next = OrcafisHuntingAttack.lock(this, target, motion);
        }
        encounter.recordAttack(motion,getWorld().getTime());
        // Persist the launch restriction even when a temporary threat expires mid-attack.
        guardStrike = motion.attackSkill() != null && guardingAgainstPrey();
        rescueRise = false;
        pose = null;
        shoreAttack = OrcafisShoreAttack.start(this,motion,target);
        if (motion == Motion.UNDERTOW) dataTracker.set(WATERLINE,(float)swimmingSurface());
        dataTracker.set(JET_PITCH,0f);
        dataTracker.set(JET_LENGTH,0f);
        drawingWater(false);
        hunt = next;
        if (motion == Motion.TIDE) dataTracker.set(WATERLINE, hunt.waterline());
        if (motion == Motion.POUNCE) dataTracker.set(SPLASH_POINTS, hunt.splashPoints());
        startY = targetY = getY();
        int duration = motionDuration(motion);
        boolean surfaceJet = false;
        if (motion == Motion.WATER_JET && waterAtFeet()) {
            double surface = swimmingSurface();
            double rise = surface-startY;
            surfaceJet = rise >= -.01 && rise < 2 && !getWorld().getBlockCollisions(this,
                    getBoundingBox().stretch(0,Math.max(0,rise),0).contract(.001)).iterator().hasNext();
            if (surfaceJet) targetY = surface;
        }
        dataTracker.set(SURFACE_JET,surfaceJet);
        if (motion == Motion.DIVE || motion == Motion.SURFACE) {
            targetY = waterDestination(motion);
            duration = Math.max(duration, MathHelper.ceil(Math.abs(targetY - startY) * 4));
            if (solo == null && family.enraged()) duration = MathHelper.ceil(duration / 1.35);
        }
        dataTracker.set(FAST_RECOVERY, solo == null && motion.recoveryStart() < motion.ticks && family.enraged());
        dataTracker.set(DURATION, duration);
        dataTracker.set(ACTION, motion.ordinal());
        dataTracker.set(START, getWorld().getTime());
        pose = null;
        return true;
    }

    private int motionDuration(Motion motion) {
        if (motion == Motion.BURROW && solo == null) return 120;
        // The pause between demonstrations is shorter than the full five-second idle clip.
        if (motion == Motion.REST && solo != null && solo != Motion.REST) return STUDY_REST_TICKS;
        return motion.ticks;
    }

    boolean waterAtFeet() {
        BlockPos feet = getBlockPos();
        return waterAt(feet) || waterAt(BlockPos.ofFloored(getX(), getY() - .1, getZ()));
    }

    double swimmingSurface() {
        return waterDestination(Motion.SURFACE);
    }

    private boolean waterAt(BlockPos pos) {
        return getWorld().getFluidState(pos).isIn(FluidTags.WATER);
    }

    boolean approachingBank(Vec3d goal) {
        Vec3d toward = goal.subtract(getPos()).multiply(1,0,1).normalize();
        BlockPos ahead = BlockPos.ofFloored(getPos().add(toward.multiply(getWidth()*.5 + .7)));
        int top = getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,ahead.getX(),ahead.getZ());
        return !waterAt(ahead.withY(top-1));
    }

    private double waterDestination(Motion motion) {
        BlockPos pos = getBlockPos();
        if (!waterAt(pos)) pos = BlockPos.ofFloored(getX(), getY() - .1, getZ());
        if (!waterAt(pos)) return getY();
        if (motion == Motion.SURFACE) {
            while (pos.getY() + 1 < getWorld().getTopY() && waterAt(pos.up())) pos = pos.up();
            return pos.getY() + 1;
        }
        while (pos.getY() > getWorld().getBottomY() && waterAt(pos.down())
                && getWorld().getBlockState(pos.down()).getCollisionShape(getWorld(), pos.down()).isEmpty()) {
            pos = pos.down();
        }
        double available = Math.max(0, getY() - pos.getY());
        double nearFloor = pos.getY() + Math.min(2.0, available * .35);
        // The dash sweeps twenty-four blocks forward and ten to the side.
        // Leave room for the body when the seabed rises inside the turn.
        Vec3d forward = Vec3d.fromPolar(0, getYaw());
        double cruiseY = nearFloor;
        for (int along = -6; along <= 24; along += 3) {
            for (int side = 0; side <= 10; side += 2) {
                int x = MathHelper.floor(getX() + along * forward.x + side * forward.z);
                int z = MathHelper.floor(getZ() + along * forward.z - side * forward.x);
                int floor = getWorld().getTopY(Heightmap.Type.OCEAN_FLOOR, x, z);
                if (floor + 2 > cruiseY && floor < getY() && waterAt(new BlockPos(x, floor, z))) {
                    cruiseY = floor + 2;
                }
            }
        }
        return Math.max(nearFloor, Math.min(getY() - 6, cruiseY));
    }

    private void startSequence() {
        if (solo == null) {
            begin(waterAtFeet() ? Motion.SWIM : Motion.WALK);
        } else if (solo == Motion.WAVE && waterAtFeet()) {
            begin(waterDestination(Motion.SURFACE) - getY() > .15 ? Motion.SURFACE : Motion.WAVE);
        } else if (solo == Motion.ROLL_LEFT || solo == Motion.ROLL_RIGHT) {
            begin(Motion.BREACH);
        } else {
            begin(solo);
        }
    }

    private Motion after(Motion motion) {
        if (motion == Motion.BURROW_ENTER) return Motion.BURROW;
        if (solo == null) return encounter.after(motion);
        return switch (motion) {
            case BREACH -> solo == Motion.ROLL_LEFT || solo == Motion.ROLL_RIGHT ? solo : OrcafisShoreAttack.afterProne(this);
            case RISE -> Motion.REST;
            case POUNCE -> solo == Motion.POUNCE ? Motion.POUNCE : Motion.DASH;
            case WAVE -> Motion.DIVE;
            case DIVE -> Motion.SWIM;
            case SWIM -> solo == Motion.SWIM ? Motion.SWIM : Motion.DASH;
            case DASH -> Motion.RETURN;
            case RETURN -> solo == Motion.DASH ? Motion.SWIM : Motion.SURFACE;
            case SURFACE -> Motion.WAVE;
            case REST -> solo == Motion.ROLL_LEFT || solo == Motion.ROLL_RIGHT ? Motion.BREACH : solo;
            default -> Motion.REST;
        };
    }

    @Override
    public void tick() {
        boolean frozen = immobilizedByIce();
        if (frozen) setVelocity(Vec3d.ZERO);
        super.tick();
        if (getWorld().isClient) {
            previousBurrowYaw = lastBurrowYaw;
            lastBurrowYaw = dataTracker.get(BURROW_YAW);
            if (!isMotionPaused()) {
                recordWake();
                if (dataTracker.get(BURROW_STATE) == 2 && age % 2 == 0) scatterSoil();
            }
            if (hasBurrowMound()) setBoundingBox(calculateBoundingBox());
            return;
        }
        bossBar.setPercent(getHealth() / getMaxHealth());
        setVelocity(0, 0, 0);
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
        if (!isAlive()) { parts.remove(); return; }
        frozen |= immobilizedByIce();
        updateMotionClock(frozen);
        pose = null;
        Vec3d beforeStep = getPos();
        if (rescueRise && motionTick(0) >= Motion.RISE.ticks) begin(Motion.REST);
        if (nest != null && (isAiDisabled() || solo != null)) nest.cancelRetrieval();
        if (!isAiDisabled() || solo != null || isDowned()) tickBehavior(frozen, beforeStep);
        if (!isAlive()) { parts.remove(); return; }
        updateBurrow(beforeStep);
        parts.tick(this);
    }

    private void tickBehavior(boolean frozen, Vec3d beforeStep) {
        if (solo == null && encounter.tick(frozen)) return;
        if (frozen) return;
        if (dataTracker.get(START) < 0) startSequence();
        Motion motion = motion();
        int elapsed = (int)motionTick(0);
        int duration = dataTracker.get(DURATION);
        if (surfaceJet()) {
            double lift = elapsed < JET_START ? elapsed/(double)JET_START
                    : MathHelper.clamp((duration-elapsed)/(double)(duration-JET_END),0,1);
            setPosition(getX(),MathHelper.lerp(lift*lift*(3-2*lift),startY,targetY),getZ());
        }
        if (shoreAttack != null && elapsed < duration) shoreAttack.tick(this,motion,elapsed);
        if (hunt != null && (elapsed < duration || motion == Motion.RETURN)) {
            hunt.tick((ServerWorld)getWorld(), this, motion, Math.min(elapsed, duration));
        }
        if (motion == Motion.DIVE || motion == Motion.SURFACE) {
            double t = MathHelper.clamp((double)elapsed / duration, 0, 1);
            setPosition(getX(), MathHelper.lerp(t*t*(3-2*t), startY, targetY), getZ());
        }
        if (elapsed >= duration) {
            if (!begin(after(motion))) begin(solo == null ? (waterAtFeet() ? Motion.SWIM : Motion.WALK) : Motion.REST);
            return;
        }
        OrcafisSounds.tick(this, motion, elapsed, solo == Motion.WALK || beforeStep.squaredDistanceTo(getPos()) > .0001);
    }

    void attackLantern(SoulLanternEntity lamp) {
        Vec3d delta = lamp.getPos().subtract(getPos());
        boolean wet = waterAtFeet();
        Motion bite = wet ? Motion.WATER_BITE : Motion.LAND_BITE;
        double reach = OrcafisHuntingAttack.BITE_REACH * bodyScale();
        face(delta, 24);
        if (motion() == bite && motionTick(0) < bite.ticks) {
            if ((int)motionTick(0) == OrcafisHuntingAttack.BITE_IMPACT && canSee(lamp)
                    && delta.lengthSquared() <= reach * reach) {
                hit(lamp, 1);
            }
        } else if (delta.lengthSquared() > 16) {
            idleMotion(wet ? Motion.SWIM : Motion.WALK);
            if (wet) swimTowards(lamp.getPos(), 0.2);
            else move(MovementType.SELF, delta.multiply(1, 0, 1).normalize().multiply(0.16));
        } else if (!begin(bite)) {
            idleMotion(wet ? Motion.SWIM : Motion.REST);
        }
    }

    boolean belowGround() {
        float elapsed = motionTick(0);
        return motion() == Motion.BURROW || (motion() == Motion.PLOW && elapsed < 62)
                || (motion() == Motion.BREACH && elapsed < OrcafisLandAttacks.LIFT);
    }

    public boolean hasBurrowMound() {
        return dataTracker.get(BURROW_STATE) != 0 && moundStrength(motionTick(0)) > 0 && isAlive();
    }

    public float moundStrength(float elapsed) {
        return switch (motion()) {
            case BURROW_ENTER -> MathHelper.clamp((elapsed - 16) / 8, 0, 1);
            case BURROW_EXIT -> MathHelper.clamp(1 - elapsed / 8, 0, 1);
            case BURROW -> 1;
            case BREACH -> MathHelper.clamp((OrcafisLandAttacks.LIFT - elapsed) / 6, 0, 1);
            case PLOW -> MathHelper.clamp((Motion.PLOW.ticks - elapsed) / (Motion.PLOW.ticks - 62), 0, 1);
            default -> 0;
        };
    }

    public float burrowYaw(float partial) {
        float current = dataTracker.get(BURROW_YAW);
        return getWorld().isClient ? MathHelper.lerpAngleDegrees(partial, previousBurrowYaw, current) : current;
    }

    private void updateBurrow(Vec3d beforeStep) {
        byte previous = dataTracker.get(BURROW_STATE);
        byte state = 0;
        if (moundStrength(motionTick(0)) > 0 && !waterAtFeet()
                && OrcafisBurrowProfile.surface(getWorld(), getX(), getZ(), getY()) != null) {
            Vec3d delta = getPos().subtract(beforeStep);
            boolean moving = delta.horizontalLengthSquared() > .0004;
            state = (byte)(moving ? 2 : 1);
            if (moving) dataTracker.set(BURROW_YAW,
                    (float)Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            else if (previous == 0) dataTracker.set(BURROW_YAW, getYaw());
        }
        dataTracker.set(BURROW_STATE, state);
        if (state != 0 || previous != 0) setBoundingBox(calculateBoundingBox());
    }

    private void scatterSoil() {
        float yaw = dataTracker.get(BURROW_YAW);
        Vec3d forward = Vec3d.fromPolar(0,yaw);
        Vec3d right = new Vec3d(forward.z,0,-forward.x);
        float elapsed = motionTick(0);
        float strength = moundStrength(elapsed);
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float sideways = side*(.35f + random.nextFloat()*1.13f);
            float along = .35f + random.nextFloat()*2.25f;
            float lift = OrcafisBurrowProfile.lift(sideways,along,elapsed,strength);
            if (lift < .06f) continue;
            Vec3d sample = getPos().add(right.multiply(sideways*bodyScale())).add(forward.multiply(along*bodyScale()));
            var surface = OrcafisBurrowProfile.surface(getWorld(),sample.x,sample.z,sample.y);
            if (surface == null) continue;
            Vec3d velocity = forward.multiply(.09 + random.nextDouble()*.17)
                    .add(right.multiply(side*(.035 + random.nextDouble()*.09)))
                    .add(0,.09 + random.nextDouble()*.24,0);
            getWorld().addParticle(i % 4 == 0 ? MUD : BLACK_SOIL,
                    sample.x,surface.y()+lift+.04,sample.z,velocity.x,velocity.y,velocity.z);
        }
    }

    @Override protected Box calculateBoundingBox() {
        if (dataTracker != null && hasBurrowMound())
            return OrcafisBurrowProfile.collision(getPos(),dataTracker.get(BURROW_YAW),motionTick(0),moundStrength(motionTick(0)),bodyScale());
        return super.calculateBoundingBox();
    }

    @Override public void onTrackedDataSet(TrackedData<?> data) {
        if (data.equals(ACTION)) trackedMotion = Motion.values()[dataTracker.get(ACTION)];
        super.onTrackedDataSet(data);
        if (data.equals(FATHER) || data.equals(DOWNED)) {
            pose = null;
            prone = null;
            calculateDimensions();
        }
        if (data.equals(BURROW_STATE) || data.equals(BURROW_YAW)) setBoundingBox(calculateBoundingBox());
    }

    @Override public boolean isCollidable() { return hasBurrowMound(); }

    @Override public boolean collidesWith(Entity other) {
        if (other instanceof OrcafisPartEntity part) {
            OrcafisEntity owner = part.owner();
            // A resting partner's moving fluke can sweep across an otherwise clear channel.
            if (owner == this || owner != null && family.partner(owner) && owner.parts.tailTip(part)) return false;
        }
        return super.collidesWith(other);
    }

    @Override public void remove(RemovalReason reason) {
        if (parts != null && !getWorld().isClient) parts.remove();
        super.remove(reason);
    }

    @Override public boolean isPushable() { return false; }
    void face(Vec3d direction, float limit) {
        if (direction.horizontalLengthSquared() < .0001) return;
        float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
        setYaw(MathHelper.stepUnwrappedAngleTowards(getYaw(), yaw, limit));
        setBodyYaw(getYaw());
        setHeadYaw(getYaw());
    }

    void burrowTowards(Vec3d goal, double speed) {
        Vec3d delta = goal.subtract(getPos()).multiply(1, 0, 1);
        face(delta, 14);
        Vec3d step = getPos().add(delta.normalize().multiply(Math.min(delta.length(), travelSpeed(speed))));
        BlockPos column = BlockPos.ofFloored(step);
        if (!getWorld().isChunkLoaded(column.getX() >> 4, column.getZ() >> 4)) return;
        int surface = getWorld().getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        double y = OrcafisLandAttacks.groundY(getWorld(), step.x, step.z, getY());
        if (waterAt(new BlockPos(column.getX(),surface-1,column.getZ()))) {
            y = MathHelper.clamp(goal.y,y,Math.max(y,surface-.25));
        }
        setPosition(step.x,getY()+MathHelper.clamp(y-getY(),-1,1),step.z);
    }

    void swimTowards(Vec3d goal, double speed) {
        Vec3d delta = goal.subtract(getPos());
        face(delta, 10);
        if (delta.lengthSquared() < .001) return;
        Vec3d step = delta.normalize().multiply(Math.min(speed, delta.length()));
        if (waterAt(BlockPos.ofFloored(getPos().add(step)))) move(MovementType.SELF,step);
        else move(MovementType.SELF, new Vec3d(step.x,Math.min(0,step.y),step.z));
    }

    void idleMotion(Motion desired) {
        if (dataTracker.get(START) < 0 || motion() != desired || motionTick(0) >= dataTracker.get(DURATION)) begin(desired);
    }

    @Override public void takeKnockback(double strength, double x, double z) {
        if (immobilizedByIce() || motion() == Motion.WAVE || motion() == Motion.TIDE ||
                (motion() == Motion.BREACH && motionTick(0) >= 66 && motionTick(0) < 166)) return;
        super.takeKnockback(strength,x,z);
    }
    @Override public boolean damage(DamageSource source, float amount) {
        if (source.isOf(DamageTypes.IN_WALL) || !getWorld().isClient && family.blocks(source)) return false;
        if ((encounter.returning() || motion() == Motion.BURROW_ENTER || motion() == Motion.BURROW || (motion() == Motion.PLOW && motionTick(0) < 62) || (motion() == Motion.BREACH && motionTick(0)<19))
                && !source.isOf(DamageTypes.OUT_OF_WORLD) && !source.isOf(DamageTypes.GENERIC_KILL)) return false;
        float previous = getHealth() + getAbsorptionAmount();
        boolean downed = isDowned();
        boolean hit = super.damage(source, amount);
        if (hit && isAlive() && !getWorld().isClient && solo == null) {
            if (getHealth() + getAbsorptionAmount() < previous || !downed && isDowned()) family.hurt(source);
            if (nest != null) nest.disturbed();
            if (!isDowned() && !rescueRise && !defendingFamily() && source.getAttacker() instanceof PlayerEntity p) encounter.retaliate(p);
        }
        return hit;
    }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public boolean canBreatheInWater() { return true; }
    @Override public boolean canUsePortals() { return nest == null && !isFather() && super.canUsePortals(); }
    @Override public Box getVisibilityBoundingBox() {
        return super.getVisibilityBoundingBox().expand(26, 11, 26);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("OrcafisBossAttributes", true);
        if (isFather()) nbt.putBoolean("OrcafisFather", true);
        if (seaHorizon() != 0) nbt.putByte("SeaHorizon", (byte)seaHorizon());
        if (offlinePlayerKill) nbt.putBoolean("OrcafisPlayerKill", true);
        if (nest != null) nest.write(nbt);
        nbt.putBoolean("OrcafisHealth300", true);
        nbt.put("OrcafisAttackUses",encounter.saveAttackUses());
        if (solo != null) nbt.putString("OrcafisAction", solo.clip);
        else nbt.put("OrcafisEncounter", encounter.save());
        if (dataTracker.get(START) >= 0) {
            NbtCompound playback = new NbtCompound();
            playback.putString("Motion", motion() == Motion.BURROW_EXIT ? "burrow_exit" : motion().clip);
            playback.putInt("Elapsed", (int) elapsedTicks(0));
            if (dataTracker.get(FAST_RECOVERY)) playback.putBoolean("FastRecovery", true);
            if (rescueRise) playback.putBoolean("RescueRise", true);
            if (guardStrike) playback.putBoolean("GuardStrike", true);
            playback.putInt("Duration", dataTracker.get(DURATION));
            playback.putDouble("StartY", startY);
            playback.putDouble("TargetY", targetY);
            if (motion() == Motion.WATER_JET) playback.putBoolean("SurfaceJet",surfaceJet());
            if (hunt != null) playback.put("Hunt", hunt.save());
            if (shoreAttack != null) playback.put("ShoreAttack",shoreAttack.save());
            nbt.put("OrcafisPlayback", playback);
        }
        family.write(nbt);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        // Establish the father's max health before vanilla restores the saved health.
        setFather(nbt.getBoolean("OrcafisFather"));
        setSeaHorizon(MathHelper.clamp(nbt.getByte("SeaHorizon"), 0, 112));
        super.readCustomDataFromNbt(nbt);
        if (!nbt.getBoolean("OrcafisBossAttributes") && (nbt.contains("OrcafisEncounter") || nbt.contains("OrcafisPlayback"))) {
            migrateBossAttributes(nbt);
        } else if (nbt.getBoolean("OrcafisBossAttributes") && !nbt.getBoolean("OrcafisHealth300")) {
            restore300Health(nbt);
        }
        solo = Motion.fromName(nbt.getString("OrcafisAction"));
        nest = !isFather() && nbt.getBoolean("OrcafisNest") ? new OrcafisNest(this, nbt) : null;
        setNestState(nest == null ? 0 : OrcafisNest.GUARD);
        if (nest != null && !hasCustomName()) bossBar.setName(Text.translatable("entity.ssc_addon.orcafis.guardian"));
        encounter.load(nbt.getCompound("OrcafisEncounter"));
        encounter.loadAttackUses(nbt.getCompound("OrcafisAttackUses"));
        dataTracker.set(START, -1L);
        NbtCompound playback = nbt.getCompound("OrcafisPlayback");
        dataTracker.set(FAST_RECOVERY, playback.getBoolean("FastRecovery"));
        Motion saved = Motion.fromName(playback.getString("Motion"));
        rescueRise = saved == Motion.RISE && playback.getBoolean("RescueRise");
        guardStrike = saved != null && saved.attackSkill() != null && playback.getBoolean("GuardStrike");
        if (saved != null && playback.getInt("Duration") > 0) {
            pose = null;
            shoreAttack = playback.contains("ShoreAttack") ? OrcafisShoreAttack.load(playback.getCompound("ShoreAttack")) : null;
            if (saved == Motion.UNDERTOW) dataTracker.set(WATERLINE,(float)swimmingSurface());
            hunt = playback.contains("Hunt") ? OrcafisHuntingAttack.load(playback.getCompound("Hunt")) : null;
            int duration = playback.getInt("Duration");
            int elapsed = playback.getInt("Elapsed");
            if (saved == Motion.REST && duration == STUDY_REST_TICKS) duration = motionDuration(saved);
            if (saved == Motion.WATER_JET) {
                dataTracker.set(SURFACE_JET,playback.getBoolean("SurfaceJet"));
                if (duration == 60) duration = saved.ticks;
                if (shoreAttack != null) {
                    aimJet(shoreAttack.direction());
                    if (elapsed >= JET_END) relaxJet(shoreAttack.direction(),elapsed);
                }
            }
            if (saved == Motion.UNDERTOW && duration == 40) {
                elapsed = elapsed < 30 ? elapsed * UNDERTOW_DRAW_TICKS / 30 : elapsed + UNDERTOW_DRAW_TICKS - 30;
                duration = saved.ticks;
            }
            if (saved == Motion.ROCK_TOSS && duration == 32) {
                elapsed = elapsed < 16 ? elapsed*OrcafisRockEntity.RELEASE/16 : elapsed+OrcafisRockEntity.RELEASE-16;
                duration = saved.ticks;
            }
            if ((saved == Motion.ROLL_LEFT || saved == Motion.ROLL_RIGHT) && duration == 36) {
                if (elapsed >= 16) elapsed += 10;
                else if (elapsed > 10) elapsed = 10 + Math.round((elapsed-10)*16f/6);
                duration = saved.ticks;
            }
            if (saved == Motion.POUNCE && duration == 134) {
                elapsed = elapsed < 34 ? Math.round(elapsed * 66f / 34) : elapsed + 32;
                duration = Motion.POUNCE.ticks;
            }
            if (!getWorld().isClient && ((saved == Motion.TIDE && !saved.clip.equals(playback.getString("Motion")))
                    || (hunt == null && (saved == Motion.DASH || saved == Motion.RETURN || saved == Motion.BREACH || saved == Motion.SWEEP || saved == Motion.WAVE)))) {
                hunt = OrcafisHuntingAttack.lock(this, solo == null ? null : nearbyTarget(), saved);
                if (saved == Motion.TIDE) { elapsed = 0; duration = saved.ticks; }
                if (saved == Motion.BREACH) { elapsed = 0; duration = saved.ticks; }
            }
            if (saved == Motion.TIDE && hunt != null) dataTracker.set(WATERLINE, hunt.waterline());
            if (saved == Motion.POUNCE && hunt != null) dataTracker.set(SPLASH_POINTS, hunt.splashPoints());
            startY = playback.getDouble("StartY");
            targetY = playback.getDouble("TargetY");
            dataTracker.set(ACTION, saved.ordinal());
            dataTracker.set(DURATION, duration);
            dataTracker.set(START, getWorld().getTime() - MathHelper.clamp(elapsed, 0, duration));
            if (!nbt.contains("OrcafisAttackUses")) {
                long start = dataTracker.get(START);
                if (saved == Motion.RETURN) encounter.recordAttack(Motion.DASH,start-Motion.DASH.ticks);
                else encounter.recordAttack(saved,start);
            }
        }
        family.read(nbt);
        if (isDowned() && saved == Motion.LAY) {
            // Restoring the rescue sets LAY again. Keep a prone animal prone across reloads.
            int elapsed = MathHelper.clamp(playback.getInt("Elapsed"), 0, Motion.LAY.ticks);
            dataTracker.set(START, getWorld().getTime() - elapsed);
        }
    }

    private void migrateBossAttributes(NbtCompound nbt) {
        var armor = getAttributeInstance(EntityAttributes.GENERIC_ARMOR);
        if (armor.getBaseValue() == 0) armor.setBaseValue(ARMOR);
        var toughness = getAttributeInstance(EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
        if (toughness.getBaseValue() == 0) toughness.setBaseValue(ARMOR_TOUGHNESS);
    }

    private void restore300Health(NbtCompound nbt) {
        var health = getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health.getBaseValue() != PREVIOUS_MAX_HEALTH && health.getBaseValue() != MAX_HEALTH) return;
        health.setBaseValue(PREVIOUS_MAX_HEALTH);
        float oldMax = getMaxHealth();
        health.setBaseValue(MAX_HEALTH);
        if (nbt.contains("Health")) setHealth(nbt.getFloat("Health") * getMaxHealth() / oldMax);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(motionController(false), motionController(true));
    }

    private AnimationController<OrcafisEntity> motionController(boolean turnLayer) {
        return new AnimationController<OrcafisEntity>(this, turnLayer ? "water_turn" : "body", 0, state -> {
            if (isDowned()) return turnLayer ? PlayState.STOP : state.setAndContinue(Motion.RISE.animation);
            Motion motion = motion();
            if (motion == Motion.DASH || motion == Motion.RETURN || motion == Motion.WATER_LUNGE) {
                RawAnimation turn = motion == Motion.WATER_LUNGE ? Motion.DASH.animation : motion.animation;
                return state.setAndContinue(turnLayer ? turn : Motion.SWIM.animation);
            }
            return turnLayer ? PlayState.STOP : state.setAndContinue(surfaceJet() ? SURFACE_JET_ANIMATION : motion.animation);
        }) {
            @Override protected double adjustTick(double tick) {
                double local = super.adjustTick(tick);
                if (getAnimationState() != State.RUNNING) return local;
                double elapsed = motionTick((float)(tick - Math.floor(tick)));
                return animationTick(elapsed, turnLayer);
            }
        };
    }

    double animationTick(double elapsed, boolean turnLayer) {
        if (isDowned()) return Math.max(0, Motion.RISE.ticks - .01 - elapsed);
        // Lower the jaws and lift again without playing the gulp or running a combat bite.
        if (motion() == Motion.SWALLOW && nestState() == OrcafisNest.RETRIEVING)
            return Math.max(0, Math.min(elapsed, OrcafisEggRetrieval.LIFT_END - elapsed));
        return animationTick(motion(),elapsed,turnLayer,dataTracker.get(DURATION));
    }

    static double animationTick(Motion motion,double elapsed,boolean turnLayer,int duration) {
        if (turnLayer && motion == Motion.WATER_LUNGE)
            return elapsed <= 20 ? Math.min(13,elapsed*1.5) : Math.max(0,13*(26-elapsed)/6);
        if (turnLayer) return elapsed;
        return switch (motion) {
            case BURROW -> elapsed % 40;
            case BURROW_EXIT -> Math.max(0, Motion.BURROW_ENTER.ticks - .01 - elapsed);
            case WALK -> elapsed % 60;
            case DIVE, SURFACE -> Math.min(motion.ticks, elapsed * motion.ticks / duration);
            case DASH, RETURN -> (elapsed + (motion == Motion.RETURN ? Motion.DASH.ticks : 0))
                    * Motion.SWIM.ticks / (Motion.DASH.ticks + Motion.RETURN.ticks);
            case WATER_LUNGE -> elapsed * 1.8;
            default -> elapsed;
        };
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
