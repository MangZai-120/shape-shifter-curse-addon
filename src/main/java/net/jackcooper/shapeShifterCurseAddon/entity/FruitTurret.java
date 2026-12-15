package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.jackcooper.shapeShifterCurseAddon.client.model.BrainFruitPetals;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.GardenSound;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class FruitTurret extends MobEntity implements GeoEntity {
    public static final int GROW = 100, LIFE = 600;
    private static final int NUT_SAMPLE_TICKS = 6;
    private static final TrackedData<Integer> KIND = DataTracker.registerData(FruitTurret.class,TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Optional<UUID>> OWNER = DataTracker.registerData(FruitTurret.class,TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Long> PLANTED = DataTracker.registerData(FruitTurret.class,TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<Long> FIRING = DataTracker.registerData(FruitTurret.class,TrackedDataHandlerRegistry.LONG);
    private static final TrackedData<Float> AIM = DataTracker.registerData(FruitTurret.class,TrackedDataHandlerRegistry.FLOAT);
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private LivingEntity locked;
    private Vec3d nutSample;
    private boolean mature;
    private float oldAngle, angle;

    public FruitTurret(EntityType<? extends FruitTurret> type, World world) {
        super(type,world);
        setAiDisabled(true);
        setNoGravity(true);
        setPersistent();
        setSilent(true);
    }

    public FruitTurret(ServerWorld w, ServerPlayerEntity owner, PlantKind type, Vec3d feet) {
        this(SscAddon.FRUIT_TURRET,w);
        dataTracker.set(KIND,type.ordinal());
        dataTracker.set(OWNER,Optional.of(owner.getUuid()));
        dataTracker.set(PLANTED,w.getTime());
        dataTracker.set(AIM,owner.getYaw());
        setPosition(feet);
        setHealth(2);
        addCommandTag("ssc_owner:"+owner.getUuidAsString());
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH,2)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE,1).add(EntityAttributes.GENERIC_MOVEMENT_SPEED,0);
    }

    @Override protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(KIND,0);
        dataTracker.startTracking(OWNER,Optional.empty());
        dataTracker.startTracking(PLANTED,0L);
        dataTracker.startTracking(FIRING,-1L);
        dataTracker.startTracking(AIM,0f);
    }

    public PlantKind kind() { return PlantKind.of(dataTracker.get(KIND)); }
    public UUID ownerId() { return dataTracker.get(OWNER).orElse(null); }
    public long elapsed() { return getWorld().getTime()-dataTracker.get(PLANTED); }
    public float angle(float delta) { return MathHelper.lerpAngleDegrees(delta,oldAngle,angle); }
    public float height() { return switch (kind()) {
        case POD -> 1.25f;
        case DEW -> 1.35f;
        default -> 1.52f;
    }; }

    public boolean expired() {
        return isDead() || elapsed()>=GROW+LIFE+23 || isRemoved() && getRemovalReason()!=RemovalReason.UNLOADED_TO_CHUNK;
    }
    public void ensureLoaded(ServerWorld world) {
        if (getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK && FruitGarden.isPlotLoaded(world, getBlockPos())) {
            unsetRemoved();
            world.spawnEntity(this);
        }
    }

    public boolean friendly(Entity source) {
        if (source==this || source!=null && source.getUuid().equals(ownerId())) return true;
        return getWorld() instanceof ServerWorld w && w.getPlayerByUuid(ownerId()) instanceof ServerPlayerEntity p
                && source instanceof LivingEntity e && FruitGarden.listed(p,e);
    }

    public boolean canBeHuntedBy(MobEntity mob) {
        return canHit() && getWorld() instanceof ServerWorld world
                && world.getPlayerByUuid(ownerId()) instanceof ServerPlayerEntity player
                && FruitGarden.enemy(player, mob) && !Banishment.separated(mob, this);
    }

    @Override public boolean damage(DamageSource source, float amount) {
        if (!(getWorld() instanceof ServerWorld world) || !canHit()
                || !(amount > 0) || friendly(source.getAttacker())) return false;

        setHealth(getHealth() - amount);
        world.sendEntityDamage(this, source);
        AddonSoundRange.play(world, null, getX(), getBodyY(.5), getZ(), SoundEvents.ENTITY_PLAYER_HURT,
                SoundCategory.PLAYERS, .86f, 1f);
        if (isDead()) {
            // Zero health starts vanilla post-death ticks without issuing loot or kill credit.
            locked = null;
            dataTracker.set(FIRING, -1L);
            setPose(EntityPose.DYING);
        }
        return true;
    }

    @Override public boolean canHit() { return isAlive() && elapsed() < GROW + LIFE; }
    @Override protected void tickCramming() {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public boolean isCollidable() { return canHit(); }
    @Override public boolean canHaveStatusEffect(StatusEffectInstance effect) { return false; }
    @Override public boolean canBreatheInWater() { return true; }
    @Override public boolean canUsePortals() { return false; }
    @Override public boolean canImmediatelyDespawn(double distance) { return false; }
    @Override public void heal(float amount) {}
    @Override public void move(MovementType type,Vec3d step) {}
    @Override public void setVelocity(Vec3d velocity) { super.setVelocity(Vec3d.ZERO); }
    @Override public boolean shouldSave() { return false; }
    @Override public EntityDimensions getDimensions(EntityPose pose) {
        // Entity construction starts with the registered seedling size on both sides.
        return mature ? EntityDimensions.fixed(.88f, height()) : getType().getDimensions();
    }

    @Override public void tick() {
        super.tick();
        if (isDead()) {
            // The model reaches the ground about 13 ticks into the vanilla 20-tick fall.
            if (deathTime == 13 && getWorld() instanceof ServerWorld world) GardenSound.BREAK.play(world, getPos());
            return;
        }
        long t=elapsed();
        if (!mature && t>=GROW) {
            mature=true;
            calculateDimensions();
            if (!getWorld().isClient) {
                getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(10);
                setHealth(10);
                ((ServerWorld)getWorld()).spawnParticles(ParticleTypes.HAPPY_VILLAGER,getX(),getY()+.7,getZ(),8,.3,.35,.3,0);
            }
        }
        oldAngle=angle;
        angle=age<=1 ? dataTracker.get(AIM) : MathHelper.stepUnwrappedAngleTowards(angle,dataTracker.get(AIM),26);
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (t>=GROW+LIFE+22 || !(world.getPlayerByUuid(ownerId()) instanceof ServerPlayerEntity p)
                || !p.isAlive() || !FormUtils.isBatParasiticFruit(p) || !FruitGarden.support(world,getPos())) {
            discard();return;
        }
        if (t == 18) GardenSound.SPROUT.play(world, getPos());
        if (t == GROW) GardenSound.GROW.play(world, getPos().add(0, .85, 0));
        if (t == GROW + LIFE) GardenSound.WILT.play(world, getPos());
        if (t>=GROW+LIFE) return;
        if (!mature) return;
        var k=kind();
        long start=dataTracker.get(FIRING);
        if (start<0 || world.getTime()>=start+k.cycle) {
            if (start<0 && (age+getId())%4!=0 && t!=GROW) return;
            locked=find(p,k);
            nutSample = null;
            start=locked!=null ? world.getTime() : -1;
            dataTracker.set(FIRING,start);
        }
        if (start<0) return;
        int frame=(int)(world.getTime()-start);
        if (k==PlantKind.POD && frame==15) locked=find(p,k);
        if (locked!=null && locked.isAlive() && k!=PlantKind.DEW) {
            // Server players can have prevX/Z reset to their current position before the turret ticks.
            if (k == PlantKind.NUT && frame == k.release - NUT_SAMPLE_TICKS) nutSample = locked.getPos();
            Vec3d to=locked.getPos().subtract(getPos());
            dataTracker.set(AIM,(float)Math.toDegrees(Math.atan2(-to.x,to.z)));
        }
        if (frame==k.release || k==PlantKind.POD && frame==k.release+15) {
            if (locked==null || !valid(p,k,locked)) {
                locked=find(p,k);
                nutSample = null;
            }
            if (locked!=null) fire(world,p,k,frame);
        }
    }

    Vec3d nutLead(double flightTicks) {
        if (nutSample == null) return Vec3d.ZERO;
        Vec3d movement = locked.getPos().subtract(nutSample);
        // Do not extrapolate a teleport or dash across the entire flight.
        if (movement.horizontalLengthSquared() > NUT_SAMPLE_TICKS * NUT_SAMPLE_TICKS) return Vec3d.ZERO;
        double scale = flightTicks / NUT_SAMPLE_TICKS;
        return movement.multiply(scale, 0, scale);
    }

    private boolean valid(ServerPlayerEntity owner, PlantKind k, LivingEntity e) {
        if (!e.isAlive() || e.isSpectator() || e==this || e instanceof FruitTurret || e.getWorld()!=getWorld()
                || squaredDistanceTo(e)>k.range*k.range || DomainManager.blocksTargeting(owner,e)) return false;
        boolean eligible=k.healer() ? FruitGarden.listed(owner,e) && e.getHealth()<e.getMaxHealth() : FruitGarden.enemy(owner,e);
        return eligible && (k==PlantKind.NUT || FruitGarden.visible(owner.getServerWorld(),this,
                getPos().add(0,.86,0), e.getBoundingBox().getCenter()));
    }

    private List<LivingEntity> nearby(ServerPlayerEntity p,PlantKind k) {
        return getWorld().getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(k.range), e -> valid(p,k,e));
    }

    private LivingEntity find(ServerPlayerEntity p,PlantKind k) {
        List<LivingEntity> choices=nearby(p,k);
        if (choices.isEmpty()) return null;
        Comparator<LivingEntity> order=Comparator.comparingDouble(e -> squaredDistanceTo(e));
        if (k==PlantKind.NUT) order=order.reversed();
        if (k==PlantKind.HONEY) order=Comparator.<LivingEntity>comparingDouble(e -> e.getHealth()/e.getMaxHealth()).thenComparing(order);
        if (k==PlantKind.BERRY) {
            // Compare density at most once per candidate; bound the work in large mob farms.
            choices.sort(order);
            int best=0;
            LivingEntity target=choices.get(0);
            for (int i=0;i<Math.min(choices.size(),32);i++) {
                LivingEntity e=choices.get(i);
                int count=0;
                for (LivingEntity v:choices) if(e.squaredDistanceTo(v)<=9) count++;
                if(count>best){best=count;target=e;}
            }
            return target;
        }
        return choices.stream().min(order).orElse(null);
    }

    private void fire(ServerWorld world,ServerPlayerEntity owner,PlantKind k,int frame) {
        if (k==PlantKind.DEW) {
            for (var t:nearby(owner,k)) {
                float before = t.getHealth();
                t.heal(k.amount);
                if (t.getHealth() > before) {
                    world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, t.getX(), t.getBodyY(.7), t.getZ(), 5, .25, .22, .25, 0);
                }
            }
            world.sendEntityStatus(this,(byte)103);
        } else if (!world.spawnEntity(FruitShot.launch(world,owner,this,locked,k,frame))) return;
        float pitch = k == PlantKind.POD && frame > k.release ? 1.14f : 1;
        k.releaseSound.play(world, getPos().add(0, 1, 0), pitch);
    }

    @Override public void handleStatus(byte status) {
        if (status==(byte)103) getWorld().addParticle(SscAddon.DEW_PULSE, true, getX(), getY(), getZ(), 0, 0, 0);
        else super.handleStatus(status);
    }

    // A dying seedling must not bloom, and a dying adult must not switch to the timed wilt clip.
    private long animationAge() {
        if (!isDead()) return elapsed();
        return mature ? GROW : Math.max(0, Math.min(GROW - 1, elapsed() - deathTime));
    }

    private final RawAnimation[] clips=new RawAnimation[5];
    private RawAnimation clip() {
        long t=animationAge();
        int phase=t<GROW?0:t>=GROW+LIFE?4:dataTracker.get(FIRING)>=0?3:(t-GROW)%160>=128?2:1;
        String name=switch(phase){case 0->"grow";case 1->"idle";case 2->"aim";case 3->"fire";default->"wilt";};
        if(clips[phase]==null) {
            var raw=RawAnimation.begin();
            String path="animation."+kind().key+"."+name;
            clips[phase]=phase==0 || phase==4 ? raw.thenPlayAndHold(path) : raw.thenLoop(path);
        }
        return clips[phase];
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new BrainFruitPetals<>(this, "plant", this::clip) {
            @Override protected double adjustTick(double time) {
                if (shouldResetTick || getAnimationState()==State.TRANSITIONING) return super.adjustTick(time);
                double dt=time-Math.floor(time);
                long t=animationAge();
                if (t<GROW) return Math.max(0,t+dt);
                if (t>=GROW+LIFE) return Math.min(21.99,t-GROW-LIFE+dt);
                long start=dataTracker.get(FIRING);
                if (start>=0) return Math.max(0,getWorld().getTime()-start+dt)%kind().cycle;
                return super.adjustTick(time);
            }
        });
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
