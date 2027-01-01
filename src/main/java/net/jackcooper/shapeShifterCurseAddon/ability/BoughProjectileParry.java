package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.entity.FrostThornEntity;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayClearMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.AllayFriendMarkerEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.ReturningMoonEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.ExperienceBottleEntity;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.BoughProjectileAccessor;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.PersistentProjectileGroundAccessor;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.ThrownEntityGravityAccessor;
import net.jackcooper.shapeShifterCurseAddon.entity.FoxFireballEntity;
import net.jackcooper.shapeShifterCurseAddon.entity.SpellMeteorEntity;
import net.minecraft.entity.projectile.AbstractFireballEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Track one incoming projectile through a swing. Resolve collision only on the cut tick. */
final class BoughProjectileParry {
    static final int SCAN_INTERVAL = 2;
    private static final int REACTION = 3;
    private static final int LOOKAHEAD_TICKS = 10;
    // Acquire early enough for fast and decelerating arrows. Playback schedules its own shorter windup.
    private static final double WARNING_TICKS = (BoughParryStroke.CUT_START + BoughParryStroke.CUT_END) * .5;
    // V3 reaches farther in front and to either side; the rear clips retain the natural tail.
    private static final double REAR_REACH = 1.90, FRONT_REACH = 2.60, SIDE_REACH = 2.55, VERTICAL_REACH = 2.0;
    private static final double REACH = (FRONT_REACH + REAR_REACH) * .5, NEAR_PASS = REACH + .35;
    final int targetId, direction;
    final boolean reachable;
    final float yaw;
    final Vec3d anchor;
    final double startTick;
    final long cutTick;
    final Vec3d worldContact;
    private final Vec3d origin, movement;
    private final long warned, sampled;
    private final Vec3d incoming;
    // Offset from the centre of a large projectile to the point the blade touches.
    private final Vec3d surfaceOffset;

    private BoughProjectileParry(int id, Vec3d offset, Vec3d surfaceOffset, Vec3d incoming, ServerPlayerEntity player,
                                 Vec3d movement, long warned, long now, double untilContact, boolean reachable) {
        this.targetId = id;
        this.warned = warned;
        this.sampled = now;
        this.origin = player.getPos();
        this.movement = movement;
        worldContact = origin.add(movement.multiply(untilContact)).add(offset);
        this.incoming = incoming;
        this.surfaceOffset = surfaceOffset;
        this.yaw = player.bodyYaw;
        double contactTime = now + untilContact;
        this.reachable = reachable;
        this.cutTick = (long) Math.floor(contactTime);
        this.startTick = contactTime - BoughParryStroke.PACKET_CONTACT_OFFSET;
        double radians = Math.toRadians(yaw), sin = Math.sin(radians), cos = Math.cos(radians);
        anchor = new Vec3d(-cos * offset.x - sin * offset.z, offset.y, -sin * offset.x + cos * offset.z);
        direction = BoughParryStroke.Sector.at(anchor, BoughStance.TAIL_BLOCK_FRONT).legacyId;
    }

    boolean precedes(BoughProjectileParry other) {
        if (other == null) return true;
        if (reachable != other.reachable) return reachable;
        return startTick < other.startTick || startTick == other.startTick && targetId < other.targetId;
    }

    static boolean flying(ProjectileEntity shot) {
        return airborne(shot) && (flightStep(shot).lengthSquared() > 1e-6
                || shot instanceof AbstractFireballEntity fire && (fire.powerX != 0 || fire.powerY != 0 || fire.powerZ != 0));
    }

    static boolean airborne(ProjectileEntity shot) {
        return !shot.isRemoved() && !(shot instanceof PersistentProjectileEntity arrow
                && ((PersistentProjectileGroundAccessor) arrow).ssca$isEmbedded());
    }

    static Vec3d barrierStep(ProjectileEntity shot) {
        if (!airborne(shot) || shot instanceof FishingBobberEntity
                || shot instanceof EnderPearlEntity || shot instanceof ExperienceBottleEntity
                || shot instanceof AllayFriendMarkerEntity || shot instanceof AllayClearMarkerEntity
                || shot instanceof PersistentProjectileEntity arrow && arrow.isNoClip()
                || shot instanceof ReturningMoonEntity moon && moon.isReturning()
                || shot instanceof FrostThornEntity thorn && thorn.getState() != FrostThornEntity.STATE_FLY) return Vec3d.ZERO;
        Vec3d v = flightStep(shot);
        if (shot instanceof FormSpellStyle.HomingProjectile guided && guided.ssca$isHoming()) {
            v = guided.ssca$guidedVelocity(v);
        }
        return v;
    }

    static Vec3d flightStep(ProjectileEntity shot) {
        if (shot instanceof SpellMeteorEntity meteor) return meteor.nextFlightStep();
        if (shot instanceof FoxFireballEntity fox) return fox.flightStepAfter(0);
        return shot.getVelocity();
    }

    static boolean fastLaunch(ProjectileEntity shot) {
        Vec3d velocity = shot.getVelocity();
        if (velocity.lengthSquared() >= 2.5 * 2.5) return true;
        if (!(shot instanceof AbstractFireballEntity fire)) return false;
        return velocity.add(fire.powerX, fire.powerY, fire.powerZ).multiply(fire.isTouchingWater() ? .8f : .95f)
                .lengthSquared() >= 2.5 * 2.5;
    }

    static boolean inWarningRange(ServerPlayerEntity player, ProjectileEntity shot, Vec3d movement) {
        // A speed-dependent inner range gives a slow arrow and a fast arrow comparable warning time.
        double ticks = WARNING_TICKS + SCAN_INTERVAL;
        double warning = ticks * flightStep(shot).distanceTo(movement);
        Box body = player.getBoundingBox();
        if (shot instanceof FoxFireballEntity fox) body = body.expand(fox.hitRadius());
        else warning += NEAR_PASS * Math.max(player.getWidth() / .6, player.getHeight() / 1.08);
        if (shot instanceof AbstractFireballEntity fire) {
            double acceleration = Math.sqrt(fire.powerX * fire.powerX + fire.powerY * fire.powerY + fire.powerZ * fire.powerZ);
            warning += .5 * acceleration * ticks * (ticks - 1);
        }
        return body.squaredMagnitude(shot.getPos()) <= warning * warning;
    }

    static BoughProjectileParry onEntry(ServerPlayerEntity player, ProjectileEntity shot, Vec3d movement, long now) {
        return forecast(player, shot, movement, now, now);
    }

    boolean needsUpdate(ServerPlayerEntity player, Vec3d step, long now) {
        if (now - warned >= 40 || (now - sampled < SCAN_INTERVAL && now != cutTick)) return false;
        double remaining = Math.max(1, startTick + BoughParryStroke.PACKET_CONTACT_OFFSET - now);
        double tolerance = now == cutTick ? .0001 : .20;
        return Math.abs(MathHelper.wrapDegrees(player.bodyYaw - yaw)) > (now == cutTick ? .01 : 15)
                || movement.squaredDistanceTo(step) * remaining * remaining > tolerance * tolerance
                || origin.add(movement.multiply(now - sampled)).squaredDistanceTo(player.getPos()) > tolerance * tolerance;
    }

    BoughProjectileParry update(ServerPlayerEntity player, ProjectileEntity shot, Vec3d step, long now) {
        if (flightStep(shot).dotProduct(incoming) <= 0) return null;
        return forecast(player, shot, step, warned, now);
    }

    private static BoughProjectileParry forecast(ServerPlayerEntity player, ProjectileEntity shot,
                                                  Vec3d movement, long warned, long now) {
        if (shot instanceof FoxFireballEntity fox) return forecastFox(player, fox, movement, warned, now);
        // Work in the defender's right/up/forward frame. Intersect the swept, gravity-adjusted
        // projectile with an ellipsoid; its actual 3D entry point also drives the client pose.
        double width = player.getWidth() / .6, height = player.getHeight() / 1.08;
        float yaw = player.bodyYaw;
        double radians = Math.toRadians(yaw), sin = Math.sin(radians), cos = Math.cos(radians);
        Vec3d guardCenter = new Vec3d(0, .78 * height, (FRONT_REACH - REAR_REACH) * .5 * width);
        double sx = width * SIDE_REACH / REACH, sy = height * VERTICAL_REACH / REACH, sz = width;
        Vec3d pos = inGuardFrame(shot.getPos().subtract(player.getPos()), sin, cos).subtract(guardCenter).multiply(1 / sx, 1 / sy, 1 / sz);
        double reach = REACH;
        Vec3d worldStep = flightStep(shot);
        Vec3d velocity = inGuardFrame(worldStep, sin, cos);
        Vec3d step = inGuardFrame(movement, sin, cos).multiply(1 / sx, 1 / sy, 1 / sz);
        if (pos.lengthSquared() <= reach * reach) {
            if (now - warned < REACTION || pos.dotProduct(velocity.multiply(1 / sx, 1 / sy, 1 / sz).subtract(step)) >= 0) return null;
            return new BoughProjectileParry(shot.getId(), shot.getPos().subtract(player.getPos()), Vec3d.ZERO, worldStep,
                    player, movement, warned, now, 0, true);
        }
        double gravity = 0, drag = 1;
        Vec3d acceleration = Vec3d.ZERO;
        if (shot instanceof PersistentProjectileEntity arrow) {
            gravity = shot.hasNoGravity() || arrow.isNoClip() ? 0 : .05f;
            drag = shot.isTouchingWater() ? ((PersistentProjectileGroundAccessor) arrow).ssca$dragInWater() : .99f;
        } else if (shot instanceof ThrownEntity thrown) {
            gravity = shot.hasNoGravity() ? 0 : ((ThrownEntityGravityAccessor) thrown).ssca$gravity();
            drag = shot.isTouchingWater() ? .8f : .99f;
        } else if (shot instanceof AbstractFireballEntity fire) {
            // Vanilla small/large fireballs move with v, then set v = (v + power) * drag.
            drag = fire.isTouchingWater() ? .8f : .95f;
            acceleration = inGuardFrame(new Vec3d(fire.powerX, fire.powerY, fire.powerZ), sin, cos);
        }
        Vec3d nearest = null;
        double nearestSquared = NEAR_PASS * NEAR_PASS, nearestTime = 0;
        // Slow tangential shots take longer to cross the outer band. Bound both the initial forecast
        // and movement corrections by the same deadline, measured from the first warning.
        double relativeSpeed = velocity.multiply(1 / sx, 1 / sy, 1 / sz).distanceTo(step);
        int horizon = MathHelper.clamp(MathHelper.ceil(WARNING_TICKS + SCAN_INTERVAL + (NEAR_PASS + 1) / Math.max(.1, relativeSpeed)),
                LOOKAHEAD_TICKS, 40);
        horizon = Math.min(horizon, 40 - (int)(now - warned));
        for (int tick = 0; tick < horizon; tick++) {
            Vec3d travel = velocity.multiply(1 / sx, 1 / sy, 1 / sz).subtract(step);
            double speedSquared = travel.lengthSquared();
            if (speedSquared > 1e-10) {
                double along = -pos.dotProduct(travel) / speedSquared;
                double fraction = MathHelper.clamp(along, 0, 1);
                Vec3d closest = pos.add(travel.multiply(fraction));
                double distanceSquared = closest.lengthSquared();
                if (distanceSquared <= reach * reach) {
                    // First intersection with the reachable sphere on this segment.
                    double perpendicular = Math.max(0, pos.lengthSquared() - along * along * speedSquared);
                    double entry = MathHelper.clamp(along - Math.sqrt(Math.max(0, reach * reach - perpendicular) / speedSquared), 0, 1);
                    if (now - warned + tick + entry < REACTION) return null;
                    Vec3d contact = pos.add(travel.multiply(entry)).multiply(sx, sy, sz).add(guardCenter);
                    return new BoughProjectileParry(shot.getId(), inGuardFrame(contact, sin, cos), Vec3d.ZERO,
                            inGuardFrame(velocity, sin, cos), player, movement, warned, now, tick + entry, true);
                }
                if (along > 0 && distanceSquared < nearestSquared) {
                    nearest = closest;
                    nearestSquared = distanceSquared;
                    nearestTime = tick + fraction;
                }
            }
            pos = pos.add(travel);
            if (acceleration != Vec3d.ZERO) velocity = velocity.add(acceleration);
            velocity = velocity.multiply(drag).subtract(0, gravity, 0);
        }
        if (nearest == null || now - warned + nearestTime < REACTION) return null;
        // Swing towards a near pass outside the blade's reach. Only a reachable cut may remove a projectile.
        Vec3d contact = nearest.multiply(reach / Math.sqrt(nearestSquared)).multiply(sx, sy, sz).add(guardCenter);
        return new BoughProjectileParry(shot.getId(), inGuardFrame(contact, sin, cos), Vec3d.ZERO,
                inGuardFrame(velocity, sin, cos), player, movement, warned, now, nearestTime, false);
    }

    private static BoughProjectileParry forecastFox(ServerPlayerEntity player, FoxFireballEntity fox, Vec3d movement,
                                                    long warned, long now) {
        // This spell checks its centre against the victim's expanded box before piercing or exploding.
        // Meet the visible skin of the flames at that boundary, while the intact orb is still in flight.
        Box contactBox = player.getBoundingBox().offset(player.getPos().negate()).expand(fox.hitRadius());
        Box nearBox = contactBox.expand(NEAR_PASS - REACH);
        Vec3d pos = fox.getPos().subtract(player.getPos());
        double travelled = 0;
        BoughProjectileParry near = null;
        for (int tick = 0; now - warned + tick < 40; tick++) {
            Vec3d velocity = fox.flightStepAfter(travelled);
            Vec3d travel = velocity.subtract(movement);
            if (velocity.lengthSquared() < 1e-8 || travel.dotProduct(contactBox.getCenter().subtract(pos)) <= 0) break;
            Vec3d end = pos.add(travel);
            Vec3d entry = contactBox.contains(pos) ? pos : contactBox.raycast(pos, end).orElse(null);
            boolean reachable = entry != null;
            if (!reachable && near == null) entry = nearBox.raycast(pos, end).orElse(null);
            if (entry != null) {
                double t = tick + MathHelper.clamp(entry.subtract(pos).dotProduct(travel) / travel.lengthSquared(), 0, 1);
                if (now - warned + t < REACTION) {
                    if (reachable) return null;
                } else {
                    Vec3d rim = FoxFireballEntity.leadingEdge(velocity);
                    var plan = new BoughProjectileParry(fox.getId(), entry.add(rim), rim, velocity, player, movement, warned, now, t, reachable);
                    if (reachable) return plan;
                    near = plan;
                }
            }
            travelled += velocity.length();
            pos = end;
        }
        return near;
    }

    // Reflection of the horizontal axes is its own inverse.
    private static Vec3d inGuardFrame(Vec3d v, double sin, double cos) {
        return new Vec3d(-cos * v.x - sin * v.z, v.y, -sin * v.x + cos * v.z);
    }

    /** Returns the part of this tick when the arrow passes closest to the fixed strike position. */
    double cutFraction(ServerPlayerEntity player, ProjectileEntity shot, Vec3d velocity, Vec3d step) {
        Vec3d start = shot.getPos();
        if (velocity.dotProduct(incoming) <= 0) return -1;
        Vec3d toStrike = worldContact.subtract(start).subtract(surfaceOffset);
        double t = MathHelper.clamp(toStrike.dotProduct(velocity) / velocity.lengthSquared(), 0, 1);
        double tolerance = .42 * Math.max(player.getHeight() / 1.08, player.getWidth() / .6);
        if (toStrike.subtract(velocity.multiply(t)).lengthSquared() > tolerance * tolerance) return -1;
        if (shot instanceof FoxFireballEntity fox) {
            Vec3d at = start.add(velocity.multiply(t)).subtract(step.multiply(t));
            Box box = player.getBoundingBox().expand(fox.hitRadius() + 1e-5);
            return box.contains(at) && velocity.subtract(step).dotProduct(box.getCenter().subtract(at)) > 0 ? t : -1;
        }
        double angle = Math.toRadians(player.bodyYaw);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        Vec3d local = inGuardFrame(start.add(velocity.multiply(t)).subtract(player.getPos()).subtract(step.multiply(t)), sin, cos);
        double width = player.getWidth() / .6, height = player.getHeight() / 1.08;
        double x = local.x / (width * SIDE_REACH), y = (local.y / height - .78) / VERTICAL_REACH;
        double z = (local.z / width - (FRONT_REACH - REAR_REACH) * .5) / REACH;
        if (x*x + y*y + z*z > 1.0001) return -1;
        Vec3d travel = inGuardFrame(velocity.subtract(step), sin, cos);
        double radial = x * travel.x / (width * SIDE_REACH) + y * travel.y / (height * VERTICAL_REACH)
                + z * travel.z / (width * REACH);
        return radial <= 1e-6 ? t : -1;
    }

    Vec3d bladeContact(Vec3d center) { return center.add(surfaceOffset); }

    static boolean unobstructed(ServerWorld world, ServerPlayerEntity player, ProjectileEntity shot, Vec3d hit, Vec3d center) {
        Vec3d shoulder = player.getPos().add(0, .78 * player.getHeight() / 1.08, 0);
        if (world.raycast(new RaycastContext(shoulder, hit, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() != HitResult.Type.MISS) return false;
        if (shot instanceof PersistentProjectileEntity arrow && arrow.isNoClip()) return true;
        if (!hit.equals(center) && world.raycast(new RaycastContext(hit, center, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() != HitResult.Type.MISS) return false;
        return clearFlight(world, shot, center);
    }

    static boolean clearFlight(ServerWorld world, ProjectileEntity shot, Vec3d center) {
        Vec3d start = shot.getPos();
        if (world.raycast(new RaycastContext(start, center, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, shot)).getType() != HitResult.Type.MISS) return false;
        return ProjectileUtil.getEntityCollision(world, shot, start, center,
                shot.getBoundingBox().stretch(center.subtract(start)).expand(1), ((BoughProjectileAccessor) shot)::ssca$canHit) == null;
    }
}
