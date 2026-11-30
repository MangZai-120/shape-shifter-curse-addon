package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughProjectileAccessor;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.PersistentProjectileGroundAccessor;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** One warning-zone entry starts a swing. The selected projectile is checked once on the cut tick. */
final class BoughProjectileParry {
    static final int SCAN_INTERVAL = 2;
    private static final double REACTION = 3, CONTACT = 3.5;
    final int targetId, direction;
    final float yaw;
    final Vec3d anchor;
    final double startTick;
    final long cutTick;
    private final Vec3d offset;

    private BoughProjectileParry(int id, Vec3d offset, float yaw, double contactTime) {
        this.targetId = id;
        this.offset = offset;
        this.yaw = yaw;
        this.cutTick = (long) Math.floor(contactTime);
        this.startTick = contactTime - CONTACT;
        double radians = Math.toRadians(yaw), sin = Math.sin(radians), cos = Math.cos(radians);
        anchor = new Vec3d(-cos * offset.x - sin * offset.z, offset.y, -sin * offset.x + cos * offset.z);
        direction = Math.abs(anchor.z) >= Math.abs(anchor.x)
                ? (anchor.z >= 0 ? BoughStance.TAIL_BLOCK_FRONT : BoughStance.TAIL_BLOCK_BACK)
                : (anchor.x >= 0 ? BoughStance.TAIL_BLOCK_RIGHT : BoughStance.TAIL_BLOCK_LEFT);
    }

    static boolean flying(ProjectileEntity shot) {
        return !shot.isRemoved() && shot.getVelocity().lengthSquared() > 1e-6
                && !(shot instanceof PersistentProjectileEntity arrow && ((PersistentProjectileGroundAccessor) arrow).ssca$isEmbedded());
    }

    static boolean inWarningRange(ServerPlayerEntity player, ProjectileEntity shot) {
        // A speed-dependent inner range gives a slow arrow and a fast arrow comparable warning time.
        Vec3d v = shot.getVelocity();
        double reach = Math.max(1.1 * player.getWidth() / .6, .64 * player.getHeight() / 1.08);
        double dx = shot.getX() - player.getX(), dy = shot.getY() - (player.getY() + .56 * player.getHeight() / 1.08);
        double dz = shot.getZ() - player.getZ();
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        double warning = reach + (REACTION + SCAN_INTERVAL + .7) * Math.sqrt(v.lengthSquared());
        return distanceSquared <= warning * warning;
    }

    static BoughProjectileParry onEntry(ServerPlayerEntity player, ProjectileEntity shot, long now) {
        double width = player.getWidth() / .6, height = player.getHeight() / 1.08;
        double mid = .56 * height;
        Vec3d center = player.getPos().add(0, mid, 0);
        Vec3d delta = shot.getPos().subtract(center);
        Vec3d speed = shot.getVelocity();
        // Average vertical heading during the windup for ordinary falling projectiles.
        // One straight corridor test also serves arrows with gravity; there is no flight simulation.
        if (!shot.hasNoGravity() && (shot instanceof PersistentProjectileEntity || shot instanceof ThrownEntity)) {
            speed = speed.add(0, -.075, 0);
        }
        double speedSquared = speed.lengthSquared();
        if (speedSquared < 1e-6) return null;
        double closest = -delta.dotProduct(speed) / speedSquared;
        if (closest <= REACTION) return null;
        Vec3d miss = delta.add(speed.multiply(closest));
        if (miss.horizontalLengthSquared() > .58 * .58 * width * width || Math.abs(miss.y) > .63 * height) return null;
        double length = Math.sqrt(speedSquared), steepness = Math.abs(speed.y) / length;
        // Downward arrows must meet the raised tip above vanilla's expanded head hitbox.
        double verticalReach = (speed.y < 0 ? .86 : .64) * height;
        double reach = MathHelper.lerp(steepness * steepness, 1.10 * width, verticalReach);
        double eta = closest - reach / length;
        if (eta < REACTION || eta > REACTION + SCAN_INTERVAL + 2) return null;
        Vec3d offset = delta.add(speed.multiply(eta)).add(0, mid, 0);
        if (offset.y < .12 * height) return null;
        return new BoughProjectileParry(shot.getId(), offset, player.bodyYaw, now + eta);
    }

    /** Returns the part of this tick when the arrow passes closest to the fixed strike position. */
    double cutFraction(ServerPlayerEntity player, ProjectileEntity shot) {
        Vec3d velocity = shot.getVelocity(), start = shot.getPos();
        Vec3d center = player.getPos().add(0, .56 * player.getHeight() / 1.08, 0);
        if (velocity.dotProduct(center.subtract(start)) <= 0) return -1;
        Vec3d toStrike = player.getPos().add(offset).subtract(start);
        double t = MathHelper.clamp(toStrike.dotProduct(velocity) / velocity.lengthSquared(), 0, 1);
        double tolerance = .42 * Math.max(player.getHeight() / 1.08, player.getWidth() / .6);
        return toStrike.subtract(velocity.multiply(t)).lengthSquared() <= tolerance * tolerance ? t : -1;
    }

    static boolean unobstructed(ServerWorld world, ProjectileEntity shot, Vec3d hit) {
        if (shot instanceof PersistentProjectileEntity arrow && arrow.isNoClip()) return true;
        Vec3d start = shot.getPos();
        if (world.raycast(new RaycastContext(start, hit, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, shot)).getType() != HitResult.Type.MISS) return false;
        return ProjectileUtil.getEntityCollision(world, shot, start, hit,
                shot.getBoundingBox().stretch(hit.subtract(start)).expand(1), ((BoughProjectileAccessor) shot)::ssca$canHit) == null;
    }
}
