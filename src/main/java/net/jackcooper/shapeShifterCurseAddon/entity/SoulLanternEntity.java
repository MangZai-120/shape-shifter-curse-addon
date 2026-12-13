package net.jackcooper.shapeShifterCurseAddon.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlocks;
import net.jackcooper.shapeShifterCurseAddon.block.SoulLanternLightBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.jackcooper.shapeShifterCurseAddon.ability.SoulLanternTaunt;
import net.jackcooper.shapeShifterCurseAddon.ability.FamiliarMemorySkills;
import net.jackcooper.shapeShifterCurseAddon.spell.banishment.Banishment;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class SoulLanternEntity extends PathAwareEntity implements GeoEntity {
    private static final int RANGE = 12;
    public static final int LIFETIME = 300;
    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("animation.soul_lantern.hover");
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Set<MobEntity> followers = new HashSet<>();
    private UUID caster;
    private long expiresAt = -1;
    private boolean announceKindle = true;
    private int ticksUntilAmbientFlame = random.nextBetween(40, 80);
    private BlockPos lightPos;

    public long expiresAt() { return expiresAt; }
    public boolean lights(BlockPos pos) { return isAlive() && pos.equals(lightPos); }

    private void releaseLight(ServerWorld world) {
        BlockPos old = lightPos;
        lightPos = null;
        if (old != null && world.isChunkLoaded(old)) RegAddonBlocks.SOUL_LANTERN_LIGHT.releaseIfUnused(world, old);
    }

    private void updateLight(ServerWorld world) {
        BlockPos center = BlockPos.ofFloored(getBoundingBox().getCenter());
        SoulLanternLightBlock light = RegAddonBlocks.SOUL_LANTERN_LIGHT;
        BlockPos next = center;
        if (!light.canLight(world.getBlockState(center))) {
            next = null;
            for (Direction dir : Direction.values()) {
                BlockPos adjacent = center.offset(dir);
                if (world.isChunkLoaded(adjacent) && light.canLight(world.getBlockState(adjacent))) { next = adjacent; break; }
            }
        }
        if (lightPos != null && !lightPos.equals(next)) releaseLight(world);
        lightPos = next;
        if (next != null) light.light(world, next);
    }


    public SoulLanternEntity(EntityType<? extends SoulLanternEntity> type, World world) {
        super(type, world);
        setNoGravity(true);
        setAiDisabled(true);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 1)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0);
    }

    public void place(ServerPlayerEntity player, Vec3d floor) {
        caster = player.getUuid();
        setPosition(floor.add(0, 0.38, 0));
        expiresAt = getWorld().getTime() + LIFETIME;
    }

    public double distanceToHeartSquared(MobEntity mob) {
        return getBoundingBox().getCenter().squaredDistanceTo(mob.getBoundingBox().getCenter());
    }

    public boolean canLure(MobEntity mob) {
        if (!(getWorld() instanceof ServerWorld world) || isRemoved() || !mob.isAlive() || mob.getWorld() != world
                || distanceToHeartSquared(mob) > RANGE * RANGE || !SoulLanternTaunt.isCombatMob(mob)
                || mob.getUuid().equals(caster) || Banishment.separated(this, mob)) return false;
        if (caster != null && world.getPlayerByUuid(caster) instanceof ServerPlayerEntity owner)
            return !owner.isTeammate(mob) && !WhitelistUtils.isProtected(owner, mob);
        return !WhitelistUtils.isProtected(caster, world, mob);
    }

    @Override public void tick() {
        super.tick();
        if (!(getWorld() instanceof ServerWorld world)) {
            if (age % 4 == 0) {
                double bob = 0.04 * Math.sin(age * Math.PI / 30);
                getWorld().addParticle(ParticleTypes.SOUL_FIRE_FLAME, true, getX(), getY() + 0.42 + bob, getZ(), 0, 0.006, 0);
            }
            return;
        }
        long now = world.getTime();
        if (expiresAt < 0) expiresAt = now + LIFETIME;
        if (now >= expiresAt) {
            Vec3d heart = getBoundingBox().getCenter();
            world.spawnParticles(ParticleTypes.SOUL, heart.x, heart.y, heart.z, 6, 0.12, 0.16, 0.12, 0.025);
            discard();
            return;
        }
        if (announceKindle) {
            announceKindle = false;
            world.spawnParticles(ParticleTypes.SOUL, getX(), getY() - 0.15, getZ(), 7, 0.23, 0.05, 0.23, 0.035);
            playCue(RegAddonSounds.SOUL_LANTERN_KINDLE, 0.8F);
        }
        if (--ticksUntilAmbientFlame == 0) {
            spawnAmbientFlame(world);
            ticksUntilAmbientFlame = random.nextBetween(40, 80);
        }
        updateLight(world);
        followers.removeIf(mob -> {
            if (SoulLanternTaunt.current(mob) != this) return true;
            if (canLure(mob)) return false;
            SoulLanternTaunt.release(mob, this);
            return true;
        });
        for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, getBoundingBox().expand(RANGE), this::canLure)) {
            if (SoulLanternTaunt.claim(mob, this)) followers.add(mob);
        }
    }

    private void spawnAmbientFlame(ServerWorld world) {
        Vec3d center = getBoundingBox().getCenter();
        for (int attempt = 0; attempt < 6; attempt++) {
            double dx = random.nextTriangular(0, RANGE);
            double dy = random.nextTriangular(0, RANGE);
            double dz = random.nextTriangular(0, RANGE);
            if (dx * dx + dy * dy + dz * dz > RANGE * RANGE) continue;
            Vec3d point = center.add(dx, dy, dz);
            BlockPos pos = BlockPos.ofFloored(point);
            if (world.isOutOfHeightLimit(pos) || !world.isChunkLoaded(pos)) continue;
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) continue;
            // A zero count sends one particle with the specified velocity.
            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 0, 0, 0.015, 0, 1);
            return;
        }
    }

    @Override public void remove(RemovalReason reason) {
        if (getWorld() instanceof ServerWorld world) {
            if (!isRemoved() && reason.shouldDestroy() && caster != null) {
                FamiliarMemorySkills.lampRemoved(world, caster, getUuid());
            }
            if (!isRemoved() && !announceKindle && reason.shouldDestroy()) playCue(RegAddonSounds.SOUL_LANTERN_FADE, 0.72F);
            if (reason != RemovalReason.UNLOADED_TO_CHUNK) releaseLight(world);
            for (MobEntity mob : followers) SoulLanternTaunt.release(mob, this);
            followers.clear();
        }
        super.remove(reason);
    }

    @Override public boolean damage(DamageSource source, float amount) {
        if (!getWorld().isClient && source.isOf(DamageTypes.GENERIC_KILL)) { kill(); return true; }
        return false;
    }
    @Override public void kill() { remove(RemovalReason.KILLED); }
    private void playCue(SoundEvent cue, float volume) {
        if (isSilent()) return;
        AddonSoundRange.play(getWorld(), null, getX(), getY() + getHeight() * 0.5, getZ(),
                cue, SoundCategory.PLAYERS, volume, 1.0F);
    }

    @Override public boolean canHaveStatusEffect(StatusEffectInstance effect) { return effect.getEffectType() == SscAddon.PURIFIED; }
    @Override public boolean canBreatheInWater() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluids() { return false; }
    @Override public boolean canUsePortals() { return false; }
    @Override public void move(MovementType type, Vec3d delta) {}
    @Override public void setVelocity(Vec3d velocity) { super.setVelocity(Vec3d.ZERO); }

    @Override public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (caster != null) nbt.putUuid("Caster", caster);
        if (expiresAt >= 0) nbt.putLong("ExpiresAt", expiresAt);
    }
    @Override public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        caster = nbt.containsUuid("Caster") ? nbt.getUuid("Caster") : null;
        expiresAt = nbt.contains("ExpiresAt") ? nbt.getLong("ExpiresAt") : -1;
        announceKindle = expiresAt < 0;
        setNoGravity(true);
        setAiDisabled(true);
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "hover", 0, state -> state.setAndContinue(HOVER)));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return animations; }
}
