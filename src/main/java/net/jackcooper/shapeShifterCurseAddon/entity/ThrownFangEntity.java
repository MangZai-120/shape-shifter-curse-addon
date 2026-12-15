package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.item.VenomGlandItem;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SalticidaeDamage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class ThrownFangEntity extends ThrownEntity {
    private static final float DAMAGE = 5;
    private static final int POISON_TICKS = 100;

    public ThrownFangEntity(EntityType<? extends ThrownFangEntity> type, World world) {
        super(type, world);
    }

    public ThrownFangEntity(ServerPlayerEntity player, int degrees) {
        super(SscAddon.THROWN_FANG, player, player.getServerWorld());
        // 沿视野的水平轴展开。只改 yaw 会让竖直俯视时的五枚牙重合。
        Vec3d right = Vec3d.fromPolar(0, player.getYaw() + 90);
        double angle = Math.toRadians(degrees);
        Vec3d direction = player.getRotationVec(1).multiply(Math.cos(angle)).add(right.multiply(Math.sin(angle)));
        // 跳蛛站立投掷高度约 0.815 格，按原版每刻 0.99 阻力、0.03 重力，平视落点约 8 格。
        setVelocity(direction.multiply(.72).add(0, .092, 0));
    }

    @Override protected void initDataTracker() {}
    @Override public boolean shouldSave() { return false; }
    @Override public boolean canUsePortals() { return false; }

    @Override public void tick() {
        if (!getWorld().isClient && (!(getOwner() instanceof ServerPlayerEntity owner)
                || owner.getWorld() != getWorld() || owner.isRemoved() || !owner.isAlive() || owner.isSpectator()
                || !FormUtils.isForm(owner, FormIdentifiers.SPIDER_SALTICIDAE) || age >= 260)) {
            discard();
            return;
        }
        super.tick();
    }

    @Override protected boolean canHit(Entity entity) {
        if (!super.canHit(entity)) return false;
        return entity instanceof FrostWallPillarEntity || entity instanceof LivingEntity target
                && getOwner() instanceof ServerPlayerEntity player && AbilityUseGuard.enemy(player, target);
    }

    @Override protected void onCollision(HitResult hit) {
        if (!(getWorld() instanceof ServerWorld world)) return;
        super.onCollision(hit);
        if (isRemoved()) return;
        Vec3d point = hit.getPos();
        world.spawnParticles(ParticleTypes.ITEM_SLIME, point.x, point.y, point.z, 4, .06, .06, .06, .025);
        discard();
    }

    @Override protected void onEntityHit(EntityHitResult hit) {
        if (hit.getEntity() instanceof FrostWallPillarEntity pillar) {
            pillar.hitBySpell(this, DAMAGE);
            return;
        }
        // 每枚牙遵守原版受击间隔，伤害被挡下的命中也不续毒。
        if (!(hit.getEntity() instanceof LivingEntity target) || !(getOwner() instanceof ServerPlayerEntity player)
                || !target.damage(SalticidaeDamage.fang(this, player), DAMAGE)) return;
        boolean gland = VenomGlandItem.isWearingBy(player);
        int ticks = gland ? Math.round(POISON_TICKS * VenomGlandItem.DURATION_SCALE) : POISON_TICKS;
        target.addStatusEffect(BoughEffectLayers.fromAbility(
                new StatusEffectInstance(StatusEffects.POISON, ticks, gland ? 1 : 0)), player);
    }
}
