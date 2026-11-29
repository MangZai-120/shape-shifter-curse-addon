package net.jackcooper.shapeShifterCurseAddon.ability;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Intersectiond;
import org.joml.Vector3d;

import java.util.List;

public final class BoughTailStrike {
    public static final float THRUST_CONTACT = 0.30f;
    public static final float SLASH_CONTACT = 0.375f;
    private static final double THRUST_REACH = 4;
    public static final double SLASH_REACH = 3;
    public static final float HALF_SWEEP = 75;
    private static final double SWEEP_COS = Math.cos(Math.toRadians(HALF_SWEEP));
    private static final double HALF_WIDTH = 0.5;
    private static final Vector3d X = new Vector3d(1, 0, 0), Y = new Vector3d(0, 1, 0), Z = new Vector3d(0, 0, 1);

    public static final DefaultParticleType THRUST_BLADE = FabricParticleTypes.simple(true);
    public static final DefaultParticleType SWEEP_BLADE = FabricParticleTypes.simple(true);

    private BoughTailStrike() {}

    static void registerParticles() {
        Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "bough_thrust"), THRUST_BLADE);
        Registry.register(Registries.PARTICLE_TYPE, new Identifier("ssc_addon", "bough_sweep"), SWEEP_BLADE);
    }

    /** Clamp the entire look vector to a 60-degree cone, including diagonal and vertical aim. */
    public static Vec3d direction(float bodyYaw, float lookYaw, float pitch) {
        Vec3d forward = Vec3d.fromPolar(0, bodyYaw).normalize();
        Vec3d look = Vec3d.fromPolar(pitch, lookYaw).normalize();
        double dot = forward.dotProduct(look);
        if (dot >= .5) return look;
        Vec3d tangent = look.subtract(forward.multiply(dot));
        if (tangent.lengthSquared() < 1e-10) {
            float side = MathHelper.wrapDegrees(lookYaw - bodyYaw) < 0 ? -90 : 90;
            tangent = Vec3d.fromPolar(0, bodyYaw + side);
        }
        return forward.multiply(.5).add(tangent.normalize().multiply(Math.sqrt(.75)));
    }

    private static Vec3d unobstructed(PlayerEntity player, Vec3d start, Vec3d end) {
        var hit = player.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getPos();
    }

    private static boolean targetable(PlayerEntity player, LivingEntity target) {
        return target != player && target.isAlive() && target.isAttackable() && target.canHit() && !target.isSpectator()
                && !player.isConnectedThroughVehicle(target)
                && (!(target instanceof PlayerEntity other) || player.shouldDamagePlayer(other));
    }

    private static Vector3d vector(Vec3d v) { return new Vector3d(v.x, v.y, v.z); }

    // Exact oriented box against the entity hitbox. Inflating a ray by half a block
    // on world axes would extend the tip beyond its reach and widen diagonal attacks.
    private record Blade(Vector3d center, Vector3d side, Vector3d up, Vector3d along, Vector3d halfSize) {
        static Blade between(Vec3d start, Vec3d direction, double length) {
            Vec3d side = new Vec3d(direction.z, 0, -direction.x).normalize();
            return new Blade(vector(start.add(direction.multiply(length * .5))), vector(side),
                    vector(direction.crossProduct(side)), vector(direction), new Vector3d(HALF_WIDTH, HALF_WIDTH, length * .5));
        }

        boolean intersects(Box box) {
            return Intersectiond.testObOb(center, side, up, along, halfSize,
                    vector(box.getCenter()), X, Y, Z, new Vector3d(box.getXLength() * .5, box.getYLength() * .5, box.getZLength() * .5));
        }
    }

    private static Vec3d nearest(Box box, Vec3d p) {
        return new Vec3d(MathHelper.clamp(p.x, box.minX, box.maxX), MathHelper.clamp(p.y, box.minY, box.maxY),
                MathHelper.clamp(p.z, box.minZ, box.maxZ));
    }

    private static boolean visible(PlayerEntity p, Vec3d origin, Vec3d point) {
        return unobstructed(p, origin, point).squaredDistanceTo(point) < 1e-8;
    }

    private record Thrust(Vec3d origin, Vec3d end, Blade blade) {
        static Thrust aimed(PlayerEntity player) {
            Vec3d origin = player.getEyePos();
            Vec3d aim = direction(player.bodyYaw, player.getYaw(), player.getPitch());
            Vec3d end = unobstructed(player, origin, origin.add(aim.multiply(THRUST_REACH)));
            return new Thrust(origin, end, Blade.between(origin, aim, origin.distanceTo(end)));
        }

        List<LivingEntity> targets(PlayerEntity player, int originalTarget) {
            Box bounds = new Box(origin, end).expand(Math.sqrt(2) * HALF_WIDTH + 1e-6);
            return player.getWorld().getEntitiesByClass(LivingEntity.class, bounds, target -> {
                Box box = target.getBoundingBox();
                return targetable(player, target) && (target.getId() == originalTarget || !player.isTeammate(target))
                        && blade.intersects(box) && visible(player, origin, nearest(box, origin));
            });
        }
    }

    public static boolean hasThrustTarget(PlayerEntity player) {
        return !Thrust.aimed(player).targets(player, -1).isEmpty();
    }

    private static boolean inSweep(PlayerEntity player, Box box, Vec3d origin, Vec3d facing, Blade left, Blade right) {
        Vec3d near = nearest(box, origin);
        Vec3d offset = near.subtract(origin);
        if (Math.abs(offset.y) > HALF_WIDTH || offset.horizontalLengthSquared() > SLASH_REACH * SLASH_REACH) return false;
        // Sweep the one-block-wide blade through the whole fan, including its two outside edges.
        return (offset.dotProduct(facing) >= SWEEP_COS * offset.horizontalLength()
                || left.intersects(box) || right.intersects(box)) && visible(player, origin, near);
    }

    static void resolve(ServerPlayerEntity player, int attack, int originalTarget) {
        ServerWorld world = player.getServerWorld();
        Vec3d origin = player.getEyePos();
        // Broadcast from the actual contact, even on a miss or in first person with no rendered model.
        AddonSoundRange.play(world, null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                SoundCategory.PLAYERS, 1f, attack == 3 ? 1.14f : 1f);
        if (attack == 3) {
            AddonSoundRange.play(world, null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT,
                    SoundCategory.PLAYERS, .8f, 1f);
            Thrust thrust = Thrust.aimed(player);
            for (LivingEntity target : thrust.targets(player, originalTarget)) damage(player, target, originalTarget, 8f);
            Vec3d travel = thrust.end.subtract(origin);
            if (travel.lengthSquared() > 1e-4) {
                world.spawnParticles(THRUST_BLADE, origin.x, origin.y, origin.z, 0, travel.x, travel.y, travel.z, 1);
            }
            return;
        }
        float yaw = player.bodyYaw;
        Vec3d facing = Vec3d.fromPolar(0, yaw);
        Blade left = Blade.between(origin, Vec3d.fromPolar(0, yaw - HALF_SWEEP), SLASH_REACH);
        Blade right = Blade.between(origin, Vec3d.fromPolar(0, yaw + HALF_SWEEP), SLASH_REACH);
        for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class,
                new Box(origin, origin).expand(SLASH_REACH + HALF_WIDTH, HALF_WIDTH + 1e-6, SLASH_REACH + HALF_WIDTH),
                e -> targetable(player, e) && (e.getId() == originalTarget || !player.isTeammate(e)))) {
            if (inSweep(player, target.getBoundingBox(), origin, facing, left, right)) damage(player, target, originalTarget, 3f);
        }
        world.spawnParticles(SWEEP_BLADE, origin.x, origin.y, origin.z, 0, facing.x, attack == 1 ? 1 : -1, facing.z, 1);
    }

    private static void damage(ServerPlayerEntity player, LivingEntity target, int originalTarget, float amount) {
        // Vanilla entity-click packets already ran the attack callback for that target.
        if (target.getId() != originalTarget && AttackEntityCallback.EVENT.invoker().interact(player, player.getWorld(),
                Hand.MAIN_HAND, target, null) != ActionResult.PASS) return;
        BoughStance.hitAtContact(player, target, amount);
    }
}
