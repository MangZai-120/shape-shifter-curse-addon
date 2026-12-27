package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.entity.decoration.ArmorStandEntity;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisFamily;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class OrcafisBabyCombat {
    private static final double BITE_REACH = 3.25;
    private OrcafisBabyCombat() {}

    public static float waveGuard(PlayerEntity player, DamageSource source, float amount) {
        if (!OrcafisBabySkills.armored(player) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.isIn(DamageTypeTags.BYPASSES_RESISTANCE)) return amount;
        if (OrcafisBabySkills.landRushing(player) && inFront(player, source)) {
            amount = Math.max(0, amount - 12);
        }
        return amount * .65f;
    }

    private static boolean inFront(PlayerEntity player, DamageSource source) {
        Vec3d from = source.getPosition();
        // Use the incoming trajectory even if a fast arrow has already crossed the body.
        if (source.getSource() instanceof ProjectileEntity shot && shot.getVelocity().horizontalLengthSquared() > 1e-8) {
            from = shot.getVelocity().negate();
        } else {
            if (from == null && source.getAttacker() != null) from = source.getAttacker().getPos();
            if (from == null) return false;
            from = from.subtract(player.getPos());
        }
        if (from.horizontalLengthSquared() < 1e-8) return false;
        double yaw = Math.toRadians(player.bodyYaw);
        return from.z * Math.cos(yaw) - from.x * Math.sin(yaw) >= -1e-7;
    }

    static boolean enemy(ServerPlayerEntity p, LivingEntity e) {
        return e.getWorld() == p.getWorld() && e.isAttackable() && e.canHit() && !e.isRemoved()
                && !p.isConnectedThroughVehicle(e) && AbilityUseGuard.enemy(p,e) && !NightmareDreamManager.isBlocked(p,e);
    }

    static boolean inBiteRange(PlayerEntity p, LivingEntity target) {
        Vec3d eye = p.getEyePos();
        Box box = target.getBoundingBox();
        Vec3d delta = box.getCenter().subtract(eye);
        return box.squaredMagnitude(eye) <= BITE_REACH * BITE_REACH
                && delta.dotProduct(p.getRotationVector()) >= .45 * delta.length();
    }

    static boolean bite(ServerPlayerEntity p, LivingEntity target) {
        AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_FOX_BITE, .86f, .65f);
        if (target == null || !p.getMainHandStack().isEmpty() || !enemy(p,target)
                || !LineOfSightUtils.hasLineOfSight(p.getWorld(),p,target)) return false;
        Vec3d point = target.getBoundingBox().getCenter();
        if (!inBiteRange(p, target)) {
            if (!(target instanceof PlayerEntity other) || !OrcafisBabyTargets.active(other)) return false;
            Vec3d eye = p.getEyePos();
            point = OrcafisBabyTargets.intersect(other, eye, eye.add(p.getRotationVector().multiply(BITE_REACH)),
                    0, BITE_REACH * BITE_REACH);
            if (point == null) return false;
        }
        boolean strong = EvolutionTalents.isActive(p, "orca_bite");
        float before = target.getHealth() + target.getAbsorptionAmount();
        float damage = strong ? 7 : 4;
        if (!(target instanceof PlayerEntity) && target.isTouchingWater() && p.hasStatusEffect(OrcafisFamily.HUNT)) damage += 2;
        if (!target.damage(p.getDamageSources().playerAttack(p), damage)) return false;
        p.getServerWorld().spawnParticles(ParticleTypes.CRIT, point.x, point.y, point.z, 8, .2, .17, .2, .05);
        p.addExhaustion(.1f);
        return target.getHealth() + target.getAbsorptionAmount() < before;
    }

    public record JetHit(Vec3d point, LivingEntity target) {}

    /** The visual stream and the three damage pulses each stop at the nearest visible hit. */
    public static JetHit traceJet(PlayerEntity p) {
        var world = p.getWorld();
        Vec3d start = p.getEyePos();
        Vec3d end = world.raycast(new RaycastContext(start, start.add(p.getRotationVector().multiply(18)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p)).getPos();
        LivingEntity victim = null;
        Vec3d stop = end;
        double nearest = Double.POSITIVE_INFINITY;
        Box search = new Box(start, end).expand(.25);
        for (var e : world.getEntitiesByClass(LivingEntity.class, search, e -> e != p)) {
            Box box = e.getBoundingBox().expand(.24);
            Vec3d hit = box.contains(start) ? start : box.raycast(start, end).orElse(null);
            if (hit == null || start.squaredDistanceTo(hit) >= nearest) continue;
            if (p instanceof ServerPlayerEntity server) {
                if (!enemy(server, e)) continue;
            } else if (e instanceof ArmorStandEntity || NightmareSpookManager.isIllusion(e)
                    || !e.isAlive() || !e.canHit() || !e.isAttackable() || e.isSpectator()
                    || e instanceof PlayerEntity other && other.isCreative() || p.isConnectedThroughVehicle(e)) continue;
            if (!LineOfSightUtils.hasLineOfSight(world, p, e)) continue;
            nearest = start.squaredDistanceTo(hit);
            victim = e;
            stop = hit;
        }
        EntityHitResult part = OrcafisBabyTargets.trace(p, start, end, search,
                e -> e instanceof PlayerEntity other && other.canHit()
                        && (!(p instanceof ServerPlayerEntity server) || enemy(server, other))
                        && LineOfSightUtils.hasLineOfSight(world, p, other), nearest, .24f, null);
        return part == null ? new JetHit(stop, victim) : new JetHit(part.getPos(), (PlayerEntity) part.getEntity());
    }

    static Vec3d jet(ServerPlayerEntity p) {
        JetHit impact = traceJet(p);
        LivingEntity victim = impact.target();
        Vec3d stop = impact.point();
        if (victim != null) {
            Vec3d direction = p.getRotationVector();
            boolean empowered = EvolutionTalents.isActive(p, "orca_tide");
            if (victim.damage(p.getDamageSources().playerAttack(p), empowered ? 5 : 4)) {
                victim.takeKnockback(.32, -direction.x, -direction.z);
                victim.velocityModified = true;
            }
        }
        p.getServerWorld().spawnParticles(ParticleTypes.SPLASH, stop.x, stop.y, stop.z, 18, .14, .14, .14, .18);
        AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, .64f, 1.54f);
        return stop;
    }

    static final class Sweep {
        private final Set<UUID> struck = new HashSet<>();
        private final float yaw;

        Sweep(PlayerEntity p) { yaw = p.getBodyYaw(); }

        // Sector boundaries from the authored yaw track, sampled at ticks 7 through 15.
        private static final float[] TURN = {0, 38, 77, 126, 180, 238, 277, 313, 360};

        void strike(ServerPlayerEntity p, int time) {
            ServerWorld w = p.getServerWorld();
            int i = time - 8;
            float middle = (TURN[i] + TURN[i+1]) * .5f;
            double cosine = Math.cos(Math.toRadians((TURN[i+1] - TURN[i]) * .5 + 13));
            Vec3d ray = Vec3d.fromPolar(0, yaw + 180 - middle);
            if (time == 8 || time == 13) {
                AddonSoundRange.playIncludingSource(p, p.isTouchingWater()
                        ? SoundEvents.ENTITY_BOAT_PADDLE_WATER : SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, .87f, .75f);
            }
            double radius = EvolutionTalents.isActive(p,"orca_tide") ? 3.75 : 3;
            for (var e : w.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(radius, .2, radius), t -> t != p)) {
                if (struck.contains(e.getUuid()) || !enemy(p,e)) continue;
                Vec3d away = e.getPos().subtract(p.getPos());
                double distance = away.horizontalLength();
                if (distance > radius || ray.dotProduct(away) < cosine * distance || !LineOfSightUtils.hasLineOfSight(w,p,e)) continue;
                struck.add(e.getUuid());
                if (e.damage(p.getDamageSources().playerAttack(p), 9f)) {
                    e.takeKnockback(1.24, -away.x, -away.z);
                    e.velocityModified = true;
                    w.spawnParticles(ParticleTypes.SWEEP_ATTACK,e.getX(),e.getBodyY(.5),e.getZ(),1,0,0,0,0);
                }
            }
        }
    }

    public static void land(ServerPlayerEntity p, float distance) {
        if (distance < 5 || !p.isAlive() || p.isSpectator() || p.isTouchingWater() || p.isInLava()
                || p.hasVehicle() || p.isFallFlying() || p.getAbilities().allowFlying) return;
        ServerWorld world = p.getServerWorld();
        var feet = p.getSteppingPos();
        float damage = Math.min(40, 2f * (float)Math.ceil(distance - 1f));
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(.75,.4,.75), t -> t != p)) {
            if (enemy(p,e) && LineOfSightUtils.hasLineOfSight(world,p,e)) {
                e.damage(p.getDamageSources().playerAttack(p),damage);
            }
        }
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK,world.getBlockState(feet)),
                p.getX(),p.getY()+.12,p.getZ(),21,.62,.075,.62,.16);
        AddonSoundRange.playIncludingSource(p,SoundEvents.BLOCK_ANVIL_LAND,.63f,.74f);
    }

}
