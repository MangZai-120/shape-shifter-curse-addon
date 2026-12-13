package net.jackcooper.shapeShifterCurseAddon.ability.snowfox;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostSpellLink;
import net.jackcooper.shapeShifterCurseAddon.util.ImpactDamageSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One straight path per leg. The return endpoint is frozen the instant recall starts. */
final class SnowBlade {
    private static final double SPEED = 1.25;
    private static final double HIT_RADIUS = .35;
    private static final int HOVER_TICKS = 80;
    private final Set<UUID> touched = new HashSet<>();
    private final Set<UUID> outboundHits = new HashSet<>();
    final long castId;
    private Vec3d position;
    private Vec3d direction;
    private double remaining;
    private long hoverStart = -1;
    private boolean returning;

    SnowBlade(ServerPlayerEntity player, long castId) {
        this.castId = castId;
        position = player.getEyePos();
        direction = player.getRotationVector().normalize();
        remaining = SnowRangedSkills.RANGE;
        SnowFoxSounds.play(player, position, SoundEvents.ITEM_TRIDENT_THROW, .7f, 1.7f);
    }

    boolean hovering() {
        return hoverStart >= 0;
    }

    void recall(ServerPlayerEntity player) {
        if (returning) return;
        returning = true;
        if (hovering()) SkillBarSync.clear(player, SnowRangedSkills.RECALL);
        touched.clear();
        hoverStart = -1;
        Vec3d delta = player.getEyePos().subtract(position);
        remaining = delta.length();
        direction = delta.normalize();
        SnowFoxSounds.play(player, position, SoundEvents.ITEM_TRIDENT_RETURN, .8f, 1.65f);
    }

    boolean tick(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        long now = world.getTime();
        if (hoverStart >= 0) {
            long elapsed = now - hoverStart;
            if (elapsed < HOVER_TICKS) {
                if (elapsed % 4 == 0) SnowRangedSkills.particles(player, SnowRangedSkills.HOVER, position, direction);
                return true;
            }
            recall(player);
        }
        if (remaining < 1.0e-5) return false;
        double step = Math.min(remaining, SPEED);
        Vec3d next = position.add(direction.multiply(step));
        BlockPos block = BlockPos.ofFloored(next);
        if (!world.getChunkManager().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                || !world.isInBuildLimit(block) || !world.getWorldBorder().contains(block)
                || DomainManager.blocksPath(world, position, next, 0)) return stop(player, now);

        var wall = world.raycast(new RaycastContext(position, next, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        boolean blocked = wall.getType() != HitResult.Type.MISS;
        if (blocked) next = position.add(direction.multiply(Math.max(0, position.distanceTo(wall.getPos()) - .05)));
        if (next.squaredDistanceTo(position) > 1.0e-10) {
            strike(player, next);
            position = next;
            SnowRangedSkills.particles(player, SnowRangedSkills.FLIGHT, position, direction);
        }
        remaining -= step;
        if (blocked || remaining <= 1.0e-5) return stop(player, now);
        return true;
    }

    private boolean stop(ServerPlayerEntity player, long now) {
        if (returning) {
            player.getServerWorld().spawnParticles(ParticleTypes.SNOWFLAKE, position.x, position.y, position.z, 10, .15, .2, .15, .03);
            return false;
        }
        hoverStart = now;
        SkillBarSync.countdown(player, SnowRangedSkills.RECALL, HOVER_TICKS);
        SnowRangedSkills.particles(player, SnowRangedSkills.HOVER, position, direction);
        SnowFoxSounds.play(player, position, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .55f, 1.55f);
        return true;
    }

    private void strike(ServerPlayerEntity player, Vec3d next) {
        Box sweep = new Box(position, next).expand(HIT_RADIUS);
        for (LivingEntity target : player.getServerWorld().getEntitiesByClass(LivingEntity.class, sweep,
                living -> !touched.contains(living.getUuid()) && SnowMemorySkills.enemy(player, living))) {
            Box bounds = target.getBoundingBox();
            Box expanded = bounds.expand(HIT_RADIUS);
            Vec3d hit = expanded.contains(position) ? position : expanded.raycast(position, next).orElse(null);
            if (hit == null || !unobstructed(player, hit, bounds)) continue;
            touched.add(target.getUuid());
            boolean doubleHit = returning && outboundHits.contains(target.getUuid());
            int previous = target.timeUntilRegen;
            boolean accepted;
            try {
                if (doubleHit) target.timeUntilRegen = 0;
                // NPC damage scaling is already applied by NpcCombatEnhancements.
                accepted = target.damage(ImpactDamageSource.fromFlight(player.getDamageSources().playerAttack(player), direction), 4);
            } finally {
                if (doubleHit) target.timeUntilRegen = Math.max(previous, target.timeUntilRegen);
            }
            if (!accepted) continue;
            if (!returning) outboundHits.add(target.getUuid());
            boolean frozen = doubleHit && target.isAlive() && SnowMemorySkills.frost(player, target, SscAddon.FROST_FREEZE, 60);
            if (!frozen) FrostSpellLink.onNativeHit(player, target);
            player.getServerWorld().spawnParticles(ParticleTypes.SNOWFLAKE, hit.x, hit.y, hit.z, 8, .15, .2, .15, .03);
            SnowFoxSounds.play(player, hit, SoundEvents.BLOCK_GLASS_BREAK, .6f, frozen ? 1.1f : 1.65f);
        }
    }

    // The swept blade has width. Its outer edge still cannot hit through a thin wall.
    private static boolean unobstructed(ServerPlayerEntity player, Vec3d point, Box bounds) {
        Vec3d closest = new Vec3d(MathHelper.clamp(point.x, bounds.minX, bounds.maxX),
                MathHelper.clamp(point.y, bounds.minY, bounds.maxY), MathHelper.clamp(point.z, bounds.minZ, bounds.maxZ));
        return !DomainManager.blocksPath(player.getWorld(), point, closest, 0)
                && player.getWorld().raycast(new RaycastContext(point, closest, RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
