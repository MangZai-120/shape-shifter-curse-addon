package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.List;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisBabyHitboxes;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.mixin.player.PlayerMovementAccessor;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.jackcooper.shapeShifterCurseAddon.spell.pocket.PocketSpaceManager;
import net.jackcooper.shapeShifterCurseAddon.util.Knockback;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldEvents;

/** Vanilla travel handles collision and prediction. Contact is measured only on the server, from actual movement. */
final class OrcafisBabyRush {
    private enum Surface { WATER, LAVA, LAND, AIR, BLOCKED }
    private static final double RAM_RADIUS = .62;
    private static final double RAM_SIDE_REACH = .25;
    private static final double RAM_HEIGHT_RADIUS = .46;
    private static final double MAX_STEP = 1.05;
    private static final int WEB_RECOVERY_TICKS = 4;
    private final boolean foldFin, current;
    private Vec3d steeringPosition, brakeEntry;
    private double recoverySpeed;
    private int currentUntil;
    private Vec3d last;
    private Vec3d step = Vec3d.ZERO;
    private Vec3d drive = Vec3d.ZERO, bankContact = Vec3d.ZERO;
    private double wallX, wallZ;
    private float course = Float.NaN;
    private int airborne;
    private int still;
    private int webRecovery;
    private int lastMovePackets;
    private int lastTeleportId;

    OrcafisBabyRush(PlayerEntity p) {
        last = p.getPos();
        foldFin = FormPerks.has(p, FormPerks.FOLD_FIN);
        current = FormPerks.has(p, FormPerks.CURRENT);
        if (p instanceof ServerPlayerEntity player) {
            PlayerMovementAccessor movement = (PlayerMovementAccessor)player.networkHandler;
            lastMovePackets = movement.ssca$getMovePacketsCount();
            lastTeleportId = movement.ssca$getRequestedTeleportId();
        }
    }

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

    static boolean inWater(PlayerEntity p) {
        return terrain(p) == Surface.WATER;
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

    /** Only the top cell has a free surface. A full-height fluid continues into the next cell. */
    static double waterline(PlayerEntity p) {
        BlockPos cell = p.getBlockPos();
        FluidState water = p.getWorld().getFluidState(cell);
        if (!water.isIn(FluidTags.WATER)) {
            cell = cell.down();
            water = p.getWorld().getFluidState(cell);
        }
        if (!water.isIn(FluidTags.WATER)) return Double.NaN;
        float height = water.getHeight(p.getWorld(), cell);
        return height < 1 ? cell.getY() + (double)height : Double.NaN;
    }

    static void swim(PlayerEntity p, int vertical) {
        Vec3d v = p.getVelocity();
        if (p.getWorld().getBlockState(p.getBlockPos()).isOf(Blocks.BUBBLE_COLUMN)) return;
        if (p.horizontalCollision && vertical > 0 && !p.isSubmergedInWater()) return;
        double y = depthSpeed(v.y, vertical, .22);
        if (y != v.y) p.setVelocity(v.x, y, v.z);
    }

    private static double depthSpeed(double current, int vertical, double speed) {
        // Vanilla already applied a small jump/sneak impulse. Let the fins coast briefly on release.
        if (vertical == 0 && Math.abs(current) < .02) return 0;
        return MathHelper.lerp(.36, current, vertical * speed);
    }

    static float heading(double dx, double dz) {
        return (float)Math.toDegrees(Math.atan2(-dx, dz));
    }

    boolean hitCobweb(PlayerEntity player, BlockPos pos, BlockState state) {
        if (!player.canModifyBlocks()) return false;
        if (player instanceof ServerPlayerEntity serverPlayer) {
            var world = serverPlayer.getServerWorld();
            if (!world.canPlayerModifyAt(serverPlayer, pos) || !PocketSpaceManager.canChangeBlock(world, pos)) return false;
            // The collision walker reuses a mutable position. Listeners may retain it.
            BlockPos web = pos.toImmutable();
            if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, serverPlayer, web, state, null)) {
                PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(world, serverPlayer, web, state, null);
                return false;
            }
            if (world.getBlockState(web) != state || !world.breakBlock(web, false, serverPlayer)) return false;
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(world, serverPlayer, web, state, null);
        }
        // Several cells can touch the calf at once. Break each one, but apply a single speed dip.
        if (webRecovery == 0) webRecovery = WEB_RECOVERY_TICKS;
        return true;
    }

    // Use the movement vanilla actually allowed, including the last step before the key was released.
    // Only the two headings count. Turning the camera or weaving left and right earns no extra angle.
    private void brakeTurn(PlayerEntity p, boolean water, boolean braking, int age) {
        Vec3d previous = steeringPosition;
        steeringPosition = water ? p.getPos() : null;
        if (!water || previous == null || p.horizontalCollision) {
            brakeEntry = null;
            currentUntil = 0;
            return;
        }
        if (!braking && brakeEntry == null) return;
        Vec3d moved = p.getPos().subtract(previous);
        if (moved.lengthSquared() > 4 || moved.horizontalLengthSquared() < .0016) {
            brakeEntry = null;
        } else if (braking) {
            if (brakeEntry == null) brakeEntry = moved.multiply(1, 0, 1);
        } else {
            double entrySpeed = brakeEntry.horizontalLength();
            if (brakeEntry.dotProduct(moved) <= 1e-6 * entrySpeed * moved.horizontalLength()) {
                recoverySpeed = entrySpeed;
                currentUntil = age + 10;
            }
            brakeEntry = null;
        }
        if (braking) currentUntil = 0;
    }

    Vec3d steer(PlayerEntity p, Vec3d input, int age, int vertical, boolean closingJaws) {
        Surface surface = surface(p);
        boolean water = surface == Surface.WATER;
        if (current) brakeTurn(p, water, input.z < 0, age);
        if (surface == Surface.BLOCKED) return input;
        Vec3d v = p.getVelocity();
        double speed = surface == Surface.WATER ? .81 : surface == Surface.LAVA ? .71 : .59;
        if (EvolutionTalents.isActive(p, "orca_tide")) speed *= 1.13;
        float ramp = Math.min(1, age / 18f);
        speed *= .35 + .65 * ramp;
        if (input.z < 0) speed *= .32;
        float yaw = p.getYaw() - (float)input.x * 25;
        // A collision can zero one or both velocity components. It must not reset the turn limit.
        if (!Float.isNaN(course)) {
            int brakeLimit = water && foldFin ? 18 : 12;
            float limit = surface == Surface.AIR ? 3 : MathHelper.lerp(ramp, 16, input.z < 0 ? brakeLimit : 6);
            yaw = course + MathHelper.clamp(MathHelper.wrapDegrees(yaw - course), -limit, limit);
        }
        course = MathHelper.wrapDegrees(yaw);
        Vec3d forward = Vec3d.fromPolar(0, course);
        double y = v.y;
        double line = Double.NaN;
        if (surface == Surface.WATER) {
            line = waterline(p);
            double depth = line - p.getY();
            if (vertical >= 0 && depth <= .9) {
                y = MathHelper.lerp(.72, y, MathHelper.clamp((depth - .14) * .55, -.14, .36));
            } else {
                y = depthSpeed(y, vertical, .39);
            }
            p.fallDistance = 0;
        } else if (surface == Surface.LAVA) {
            BlockPos cell = p.getBlockPos();
            FluidState liquid = p.getWorld().getFluidState(cell);
            if (liquid.isEmpty()) {
                cell = cell.down();
                liquid = p.getWorld().getFluidState(cell);
            }
            if (!liquid.isEmpty()) {
                // FlowableFluid reports 1 when the column continues above this cell.
                // Hold lift through internal boundaries, easing off only at the free surface.
                float height = liquid.getHeight(p.getWorld(), cell);
                double lift = height >= 1 ? .48 : MathHelper.clamp((cell.getY() + (double)height - p.getY() - .14) * .55, -.14, .48);
                y = MathHelper.lerp(.72, y, lift);
            }
            p.fallDistance = 0;
        }
        double thrust = surface == Surface.AIR ? .10 : surface == Surface.WATER ? .28 : .53;
        double next = MathHelper.lerp(thrust, v.horizontalLength(), speed);
        // Stronger thrust against water drag must not raise cruising speed or cap the ordinary launch ramp.
        if (water && age < currentUntil && next < recoverySpeed && v.horizontalLength() < speed)
            next = Math.min(recoverySpeed, MathHelper.lerp(.56, v.horizontalLength(), speed));
        if (water && closingJaws) next = Math.min(next, speed * .20);
        if (webRecovery > 0) {
            if (webRecovery == WEB_RECOVERY_TICKS) next *= .85;
            webRecovery--;
        }
        Vec3d velocity = new Vec3d(forward.x * next, y, forward.z * next);
        drive = velocity;
        bankContact = Vec3d.ZERO;
        if (surface == Surface.WATER) velocity = approachBank(p, velocity, vertical < 0 ? Double.NaN : line);
        p.setVelocity(velocity);
        // Consume steering once. Vanilla still resolves drag, steps and collisions.
        return Vec3d.ZERO;
    }

    static double bankTop(PlayerEntity p, Box body, Vec3d forward) {
        double top = body.minY;
        for (var obstacle : p.getWorld().getBlockCollisions(p, body.stretch(forward))) {
            top = Math.max(top, obstacle.getMax(Direction.Axis.Y));
        }
        return top;
    }

    private Vec3d approachBank(PlayerEntity p, Vec3d velocity, double line) {
        Box body = p.getBoundingBox();
        Vec3d forward = velocity.multiply(1, 0, 1);
        Vec3d allowed = Entity.adjustMovementForCollisions(p, forward, body, p.getWorld(), List.of());
        if (allowed.squaredDistanceTo(forward) < 1.0e-12) return velocity;

        // The feet ride slightly below the surface. Measure the bank against the waterline.
        if (line - body.minY <= .9) {
            double top = bankTop(p, body, forward);
            double rise = top - body.minY;
            if (rise > 0 && rise <= 1 && top - line < 1
                    && p.getWorld().isSpaceEmpty(p, body.offset(0, rise, 0).stretch(forward))) {
                // Resolve just the lift now, leaving horizontal movement and drag to vanilla.
                p.move(MovementType.SELF, new Vec3d(0, rise, 0));
                return forward;
            }
        }

        // Stop at the first obstructed axis instead of sliding sideways or triggering the
        // vanilla climb-out impulse. Vertical swim input stays available at a submerged wall.
        bankContact = new Vec3d(Math.abs(allowed.x - forward.x) > 1e-7 ? forward.x : 0, 0,
                Math.abs(allowed.z - forward.z) > 1e-7 ? forward.z : 0);
        double fraction = 1;
        if (Math.abs(forward.x) > 1.0e-7) fraction = Math.min(fraction, allowed.x / forward.x);
        if (Math.abs(forward.z) > 1.0e-7) fraction = Math.min(fraction, allowed.z / forward.z);
        return velocity.multiply(fraction, 1, fraction);
    }

    /** Sample after vanilla has resolved steps and zeroed the blocked velocity components. */
    Vec3d pollWallImpact(PlayerEntity player) {
        double x = bankContact.x, z = bankContact.z;
        if (player.horizontalCollision && bankContact == Vec3d.ZERO) {
            Vec3d velocity = player.getVelocity();
            if (velocity.x == 0) x = drive.x;
            if (velocity.z == 0) z = drive.z;
        }
        // Keep sliding along the same face quiet, but allow a new impact at a corner.
        double hitX = x * wallX > 0 ? 0 : x;
        double hitZ = z * wallZ > 0 ? 0 : z;
        wallX = x;
        wallZ = z;
        if (hitX * hitX + hitZ * hitZ < .025 * .025) return Vec3d.ZERO;
        return new Vec3d(hitX, 0, hitZ);
    }

    Vec3d step() { return step; }

    boolean teleported(ServerPlayerEntity p) {
        return ((PlayerMovementAccessor)p.networkHandler).ssca$getRequestedTeleportId() != lastTeleportId;
    }

    boolean advance(ServerPlayerEntity p, LivingEntity reserved) {
        Surface surface = surface(p);
        if (surface == Surface.BLOCKED) return false;
        if (surface != Surface.AIR) airborne = 0;
        else if (++airborne > 12) return false;
        Vec3d before = last;
        last = p.getPos();
        Vec3d change = last.subtract(before);
        step = change;
        PlayerMovementAccessor movement = (PlayerMovementAccessor)p.networkHandler;
        int movePackets = movement.ssca$getMovePacketsCount();
        int teleportId = movement.ssca$getRequestedTeleportId();
        int packets = movePackets - lastMovePackets;
        boolean teleported = teleportId != lastTeleportId;
        lastMovePackets = movePackets;
        lastTeleportId = teleportId;
        // A portal, a recall or a server correction must never sweep the intervening space.
        if (change.lengthSquared() > 4) {
            step = Vec3d.ZERO;
            // After a server stall, several client moves can arrive without any idle server ticks.
            // Resume only at the new position, without sweeping damage across the missing path.
            double catchUp = Math.min(10, packets) * MAX_STEP;
            still = 0;
            return !teleported && packets > 1 && change.lengthSquared() <= catchUp * catchUp;
        }
        boolean water = surface == Surface.WATER;
        double horizontal = change.horizontalLength();
        double speed = Math.min(MAX_STEP, water ? change.length() : horizontal);
        if (speed < .04) {
            if (Math.abs(change.y) > .04 && surface == Surface.LAVA) {
                still = 0;
                return true;
            }
            if (++still >= (p.getFirstPassenger() instanceof PlayerEntity ? 40 : 14)) {
                // A head-on stop can outlast the turn limit. The server may stop receiving
                // movement packets at the wall, so horizontalCollision alone is unreliable.
                Box sides = p.getBoundingBox().expand(.05, 0, .05);
                if (!p.getWorld().getBlockCollisions(p, sides).iterator().hasNext()) return false;
                still = 0;
            }
            return true;
        }
        still = 0;
        if (horizontal >= .04) p.bodyYaw = heading(change.x, change.z);
        if (p.age % 16 == 0 && (surface == Surface.WATER || surface == Surface.LAVA)) {
            AddonSoundRange.playIncludingSource(p, surface == Surface.WATER
                    ? SoundEvents.ENTITY_BOAT_PADDLE_WATER : SoundEvents.BLOCK_LAVA_POP, .5f, 1.35f);
        }
        boolean ram = EvolutionTalents.isActive(p, "orca_ram");
        // The chest rides partly below the waterline. Keep the top of the land sweep.
        double height = water ? .32 : .45;
        double radiusY = water ? RAM_HEIGHT_RADIUS + .13 : RAM_HEIGHT_RADIUS;
        Vec3d start = before.add(0, height, 0);
        Vec3d dir = horizontal < .04 ? Vec3d.fromPolar(0, p.bodyYaw) : new Vec3d(change.x, 0, change.z).normalize();
        Vec3d end = last.add(0, height, 0).add(dir.multiply(.65));
        // Offset the two sides perpendicular to travel, keeping the nose and rear at the old reach.
        Vec3d side = new Vec3d(dir.z * RAM_SIDE_REACH, 0, -dir.x * RAM_SIDE_REACH);
        Box path = new Box(start, end).expand(RAM_RADIUS + Math.abs(side.x), radiusY,
                RAM_RADIUS + Math.abs(side.z));
        // Swimming stretches the neck well ahead of the player's feet. Include the
        // actual forward segments in the same query so overlapping boxes hit only once.
        Box[] parts = water ? OrcafisBabyTargets.parts(p) : null;
        if (parts != null) {
            Box front = parts[OrcafisBabyHitboxes.HEAD].union(parts[OrcafisBabyHitboxes.NECK])
                    .union(parts[OrcafisBabyHitboxes.CHEST]);
            path = path.union(front.stretch(-change.x, -change.y, -change.z));
        }
        Entity impact = null;
        for (Entity target : p.getServerWorld().getOtherEntities(p, path,
                t -> t != reserved && (t instanceof ServerPlayerEntity other && OrcafisBabySkills.rushing(other)
                        || canHit(p, t, ram)))) {
            Box box = target.getBoundingBox().expand(RAM_RADIUS, radiusY, RAM_RADIUS);
            if (!touches(box, start, end) && !touches(box, start.add(side), end.add(side))
                    && !touches(box, start.subtract(side), end.subtract(side))
                    && !(target instanceof LivingEntity && parts != null && touchesFront(parts, target.getBoundingBox(), change))) continue;
            if (!LineOfSightUtils.hasLineOfSight(p.getWorld(), p, target)) continue;
            if (target instanceof ServerPlayerEntity other && OrcafisBabySkills.rushing(other)) {
                if (OrcafisBabySkills.clash(p, this, other)) return false;
                if (!canHit(p, other, ram)) continue;
            }
            if (target instanceof BoatEntity boat) {
                // Vanilla breaks boats above 40 wobble (10 per damage) and handles cargo and dismounts.
                if (!boat.damage(p.getDamageSources().playerAttack(p), 5f) || !boat.isRemoved()) continue;
                Block wood = boat.getVariant().getBaseBlock();
                p.getServerWorld().syncWorldEvent(WorldEvents.BLOCK_BROKEN, boat.getBlockPos(),
                        Block.getRawIdFromState(wood.getDefaultState()));
            } else if (target instanceof LivingEntity e) {
                if (!ramDamage(p, e, speed)) continue;
                if (horizontal < .04) {
                    Knockback.add(e, 0, MathHelper.clamp(change.y, -.45, .45), 0);
                } else {
                    e.takeKnockback(.30 + 1.40 * speed, -dir.x, -dir.z);
                    e.velocityModified = true;
                }
                p.getServerWorld().spawnParticles(ParticleTypes.CRIT, e.getX(), e.getBodyY(.5), e.getZ(), 9, .22, .2, .22, .08);
                AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_GOAT_RAM_IMPACT, .82f, .87f);
                if (surface == Surface.LAND && !e.isAlive()) OrcafisBabySkills.tryPlayLandRam(p);
            }
            if (impact == null || p.squaredDistanceTo(target) < p.squaredDistanceTo(impact)) impact = target;
        }
        if (impact != null) {
            double dx = impact.getX() - last.x, dz = impact.getZ() - last.z;
            float yaw = dx * dx + dz * dz < .01 ? p.bodyYaw : heading(dx, dz);
            OrcafisBabySkills.sendImpact(p, yaw, speed);
        }
        return true;
    }

    private static boolean canHit(ServerPlayerEntity p, Entity target, boolean ram) {
        if (target instanceof BoatEntity boat) return boat.canHit() && !p.isConnectedThroughVehicle(boat);
        // Skip the stronger-hit difference window so rising speed cannot trigger knockback every tick.
        return ram && target instanceof LivingEntity e && e.timeUntilRegen <= 10 && OrcafisBabyCombat.enemy(p, e);
    }

    private static boolean ramDamage(ServerPlayerEntity p, LivingEntity target, double speed) {
        return target.damage(p.getDamageSources().playerAttack(p), (float)(3 + speed * 9));
    }

    boolean rebound(ServerPlayerEntity p, ServerPlayerEntity other, OrcafisBabyRush incoming) {
        // Server player ticks run in sequence. Use the other's pending displacement or its just-sampled step.
        Vec3d motion = other.getPos().subtract(incoming.last);
        if (motion.lengthSquared() == 0) motion = incoming.step;
        double a = step.horizontalLength(), b = motion.horizontalLength();
        if (a < .04 || b < .04 || motion.lengthSquared() > 4) return false;
        Vec3d forward = step.multiply(1, 0, 1).normalize();
        Vec3d opposite = motion.multiply(1, 0, 1).normalize();
        Vec3d axis = other.getPos().subtract(motion).subtract(last.subtract(step)).multiply(1, 0, 1).normalize();
        if (forward.dotProduct(opposite) > -.5 || forward.dotProduct(axis) < .5
                || opposite.dotProduct(axis) > -.5) return false;

        // Both riders recoil even without Ram. Ordinary PvP, ally and Waveguard rules still govern damage.
        if (canHit(p, other, EvolutionTalents.isActive(p, "orca_ram"))) {
            ramDamage(p, other, Math.min(1.05, terrain(p) == Surface.WATER ? step.length() : a));
        }
        if (canHit(other, p, EvolutionTalents.isActive(other, "orca_ram"))) {
            ramDamage(other, p, Math.min(1.05, terrain(other) == Surface.WATER ? motion.length() : b));
        }
        double power = MathHelper.clamp((a + b) * .75, .45, 1.15);
        recoil(p, axis, power);
        recoil(other, axis.negate(), power);
        AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_GOAT_RAM_IMPACT, .9f, .82f);
        return true;
    }

    private static void recoil(ServerPlayerEntity player, Vec3d toward, double power) {
        if (!player.isAlive()) return;
        player.setVelocity(-toward.x * power, .22, -toward.z * power);
        player.velocityModified = true;
        OrcafisBabySkills.sendImpact(player, heading(toward.x, toward.z), power);
    }

    private static boolean touchesFront(Box[] parts, Box target, Vec3d change) {
        for (int i = OrcafisBabyHitboxes.HEAD; i <= OrcafisBabyHitboxes.CHEST; i++) {
            Box part = parts[i];
            if (target.intersects(part)) return true;
            Vec3d center = part.getCenter();
            Box expanded = target.expand(part.getXLength() * .5, part.getYLength() * .5, part.getZLength() * .5);
            if (touches(expanded, center.subtract(change), center)) return true;
        }
        return false;
    }

    private static boolean touches(Box box, Vec3d start, Vec3d end) {
        return box.contains(start) || box.raycast(start, end).isPresent();
    }
}
