package net.jackcooper.shapeShifterCurseAddon.ability;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.entity.BrainFruitEntity;
import net.jackcooper.shapeShifterCurseAddon.particle.RegAddonParticles;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Intersectiond;
import org.joml.Vector2d;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class BoughTailStrike {
    public static final float THRUST_CONTACT = 0.15f;
    public static final float SLASH_CONTACT = 0.1875f;
    private static final double THRUST_REACH = 4;
    public static final double SLASH_REACH = 3;
    private static final double HAMMER_REACH = 4.5;
    public static final float HALF_SWEEP = 75;
    private static final double SWEEP_COS = Math.cos(Math.toRadians(HALF_SWEEP));
    private static final double SWEEP_SIN = Math.sin(Math.toRadians(HALF_SWEEP));
    private static final double HALF_WIDTH = 0.5;
    private static final Vector3d X = new Vector3d(1, 0, 0), Y = new Vector3d(0, 1, 0), Z = new Vector3d(0, 0, 1);

    public static final DefaultParticleType THRUST_BLADE = RegAddonParticles.THRUST_BLADE;
    public static final DefaultParticleType SWEEP_BLADE = RegAddonParticles.SWEEP_BLADE;
    public static final Identifier OWN_TRAIL = new Identifier("ssc_addon", "bough_own_trail");

    private BoughTailStrike() {}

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

    public static float sweepPitch(float pitch) {
        return MathHelper.clamp(pitch, -60f, 60f);
    }

    private static Vec3d unobstructed(PlayerEntity player, Vec3d start, Vec3d end) {
        var hit = player.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getPos();
    }

    private static boolean targetable(PlayerEntity player, Entity target) {
        return target != player && !NightmareSpookManager.isIllusion(target)
                && target.isAlive() && target.isAttackable() && target.canHit() && !target.isSpectator()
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

    static boolean canHitIndirectly(PlayerEntity player, LivingEntity target) {
        return !player.isTeammate(target)
                && !(target instanceof BrainFruitEntity fruit && player.getUuid().equals(fruit.owner()));
    }

    private static Entity clickedEntity(ServerWorld world, int id) {
        Entity entity = world.getEntityById(id);
        if (entity != null) return entity;

        // 部位不在普通索引中。末地战斗已有龙的 UUID，可直接检查它的部位。
        var fight = world.getEnderDragonFight();
        var bossId = fight == null ? null : fight.getDragonUuid();
        if (bossId != null && world.getEntity(bossId) instanceof EnderDragonEntity boss) {
            EnderDragonPart part = partById(boss, id);
            if (part != null) return part;
        }
        // 指令召唤的龙可能不归末地战斗管理。
        for (EnderDragonEntity dragon : world.getAliveEnderDragons()) {
            EnderDragonPart part = partById(dragon, id);
            if (part != null) return part;
        }
        return null;
    }

    private static EnderDragonPart partById(EnderDragonEntity dragon, int id) {
        for (EnderDragonPart part : dragon.getBodyParts()) {
            if (part.getId() == id) return part;
        }
        return null;
    }

    private static List<? extends Entity> contactTargets(PlayerEntity player, int originalId, Box bounds, Predicate<Box> touches) {
        var living = player.getWorld().getEntitiesByClass(LivingEntity.class, bounds, target ->
                targetable(player, target) && (target.getId() == originalId || canHitIndirectly(player, target))
                        && touches.test(target.getBoundingBox()));
        if (originalId < 0 || !(player.getWorld() instanceof ServerWorld world) || !BoughWeapons.hasArmedTail(player)) return living;
        // Boats and dragon parts can be clicked with a sword but do not appear in a living-entity query.
        Entity clicked = clickedEntity(world, originalId);
        if (clicked == null || clicked instanceof LivingEntity || !targetable(player, clicked)
                || !bounds.intersects(clicked.getBoundingBox()) || !touches.test(clicked.getBoundingBox())) return living;
        List<Entity> targets = new ArrayList<>(living.size() + 1);
        targets.add(clicked);
        if (clicked instanceof EnderDragonPart part) living.remove(part.owner);
        targets.addAll(living);
        return targets;
    }

    private record Thrust(Vec3d origin, Vec3d end, Blade blade) {
        static Thrust aimed(PlayerEntity player) {
            Vec3d origin = player.getEyePos();
            Vec3d aim = direction(player.bodyYaw, player.getYaw(), player.getPitch());
            Vec3d end = unobstructed(player, origin, origin.add(aim.multiply(THRUST_REACH)));
            return new Thrust(origin, end, Blade.between(origin, aim, origin.distanceTo(end)));
        }

        List<? extends Entity> targets(PlayerEntity player, int originalTarget) {
            Box bounds = new Box(origin, end).expand(Math.sqrt(2) * HALF_WIDTH + 1e-6);
            return contactTargets(player, originalTarget, bounds,
                    box -> blade.intersects(box) && visible(player, origin, nearest(box, origin)));
        }
    }

    public static boolean hasThrustTarget(PlayerEntity player) {
        return !Thrust.aimed(player).targets(player, -1).isEmpty();
    }

    private record Sweep(Vec3d origin, Vec3d forward, Vec3d side, double feetY, double reach) {
        Box bounds() {
            double rise = forward.y * reach;
            return new Box(origin.x - reach, feetY + Math.min(0, rise), origin.z - reach,
                    origin.x + reach, origin.y + HALF_WIDTH + Math.max(0, rise), origin.z + reach).expand(1e-6);
        }

        // Coordinates in the blade's plane: lateral distance and distance along the pitched forward axis.
        Vector2d project(double x, double z) {
            double dx = x - origin.x, dz = z - origin.z;
            return new Vector2d(dx * side.x + dz * side.z,
                    (dx * forward.x + dz * forward.z) / forward.horizontalLengthSquared());
        }

        Vec3d contact(Box box) {
            double near = 0, far = reach;
            if (Math.abs(forward.y) < 1e-7) {
                if (box.maxY < feetY || box.minY > origin.y + HALF_WIDTH) return null;
            } else {
                double a = (box.minY - origin.y - HALF_WIDTH) / forward.y;
                double b = (box.maxY - feetY) / forward.y;
                near = Math.max(near, Math.min(a, b));
                far = Math.min(far, Math.max(a, b));
                if (near > far) return null;
            }
            List<Vector2d> area = List.of(project(box.minX, box.minZ), project(box.maxX, box.minZ),
                    project(box.maxX, box.maxZ), project(box.minX, box.maxZ));
            area = clip(area, 0, -1, -near);
            area = clip(area, 0, 1, far);
            area = clip(area, SWEEP_COS, -SWEEP_SIN, HALF_WIDTH);
            area = clip(area, -SWEEP_COS, -SWEEP_SIN, HALF_WIDTH);
            if (area.isEmpty()) return null;
            // The clipped polygon is entirely in front, so its closest point lies on its perimeter.
            Vector2d last = area.get(area.size() - 1);
            double best = Double.POSITIVE_INFINITY, lateral = 0, depth = 0;
            for (Vector2d p : area) {
                double dx = p.x - last.x, dy = p.y - last.y, length2 = dx * dx + dy * dy;
                double t = length2 == 0 ? 0 : MathHelper.clamp(-(last.x * dx + last.y * dy) / length2, 0, 1);
                double x = last.x + t * dx, y = last.y + t * dy;
                double distance = x * x + y * y;
                if (distance < best) { best = distance; lateral = x; depth = y; }
                last = p;
            }
            if (best > reach * reach) return null;
            Vec3d hit = origin.add(side.multiply(lateral)).add(forward.multiply(depth));
            return new Vec3d(hit.x, MathHelper.clamp(hit.y, box.minY, box.maxY), hit.z);
        }

        // Clip the target footprint against one straight edge of the sweep.
        private static List<Vector2d> clip(List<Vector2d> points, double x, double y, double limit) {
            if (points.isEmpty()) return points;
            List<Vector2d> result = new ArrayList<>(points.size() + 1);
            Vector2d a = points.get(points.size() - 1);
            double da = a.x * x + a.y * y - limit;
            for (Vector2d b : points) {
                double db = b.x * x + b.y * y - limit;
                if ((da <= 0) != (db <= 0)) result.add(a.lerp(b, da / (da - db), new Vector2d()));
                if (db <= 0) result.add(b);
                a = b;
                da = db;
            }
            return result;
        }
    }

    private static final double SLAM_RANGE = 2.0;
    private static final double SLAM_RADIUS = 4.0;
    private static final int SLAM_SLOW_TICKS = 40;

    private static BlockHitResult slamSurface(PlayerEntity player) {
        Vec3d eye = player.getEyePos();
        Vec3d forward = Vec3d.fromPolar(0, player.bodyYaw);
        Vec3d end = unobstructed(player, eye, eye.add(forward.multiply(SLAM_RANGE))).subtract(forward.multiply(.025));
        Vec3d top = end.add(0, .02, 0);
        return player.getWorld().raycast(new RaycastContext(top, new Vec3d(top.x, player.getY() - 1.25, top.z),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
    }

    public static boolean canSlamAt(PlayerEntity player, Vec3d aimed) {
        var surface = slamSurface(player);
        return surface.getType() == HitResult.Type.BLOCK && surface.getPos().squaredDistanceTo(aimed) <= SLAM_RADIUS * SLAM_RADIUS;
    }

    private static void slam(ServerPlayerEntity player, int originalTarget) {
        var surface = slamSurface(player);
        if (surface.getType() != HitResult.Type.BLOCK) return;
        Vec3d center = surface.getPos().add(0, .05, 0);
        var world = player.getServerWorld();
        var block = world.getBlockState(surface.getBlockPos());
        AddonSoundRange.play(world, null, center.x, center.y, center.z, SoundEvents.BLOCK_ANVIL_LAND,
                SoundCategory.PLAYERS, .75f, .72f);
        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, block),
                center.x, center.y, center.z, 30, .55, .08, .55, .12);
        Box bounds = new Box(center.x - SLAM_RADIUS, center.y - .35, center.z - SLAM_RADIUS,
                center.x + SLAM_RADIUS, center.y + .95, center.z + SLAM_RADIUS);
        var targets = contactTargets(player, originalTarget, bounds, box -> {
            Vec3d point = nearest(box, center);
            return MathHelper.square(point.x - center.x) + MathHelper.square(point.z - center.z) <= SLAM_RADIUS * SLAM_RADIUS
                    && visible(player, center, point);
        });
        List<LivingEntity> hits = new ArrayList<>();
        damage(player, targets, originalTarget, 8f, hits);
        for (LivingEntity target : hits) {
            // Slowness VI reduces movement speed by 6 × 15%.
            target.addStatusEffect(BoughEffectLayers.fromAbility(
                    new StatusEffectInstance(StatusEffects.SLOWNESS, SLAM_SLOW_TICKS, 5)), player);
        }
        BoughPotions.transfer(player, hits);
    }

    static void resolve(ServerPlayerEntity player, int attack, int originalTarget, float sweepPitch) {
        if (attack == BoughStance.HAMMER_SLAM) {
            slam(player, originalTarget);
            return;
        }
        ServerWorld world = player.getServerWorld();
        Vec3d origin = player.getEyePos();
        // Broadcast from the actual contact, even on a miss or in first person with no rendered model.
        List<LivingEntity> hits = new ArrayList<>();
        AddonSoundRange.play(world, null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                SoundCategory.PLAYERS, 1f, BoughStance.hammerSlash(attack) ? .72f : attack == 3 ? 1.14f : 1f);
        if (attack == 3) {
            AddonSoundRange.play(world, null, origin.x, origin.y, origin.z, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT,
                    SoundCategory.PLAYERS, .8f, 1f);
            Thrust thrust = Thrust.aimed(player);
            damage(player, thrust.targets(player, originalTarget), originalTarget, 8f, hits);
            BoughPotions.transfer(player, hits);
            Vec3d travel = thrust.end.subtract(origin);
            if (travel.lengthSquared() > 1e-4) {
                sendTrail(player, attack, origin, travel);
            }
            return;
        }
        float yaw = player.bodyYaw;
        Vec3d facing = Vec3d.fromPolar(sweepPitch, yaw).normalize();
        Vec3d side = new Vec3d(facing.z, 0, -facing.x).normalize();
        double reach = BoughStance.hammerSlash(attack) ? HAMMER_REACH : SLASH_REACH;
        Sweep sweep = new Sweep(origin, facing, side, player.getBoundingBox().minY, reach);
        var targets = contactTargets(player, originalTarget, sweep.bounds(), box -> {
            Vec3d contact = sweep.contact(box);
            return contact != null && visible(player, origin, contact);
        });
        damage(player, targets, originalTarget, 3f, hits);
        BoughPotions.transfer(player, hits);
        // The sign selects left/right; its magnitude carries pitch. Level swings retain the old ±1 encoding.
        int slash = attack == 1 || attack == BoughStance.HAMMER_LEFT ? 1 : 2;
        sendTrail(player, slash, origin, new Vec3d(facing.x, (slash == 1 ? 1 : -1) * (1 + facing.y), facing.z));
    }

    private static void sendTrail(ServerPlayerEntity attacker, int attack, Vec3d origin, Vec3d direction) {
        ServerWorld world = attacker.getServerWorld();
        var type = attack == 3 ? THRUST_BLADE : SWEEP_BLADE;
        for (ServerPlayerEntity viewer : world.getPlayers()) {
            // These clients already started a trail on the identified attacker's animation clock.
            if (ServerPlayNetworking.canSend(viewer, BoughStance.ANIMATED_TRAIL)) continue;
            if (viewer == attacker && ServerPlayNetworking.canSend(attacker, OWN_TRAIL)) {
                var packet = PacketByteBufs.create();
                packet.writeByte(attack);
                packet.writeDouble(origin.x);
                packet.writeDouble(origin.y);
                packet.writeDouble(origin.z);
                packet.writeFloat((float)direction.x);
                packet.writeFloat((float)direction.y);
                packet.writeFloat((float)direction.z);
                ServerPlayNetworking.send(attacker, OWN_TRAIL, packet);
            } else {
                world.spawnParticles(viewer, type, false, origin.x, origin.y, origin.z, 0,
                        direction.x, direction.y, direction.z, 1);
            }
        }
    }

    private static void damage(ServerPlayerEntity player, List<? extends Entity> targets, int originalTarget, float amount, List<LivingEntity> hits) {
        for (Entity target : targets) {
            // Vanilla entity-click packets already ran the attack callback for that target.
            if (target.getId() != originalTarget && AttackEntityCallback.EVENT.invoker().interact(player, player.getWorld(),
                    Hand.MAIN_HAND, target, null) != ActionResult.PASS) continue;
            if (BoughStance.hitAtContact(player, target, amount, targets) && target instanceof LivingEntity living && living.isAlive()) {
                hits.add(living);
            }
        }
    }
}
