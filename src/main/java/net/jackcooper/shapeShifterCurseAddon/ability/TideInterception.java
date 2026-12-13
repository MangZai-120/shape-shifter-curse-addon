package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.ability.TideSkills.Guard;
import net.jackcooper.shapeShifterCurseAddon.compat.MoistureWaterRecovery;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.PersistentProjectileGroundAccessor;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

public final class TideInterception {
    private TideInterception() {}

    private record Cover(Guard guard, TideShield surface) {}
    private static final Map<DamageSource, Vec3d> EXPLOSIONS = new IdentityHashMap<>();
    private static final Map<Object, List<Cover>> PAID = new IdentityHashMap<>();

    public static boolean hasShields() { return !TideSkills.SHIELDS.isEmpty(); }

    public static void explosion(DamageSource source, Vec3d center) {
        EXPLOSIONS.put(source, center);
    }

    static void reset() {
        PAID.clear();
        EXPLOSIONS.clear();
    }

    static void clearPulses() {
        EXPLOSIONS.clear();
        if (!PAID.isEmpty()) PAID.keySet().removeIf(key -> !(key instanceof UUID));
    }

    public static void finishExplosion(UUID sequence) {
        PAID.remove(sequence);
    }

    private static boolean friendly(Guard guard, Entity attacker) {
        return attacker == guard.owner || attacker instanceof LivingEntity living
                && WhitelistUtils.isProtected(guard.owner, living);
    }

    private static boolean pay(Guard shield, Vec3d hit) {
        var player = shield.owner;
        if (!MoistureWaterRecovery.consume(player, shield.blockCost)) {
            TideSkills.lower(player);
            return false;
        }
        shield.world.spawnParticles(ParticleTypes.SPLASH, hit.x, hit.y, hit.z, 22, .14, .16, .14, .16);
        shield.world.spawnParticles(ParticleTypes.BUBBLE_POP, hit.x, hit.y, hit.z, 12, .24, .19, .24, .08);
        AddonSoundRange.play(shield.world, null, hit.x, hit.y, hit.z, SoundEvents.ENTITY_AXOLOTL_SPLASH,
                SoundCategory.PLAYERS, .78f, 1.15f);
        if (player.getAir() < shield.blockCost) TideSkills.lower(player);
        return true;
    }

    public static boolean intercept(ServerWorld world, ProjectileEntity shot) {
        if (!hasShields()) return false;
        Vec3d step = BoughProjectileParry.barrierStep(shot);
        if (step.lengthSquared() < 1e-9) return false;
        Vec3d start = shot.getPos();
        double range = step.length() + 4;
        Guard first = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Guard guard : TideSkills.SHIELDS.values()) {
            if (guard.world != world || guard.owner.squaredDistanceTo(start) > range*range) continue;
            double t = guard.surface().crossing(start, step);
            if (t < 0 || t >= nearest || !guard.valid() || friendly(guard, shot.getOwner())) continue;
            first = guard;
            nearest = t;
        }
        if (first == null) return false;
        Vec3d hit = start.add(step.multiply(nearest));
        if (!BoughProjectileParry.clearFlight(world, shot, hit) || !pay(first, hit)) return false;
        shot.setPosition(hit.subtract(step.normalize().multiply(.08)));
        if (shot instanceof TridentEntity trident) {
            var item = ((PersistentProjectileGroundAccessor)trident).ssca$asItemStack();
            if (EnchantmentHelper.getLevel(Enchantments.LOYALTY, item) > 0
                    && trident.getOwner() != null && trident.getOwner().isAlive()) {
                trident.setVelocity(Vec3d.ZERO);
                trident.setNoClip(true);
                trident.velocityModified = true;
                return true;
            }
            if (trident.pickupType == PersistentProjectileEntity.PickupPermission.ALLOWED) {
                trident.dropStack(item);
            }
        }
        shot.discard();
        return true;
    }

    private static boolean protectedBy(Guard guard, LivingEntity victim) {
        return guard.world == victim.getWorld() && WhitelistUtils.isBuffTarget(guard.owner, victim);
    }

    public static float guard(LivingEntity victim, DamageSource source, float amount) {
        if (!hasShields() && PAID.isEmpty()) return amount;
        Vec3d from = EXPLOSIONS.get(source);
        Object pulse = source;
        if (source instanceof ImpactDamageSource impact && impact.center() != null) {
            from = impact.center();
            pulse = impact.pulse();
        } else if (from == null && source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            from = source.getPosition();
        }
        boolean area = from != null;
        if (!area) {
            if (!FrostArmorManager.isMeleeHit(source) || !(source.getAttacker() instanceof LivingEntity attacker)) return amount;
            from = attacker.getEyePos();
        }
        Vec3d step = victim.getBoundingBox().getCenter().subtract(from);
        // 同一波用同一盾面逐人判定。最后一次格挡即使耗尽湿润度，也保护这波的其余队友。
        if (area) {
            List<Cover> covers = PAID.get(pulse);
            if (covers != null) {
                for (Cover cover : covers) {
                    if (protectedBy(cover.guard, victim) && cover.surface.crossing(from, step) >= 0) return reduced(amount);
                }
            }
        }
        Guard first = null;
        TideShield surface = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Guard guard : TideSkills.SHIELDS.values()) {
            if (guard.world != victim.getWorld()) continue;
            TideShield candidate = guard.surface();
            double t = candidate.crossing(from, step);
            if (t < 0 || t >= nearest || !guard.valid() || friendly(guard, source.getAttacker())
                    || !protectedBy(guard, victim)) continue;
            first = guard;
            nearest = t;
            surface = candidate;
        }
        if (first == null || !pay(first, from.add(step.multiply(nearest)))) return amount;
        if (!area) return 0;
        PAID.computeIfAbsent(pulse, key -> new ArrayList<>()).add(new Cover(first, surface));
        return reduced(amount);
    }

    private static float reduced(float amount) {
        return (float)(amount * (1 - TideSkills.GUARD.d("area_reduction", .8)));
    }
}
