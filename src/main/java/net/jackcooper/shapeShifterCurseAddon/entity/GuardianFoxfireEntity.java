package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.KillEmpowerManager;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellDamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class GuardianFoxfireEntity extends ProjectileEntity {
    private static final TrackedData<Integer> OWNER = DataTracker.registerData(GuardianFoxfireEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> SLOT = DataTracker.registerData(GuardianFoxfireEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> TARGET = DataTracker.registerData(GuardianFoxfireEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private int flightTicks;
    private boolean empowered;

    public GuardianFoxfireEntity(EntityType<? extends GuardianFoxfireEntity> type, World world) { super(type, world); }
    @Override protected void initDataTracker() {
        dataTracker.startTracking(OWNER, 0);
        dataTracker.startTracking(SLOT, 0);
        dataTracker.startTracking(TARGET, 0);
    }

    public void orbit(ServerPlayerEntity player, int slot) {
        setOwner(player);
        dataTracker.set(OWNER, player.getId());
        dataTracker.set(SLOT, slot);
        setPosition(orbitPoint(player, slot));
    }

    private Vec3d orbitPoint(Entity owner, int slot) {
        double angle = (getWorld().getTime() % 60 + slot * 20) * Math.PI / 30;
        return owner.getPos().add(0.88 * Math.cos(angle), owner.getHeight() * 0.76 + 0.12 * Math.sin(angle * 2),
                0.88 * Math.sin(angle));
    }

    public static boolean canLockOn(LivingEntity target) {
        return !(target instanceof SoulLanternEntity) && !(target instanceof PlayerEntity player && player.isCreative());
    }

    public void redirect(LivingEntity target) {
        dataTracker.set(OWNER, getOwner().getId());
        dataTracker.set(TARGET, target.getId());
    }

    public void launch(LivingEntity target, boolean freeCast) {
        empowered = freeCast;
        Vec3d aim = target.getBoundingBox().getCenter().subtract(getPos()).normalize();
        Vec3d outward = getPos().subtract(getOwner().getPos()).multiply(1, 0, 1).normalize();
        setVelocity(aim.add(outward.multiply(0.45)).add(0,0.22,0).normalize().multiply(0.18));
        velocityDirty = true;
        dataTracker.set(TARGET, target.getId());
        dataTracker.set(SLOT, -1);
    }

    @Override public void tick() {
        super.tick();
        int slot = dataTracker.get(SLOT);
        if (slot >= 0) {
            Entity owner = getWorld().getEntityById(dataTracker.get(OWNER));
            if (!getWorld().isClient && (!(owner instanceof ServerPlayerEntity player) || !player.isAlive()
                    || !FormSkills.FLAMES.get(player).owns(slot, this))) { discard(); return; }
            if (owner != null) setPosition(orbitPoint(owner, slot));
            return;
        }
        Entity locked = getWorld().getEntityById(dataTracker.get(TARGET));
        if (!(locked instanceof LivingEntity target) || !target.isAlive() || ++flightTicks > 80) {
            if (!getWorld().isClient) discard();
            return;
        }
        if (!getWorld().isClient && (!(getOwner() instanceof ServerPlayerEntity player)
                || !canLockOn(target) || !FormSpellStyle.legalTarget(player, target))) {
            discard();
            return;
        }
        Vec3d delta = target.getBoundingBox().getCenter().subtract(getPos());
        Vec3d velocity = LunarSpiritBoltEntity.steer(getVelocity(), delta.normalize(), 0.25,
                Math.min(1.05, getVelocity().length() + 0.065));
        setVelocity(velocity);
        if (getWorld() instanceof ServerWorld world) {
            HitResult hit = ProjectileUtil.getCollision(this,
                    e -> e == target || e instanceof FrostWallPillarEntity && super.canHit(e));
            if (hit.getType() != HitResult.Type.MISS) {
                if (hit instanceof EntityHitResult contact && contact.getEntity() instanceof FrostWallPillarEntity pillar) {
                    pillar.hitBySpell(this, 4F);
                } else if (hit instanceof EntityHitResult && getOwner() instanceof ServerPlayerEntity caster) {
                    // A three-shot volley can arrive inside the ten-tick vanilla hurt window.
                    int hurtWindow = target.timeUntilRegen;
                    try {
                        target.timeUntilRegen = 0;
                        KillEmpowerManager.damage(target, SpellDamageSource.of(getDamageSources(), this, caster), 4F, !empowered);
                    } finally { target.timeUntilRegen = hurtWindow; }
                }
                Vec3d point = hit.getPos();
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,point.x,point.y,point.z,6,.10,.10,.10,.02);
                discard();
                return;
            }
        } else {
            getWorld().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 0, 0, 0);
        }
        setPosition(getPos().add(velocity));
    }

    @Override public boolean shouldSave() { return false; }
}
