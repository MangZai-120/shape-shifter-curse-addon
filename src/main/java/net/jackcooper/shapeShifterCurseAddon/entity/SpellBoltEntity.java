package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.jackcooper.shapeShifterCurseAddon.spell.SpiderSpellLink;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** 先将本刻的飞行线段裁到墙面，再按距离处理沿途的全部碰撞。 */
abstract class SpellBoltEntity extends ProjectileEntity {
    private float damage;
    private double remaining;
    private int life;
    private int exp;
    private UUID refundCastId;

    protected SpellBoltEntity(EntityType<? extends SpellBoltEntity> type, World world) {
        super(type, world);
    }

    protected final void launch(ServerPlayerEntity caster, float damage, double speed, double range,
                                int exp, UUID refundCastId) {
        setOwner(caster);
        setPosition(caster.getEyePos().add(0, -.1, 0));
        setVelocity(caster.getRotationVec(1).normalize().multiply(speed));
        this.damage = damage;
        this.exp = exp;
        this.refundCastId = refundCastId;
        remaining = range * FormSpellStyle.projectileRangeMultiplier(caster);
        life = 80 + (int)Math.ceil(2 * remaining / speed);
    }

    @Override
    public final void tick() {
        super.tick();
        if (isRemoved()) return;
        if (getWorld().isClient) {
            setPosition(getPos().add(getVelocity()));
            trail();
            return;
        }
        if (life-- <= 0 || !(getOwner() instanceof ServerPlayerEntity caster)
                || !caster.isAlive() || caster.isSpectator() || caster.getWorld() != getWorld()
                || DomainManager.blocksTargeting(caster, this)) {
            discard();
            return;
        }
        fly(caster);
    }

    protected abstract void trail();

    protected void fly(ServerPlayerEntity caster) {
        Vec3d motion = getVelocity();
        double distance = Math.min(motion.length(), remaining);
        if (distance <= 0) {
            discard();
            return;
        }
        boolean blocked = sweep(caster, motion.normalize().multiply(distance), true);
        remaining -= distance;
        if (!isRemoved() && (blocked || remaining <= 1e-6)) reachEnd(caster);
    }

    protected void reachEnd(ServerPlayerEntity caster) {
        discard();
    }

    protected boolean accepts(ServerPlayerEntity caster, LivingEntity target) {
        return FormSpellStyle.legalTarget(caster, target);
    }

    protected final boolean sweep(ServerPlayerEntity caster, Vec3d motion, boolean attacking) {
        Vec3d start = getPos();
        BlockHitResult wall = getWorld().raycast(new RaycastContext(start, start.add(motion),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        Vec3d end = wall.getPos();
        if (DomainManager.blocksPath(getWorld(), start, end, getWidth() * .5)) {
            discard();
            return true;
        }
        double radius = getWidth() * .5;
        List<EntityHitResult> hits = new ArrayList<>();
        for (Entity target : getWorld().getOtherEntities(this, new Box(start, end).expand(radius),
                e -> e instanceof FrostWallPillarEntity || e instanceof LivingEntity living && accepts(caster, living))) {
            if (!super.canHit(target)) continue;
            // Box.raycast 不计起点和终点，给柱面留极小容差，防止整格速度跨过恰好对齐的墙。
            Box box = target.getBoundingBox().expand(target instanceof FrostWallPillarEntity ? 1e-6 : radius);
            Vec3d contact = box.contains(start) ? start : box.raycast(start, end).orElse(null);
            if (contact != null) hits.add(new EntityHitResult(target, contact));
        }
        hits.sort(Comparator.comparingDouble(hit -> start.squaredDistanceTo(hit.getPos())));
        for (EntityHitResult hit : hits) {
            Entity target = hit.getEntity();
            if (!target.isAlive()) continue;
            if (target instanceof FrostWallPillarEntity pillar) {
                stopBefore(start, hit.getPos());
                if (attacking && !isRemoved()) pillar.hitBySpell(this, damage);
                return true;
            }
            onCollision(hit);
            if (isRemoved()) return true;
        }
        if (wall.getType() == HitResult.Type.BLOCK) {
            stopBefore(start, end);
            if (attacking && !isRemoved()) onCollision(wall);
            return true;
        }
        setPosition(end);
        return false;
    }

    private void stopBefore(Vec3d start, Vec3d contact) {
        // 给折返留出间隙，避免下一刻从同一墙面内部起步。
        Vec3d delta = contact.subtract(start);
        setPosition(start.add(delta.normalize().multiply(Math.max(0, delta.length() - .01))));
    }

    protected final boolean hit(LivingEntity target, FormationElement element) {
        if (SpellHitHelper.projectileHit(this, target, damage, element, refundCastId, exp)
                != SpellHitHelper.HitResult.HIT) return false;
        exp = 0;
        SpiderSpellLink.directHit(this, target);
        return true;
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound tag) {
        super.writeCustomDataToNbt(tag);
        tag.putFloat("Damage", damage);
        tag.putDouble("Remaining", remaining);
        tag.putInt("Life", life);
        tag.putInt("ExpBountyTen", exp);
        if (refundCastId != null) tag.putUuid("RefundCastId", refundCastId);
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound tag) {
        super.readCustomDataFromNbt(tag);
        damage = tag.getFloat("Damage");
        remaining = tag.getDouble("Remaining");
        life = tag.getInt("Life");
        if (!Float.isFinite(damage) || damage < 0 || !Double.isFinite(remaining) || remaining < 0) life = 0;
        exp = Math.max(0, tag.getInt("ExpBountyTen"));
        refundCastId = tag.containsUuid("RefundCastId") ? tag.getUuid("RefundCastId") : null;
    }
}
