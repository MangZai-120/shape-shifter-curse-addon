package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Vanilla travel handles collision and prediction. Contact is measured only on the server, from actual movement. */
final class OrcafisBabyRush {
    private enum Surface { WATER, LAVA, LAND, AIR, BLOCKED }
    private final Set<UUID> rammed = new HashSet<>();
    private Vec3d last;
    private int airborne;
    private int still;
    private boolean sounded;

    OrcafisBabyRush(PlayerEntity p) { last = p.getPos(); }

    // Keep visual/audio surface checks independent of talent lookups and movement permission.
    private static Surface terrain(PlayerEntity p) {
        FluidState fluid = p.getWorld().getFluidState(BlockPos.ofFloored(p.getX(), p.getY() - .24, p.getZ()));
        if (p.isInLava() || fluid.isIn(FluidTags.LAVA)) return Surface.LAVA;
        if (p.isTouchingWater() || fluid.isIn(FluidTags.WATER)) return Surface.WATER;
        return p.isOnGround() ? Surface.LAND : Surface.AIR;
    }

    static boolean isDry(PlayerEntity p) {
        Surface terrain = terrain(p);
        return terrain == Surface.LAND || terrain == Surface.AIR;
    }

    private static Surface surface(PlayerEntity p) {
        Surface terrain = terrain(p);
        if (terrain == Surface.LAVA && !p.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)
                || terrain == Surface.LAND && !EvolutionTalents.isActive(p, "orca_land")) return Surface.BLOCKED;
        return terrain;
    }

    static void launchSound(ServerPlayerEntity p) {
        if (terrain(p) == Surface.LAND) AddonSoundRange.playIncludingSource(p, RegAddonSounds.ORCAFIS_PUSH, .65f, 1f);
        else AddonSoundRange.playIncludingSource(p, SoundEvents.ITEM_TRIDENT_RIPTIDE_1, .9f, .86f);
    }

    static boolean canStart(PlayerEntity p) {
        Surface surface = surface(p);
        return surface != Surface.BLOCKED && surface != Surface.AIR;
    }

    static void steer(PlayerEntity p, Vec3d input, int age) {
        Surface surface = surface(p);
        if (surface == Surface.BLOCKED) return;
        Vec3d v = p.getVelocity();
        double speed = surface == Surface.WATER ? .81 : surface == Surface.LAVA ? .71 : .59;
        if (EvolutionTalents.isActive(p, "orca_tide")) speed *= 1.13;
        speed *= .35 + .65 * Math.min(1, age / 18d);
        if (input.z < 0) speed *= .32;
        Vec3d forward = Vec3d.fromPolar(0, p.getYaw() - (float)input.x * 25);
        double y = v.y;
        if (surface == Surface.WATER || surface == Surface.LAVA) {
            BlockPos cell = p.getBlockPos();
            FluidState liquid = p.getWorld().getFluidState(cell);
            if (liquid.isEmpty()) {
                cell = cell.down();
                liquid = p.getWorld().getFluidState(cell);
            }
            if (!liquid.isEmpty()) {
                double level = cell.getY() + liquid.getHeight(p.getWorld(), cell);
                double lift = MathHelper.clamp((level - p.getY() - .14) * .55, -.14, .48);
                y = MathHelper.lerp(.72, y, lift);
            }
            p.fallDistance = 0;
        }
        double steer = surface == Surface.AIR ? .10 : .53;
        p.setVelocity(MathHelper.lerp(steer, v.x, forward.x * speed), y, MathHelper.lerp(steer, v.z, forward.z * speed));
    }

    boolean advance(ServerPlayerEntity p) {
        Surface surface = surface(p);
        if (surface == Surface.BLOCKED) return false;
        if (surface != Surface.AIR) airborne = 0;
        else if (++airborne > 12) return false;
        Vec3d before = last;
        last = p.getPos();
        Vec3d change = last.subtract(before);
        // A portal, a recall or a server correction must never sweep the intervening space.
        if (change.lengthSquared() > 4) return false;
        double speed = Math.min(1.05, change.horizontalLength());
        if (speed < .04) {
            if (++still >= 14) return false;
            return true;
        }
        still = 0;
        if (p.age % 16 == 0 && (surface == Surface.WATER || surface == Surface.LAVA)) {
            AddonSoundRange.playIncludingSource(p, surface == Surface.WATER
                    ? SoundEvents.ENTITY_BOAT_PADDLE_WATER : SoundEvents.BLOCK_LAVA_POP, .5f, 1.35f);
        }
        if (speed < .22 || !EvolutionTalents.isActive(p, "orca_ram")) return true;
        Vec3d start = before.add(0, .45, 0);
        Vec3d dir = new Vec3d(change.x, 0, change.z).normalize();
        Vec3d end = last.add(0, .45, 0).add(dir.multiply(.65));
        Box path = new Box(start, end).expand(.68, .46, .68);
        for (LivingEntity e : p.getServerWorld().getEntitiesByClass(LivingEntity.class, path, t -> t != p)) {
            if (rammed.contains(e.getUuid()) || !OrcafisBabyCombat.enemy(p,e)) continue;
            Box box = e.getBoundingBox().expand(.62, .46, .62);
            if (!box.contains(start) && box.raycast(start, end).isEmpty()) continue;
            if (!LineOfSightUtils.hasLineOfSight(p.getWorld(), p, e)) continue;
            rammed.add(e.getUuid());
            if (!e.damage(p.getDamageSources().playerAttack(p), (float)(3 + speed * 9))) continue;
            e.takeKnockback(.30 + 1.40 * speed, -dir.x, -dir.z);
            e.velocityModified = true;
            p.getServerWorld().spawnParticles(ParticleTypes.CRIT, e.getX(), e.getBodyY(.5), e.getZ(), 9, .22, .2, .22, .08);
            AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_GOAT_RAM_IMPACT, .82f, .87f);
            if (!sounded && surface == Surface.LAND && !e.isAlive()) {
                sounded = true;
                AddonSoundRange.playIncludingSource(p, OrcafisBabySkills.LAND_RAM, .96f, 1);
            }
        }
        return true;
    }
}
