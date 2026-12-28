package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity.Motion;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** One mother's attempt to bring one noisy shell back. Only the head can take or release the egg. */
final class OrcafisEggRetrieval {
    // Stop the swallow clip at its low point, then reverse the same neck movement.
    private static final int CONTACT = 15;
    static final int LIFT_END = 2 * CONTACT;
    private static final int ATTEMPT_TICKS = 12 * 20;
    private static final double CHASE_LAND = .40, CHASE_WATER = .56;
    private static final double RETURN_LAND = .25, RETURN_WATER = .34;
    private static final double GRIP_CLEARANCE = .06;
    private static final double LOWER_HEAD_GAP = .24;
    private static final float GROUND_PITCH = -.18f, LEDGE_PITCH = .35f;
    private static final Vec3d[] LOWERING = new Vec3d[CONTACT + 1];
    private enum Phase { APPROACH, PICK_UP, RETURN, PUT_DOWN, FINISH }

    private final OrcafisNest nest;
    private final OrcafisEntity mother;
    private final ServerPlayerEntity egg;
    private Phase phase = Phase.APPROACH;
    private int ticks;
    private Vec3d bed, returnHeading;
    private int triedBeds;
    private float bedHeading, bedYaw;
    private double surface;

    OrcafisEggRetrieval(OrcafisNest nest, ServerPlayerEntity egg) {
        this.nest = nest;
        this.mother = nest.guardian();
        this.egg = egg;
    }

    static float neckPitch(float tick, float pitch) {
        float t = MathHelper.clamp((Math.min(tick, LIFT_END - tick) - 7) / 8, 0, 1);
        return pitch * t * t * (3 - 2 * t);
    }

    static float swimmingPitch(float tick) {
        // During the dive in the swim loop the unmodified lips pass 1.8 blocks below the feet.
        // Counter the dip with the neck only, leaving the fins and tail on their normal stroke.
        float t = MathHelper.clamp(tick <= 60 ? (tick - 15) / 45 : (95 - tick) / 35, 0, 1);
        return 1.35f * t * t * (3 - 2 * t);
    }

    boolean tick(OrcafisEncounter movement, boolean frozen) {
        if (phase == Phase.FINISH) return mother.motion() == Motion.SWALLOW && mother.motionTick(0) < LIFT_END;
        if (egg.isRemoved() || !egg.isAlive() || egg.isSpectator() || egg.isCreative()
                || egg.getWorld() != mother.getWorld() || ++ticks > ATTEMPT_TICKS) return false;
        OrcafisIncubation state = OrcafisIncubation.KEY.get(egg);
        if (!state.belongsTo(mother) || state.held()) return false;
        boolean carrying = state.carried();
        if (!carrying && (state.locked() || !nest.canCapture(egg) || phase == Phase.RETURN || phase == Phase.PUT_DOWN))
            return false;
        if (frozen) return true;
        if (phase == Phase.APPROACH) {
            if (ticks == 1) movement.planEggRoute(egg.getPos(), false);
            approach(movement);
            return true;
        }
        if (phase == Phase.RETURN) {
            return goHome(movement) && clearCarryPath();
        }
        if (mother.motion() != Motion.SWALLOW) return false;
        int elapsed = (int)mother.motionTick(0);
        if (phase == Phase.PUT_DOWN) return putDown(movement, elapsed);
        if (carrying) {
            // The first four frames of the lift extend the lips another .32 blocks.
            // Back away as the neck rises so a shell beside a bank stays on its side of the bank.
            if (elapsed > CONTACT && elapsed <= CONTACT + 4)
                mother.move(MovementType.SELF, Vec3d.fromPolar(0, mother.getYaw()).multiply(-.11));
            if (mother.getY() < surface && mother.waterAtFeet())
                mother.move(MovementType.SELF, new Vec3d(0, Math.min(.26, surface - mother.getY()), 0));
            if (!clearCarryPath()) return false;
            if (elapsed >= LIFT_END) {
                phase = Phase.RETURN;
                returnHeading = movement.planEggRoute(Vec3d.ofBottomCenter(nest.home()), true);
                mother.begin(Motion.REST);
            }
            return true;
        }
        return pickUp(movement, elapsed);
    }

    private boolean pickUp(OrcafisEncounter movement, int elapsed) {
        if (elapsed < CONTACT) {
            Vec3d delta = egg.getPos().subtract(mother.getPos());
            // A straight rolling shell still moves during the dip. Commit the direction,
            // not the feet, so a sidestep can still evade the last three frames.
            if (elapsed < CONTACT - 3) mother.face(delta, 9);
            Vec3d forward = Vec3d.fromPolar(0, mother.getYaw());
            double gap = delta.dotProduct(forward) - pickupReach(mother.waterAtFeet() ? 0 : MathHelper.clamp(delta.y, 0, 1));
            if (gap > .025 && movement.clearPathTo(egg.getBoundingBox().getCenter())) {
                if (mother.waterAtFeet()) mother.move(MovementType.SELF, forward.multiply(Math.min(CHASE_WATER, gap)));
                else movement.walk(forward, Math.min(CHASE_LAND, gap));
            }
            if (mother.waterAtFeet()) {
                // An unsteered shell keeps sinking while the jaws descend.
                double dy = MathHelper.clamp(egg.getY() - mother.getY(), -.12, .12);
                mother.move(MovementType.SELF, new Vec3d(0, dy, 0));
            }
            return true;
        }
        if (elapsed != CONTACT || !touching(movement, egg.getBoundingBox()) || !clearCarryPath()) return false;
        OrcafisPartEntity head = mother.headPart();
        if (head == null || head.isRemoved() || head.hasPassengers() || egg.hasVehicle()
                || !egg.startRiding(head, true)) return false;
        egg.fallDistance = 0;
        egg.setVelocity(Vec3d.ZERO);
        OrcafisIncubation.KEY.sync(egg);
        mother.playSound(SoundEvents.ENTITY_FOX_BITE, 1.5f, .55f);
        surface = mother.waterAtFeet() ? mother.swimmingSurface() - .05 : mother.getY();
        ticks = 0;
        return true;
    }

    private boolean putDown(OrcafisEncounter movement, int elapsed) {
        // A block or a second egg may have occupied the bed since the head started to lower.
        if (!clearCarryPath() || elapsed >= CONTACT && (!clearBed(bed)
                || !touching(movement, egg.getBoundingBox().offset(bed.subtract(egg.getPos()))))) {
            bed = null;
            phase = Phase.PICK_UP;
            mother.liftEggFrom(elapsed - 1);
            return true;
        }
        if (elapsed < CONTACT) return true;
        egg.setPosition(bed);
        dismount();
        mother.retrieveEgg(null);
        mother.playSound(SoundEvents.ENTITY_TURTLE_LAY_EGG, .8f, .85f);
        phase = Phase.FINISH;
        return true;
    }

    // The rig samples the lip seam at (0, 1.08, 3.20) on level ground and (0, 2.06, 3.78) on a step.
    private double reach(double rise) {
        return MathHelper.lerp(rise, 3.20, 3.78) + OrcafisNest.eggOffset(egg.getWidth());
    }

    double pickupReach(double rise) { return reach(rise) + GRIP_CLEARANCE; }

    boolean canLiftToward(Vec3d outward) {
        // Before it clears a one-block bank the shell moves slightly toward the mother.
        Box pull = egg.getBoundingBox().stretch(outward.multiply(.30)).contract(.001);
        return !egg.getWorld().getBlockCollisions(egg, pull).iterator().hasNext();
    }

    private void approach(OrcafisEncounter movement) {
        Vec3d delta = egg.getPos().subtract(mother.getPos());
        double distance = delta.horizontalLength();
        boolean wet = mother.waterAtFeet();
        float rise = wet ? 0 : MathHelper.clamp((float)delta.y, 0, 1);
        double gap = distance - pickupReach(rise);
        if (gap > LOWER_HEAD_GAP || !movement.clearPathTo(egg.getBoundingBox().getCenter())
                || !wet && (delta.y < -.08 || delta.y > 1.05)) {
            travel(movement, egg.getPos(), delta);
            return;
        }
        Vec3d facing = distance < .01 ? Vec3d.fromPolar(0, mother.getYaw()) : delta.multiply(1, 0, 1).normalize();
        mother.face(facing, 12);
        if (gap < -.04 || wet && Math.abs(delta.y) > .1) {
            // An egg against her feet is behind the jaws. Back up while keeping it in sight.
            mother.idleMotion(wet ? Motion.SWIM : Motion.WALK);
            Vec3d step = facing.multiply(Math.max(-.20, gap));
            if (wet) mother.move(MovementType.SELF, step.add(0, MathHelper.clamp(delta.y, -.18, .18), 0));
            else movement.walk(step, .20);
            return;
        }
        mother.idleMotion(wet ? Motion.SWIM : Motion.REST);
        if (Vec3d.fromPolar(0, mother.getYaw()).dotProduct(facing) > .999) {
            phase = Phase.PICK_UP;
            mother.lowerToEgg(MathHelper.lerp(rise, GROUND_PITCH, LEDGE_PITCH));
        }
    }

    private void travel(OrcafisEncounter movement, Vec3d destination, Vec3d delta) {
        boolean wet = mother.waterAtFeet();
        mother.idleMotion(wet ? Motion.SWIM : Motion.WALK);
        Vec3d before = mother.getPos();
        double speed = wet ? RETURN_WATER : RETURN_LAND;
        if (phase == Phase.APPROACH) {
            speed = wet ? CHASE_WATER : CHASE_LAND;
            double gap = delta.horizontalLength() - pickupReach(wet ? 0 : MathHelper.clamp(delta.y, 0, 1));
            if (gap > LOWER_HEAD_GAP) speed = Math.min(speed, gap);
        }
        // Use the shore navigator but never its burrow fallback with a shell in the jaws.
        movement.followFamily(destination, delta, Math.min(speed, delta.length()), wet);
        if (!wet) OrcafisSounds.tick(mother, Motion.WALK, (int)mother.motionTick(0), mother.squaredDistanceTo(before) > .0001);
    }

    private boolean touching(OrcafisEncounter movement, Box shell) {
        Vec3d mouth = mother.bodyPose().mouth();
        return shell.expand(.04).contains(mouth) && movement.clearPathTo(shell.getCenter())
                && movement.clearAttackLine(mouth, shell.getCenter());
    }

    private boolean clearCarryPath() {
        // The adult's path can be clear while a turn sweeps her jaws through a wall.
        Vec3d center = OrcafisNest.carriedCenter(mother.bodyPose().mouth(), mother.bodyYaw, egg.getWidth());
        return clearCarryPath(egg.getBoundingBox(), center);
    }

    private boolean clearCarryPath(Box shell, Vec3d center) {
        Box path = shell.stretch(center.subtract(shell.getCenter())).contract(.001);
        return egg.getWorld().getWorldBorder().contains(path)
                && !egg.getWorld().getBlockCollisions(egg, path).iterator().hasNext();
    }

    private boolean clearLowering(float yaw) {
        // The sail may be clear of the floor but intersect the shell halfway down.
        // Reuse the local lip curve and check the current egg size and terrain at each candidate.
        Box shell = egg.getBoundingBox();
        for (int tick = 0; tick <= CONTACT; tick++) {
            if (LOWERING[tick] == null) LOWERING[tick] = OrcafisCollisionRig.local(
                    Motion.SWALLOW, tick, neckPitch(tick, GROUND_PITCH)).mouth();
            Vec3d mouth = mother.getPos().add(LOWERING[tick].rotateY(-yaw * MathHelper.RADIANS_PER_DEGREE));
            Vec3d center = OrcafisNest.carriedCenter(mouth, yaw, egg.getWidth());
            if (tick > 0 && !clearCarryPath(shell, center)) return false;
            shell = shell.offset(center.subtract(shell.getCenter()));
        }
        return true;
    }

    private boolean goHome(OrcafisEncounter movement) {
        Vec3d home = Vec3d.ofBottomCenter(nest.home());
        Vec3d delta = home.subtract(mother.getPos());
        // Leave room to lower the head before the jaws reach an overhanging mast.
        if (delta.horizontalLengthSquared() > 2.25 * 2.25 || Math.abs(delta.y) > .25) {
            // Turn toward the first leg of the route, which may point away from the nest.
            if (mother.motion() == Motion.REST && Vec3d.fromPolar(0, mother.getYaw()).dotProduct(returnHeading)
                    < returnHeading.horizontalLength() * .95) {
                mother.face(returnHeading, 12);
                return true;
            }
            travel(movement, home, delta);
            return true;
        }
        mother.idleMotion(Motion.REST);
        if (bed == null) {
            if (triedBeds == 0) bedHeading = mother.getYaw();
            // Search either side of the arrival bearing. If the bed changes mid-dip, continue
            // at the next angle instead of retrying the same obstructed spot.
            while (triedBeds < 16) {
                int i = triedBeds++;
                float yaw = bedHeading + ((i + 1) / 2) * (i % 2 == 0 ? -22.5f : 22.5f);
                Vec3d facing = Vec3d.fromPolar(0, yaw);
                Vec3d candidate = mother.getPos().add(facing.multiply(reach(0))).withAxis(Direction.Axis.Y, home.y);
                if (clearBed(candidate) && movement.clearPathTo(candidate.add(0, egg.getHeight() * .5, 0))
                        && clearLowering(yaw)) {
                    bed = candidate;
                    bedYaw = yaw;
                    break;
                }
            }
            if (bed == null) return false;
        }
        Vec3d toBed = bed.subtract(mother.getPos()).multiply(1, 0, 1);
        mother.face(toBed, 10);
        if (MathHelper.angleBetween(mother.getYaw(), bedYaw) < .1f) {
            phase = Phase.PUT_DOWN;
            mother.lowerToEgg(GROUND_PITCH);
        }
        return true;
    }

    private boolean clearBed(Vec3d at) {
        ServerWorld world = egg.getServerWorld();
        BlockPos floor = BlockPos.ofFloored(at).down();
        if (!world.isChunkLoaded(floor) || !world.getBlockState(floor).isSolidBlock(world, floor)) return false;
        Box space = new Box(at.x - 1.25, at.y, at.z - 1.25, at.x + 1.25, at.y + 3.1, at.z + 1.25);
        return world.getWorldBorder().contains(space) && !world.getBlockCollisions(egg, space).iterator().hasNext()
                && world.getOtherEntities(egg, space, other -> !other.isSpectator()
                && (other instanceof PlayerEntity || other.isCollidable())
                && !(other instanceof OrcafisPartEntity part && part.belongsTo(mother))).isEmpty();
    }

    void release() {
        if (egg.getVehicle() instanceof OrcafisPartEntity part && part.belongsTo(mother)) {
            OrcafisIncubation.KEY.get(egg).dropped();
            dismount();
        }
    }

    private void dismount() {
        egg.stopRiding();
        egg.setVelocity(Vec3d.ZERO);
        egg.fallDistance = 0;
        OrcafisIncubation.KEY.sync(egg);
    }
}
