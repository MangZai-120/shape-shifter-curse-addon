package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisEntity;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Local travel prediction for the one calf invited by its mother. Vanilla still resolves collisions. */
public final class OrcafisHomeSwim {
    private static final double FLANK = 4.5, TRAILING = 7.5;
    public final PlayerEntity calf;
    public final OrcafisEntity mother;
    private final BlockPos home;
    private final int side;
    private final Vec3d[] trail = new Vec3d[48];
    private int newest, count;
    private Vec3d forward;
    private Vec3d lastMother, lastCalf;
    private double cruise, bankY = Double.NaN;
    private float bearing, spacing = 1;
    private int narrow, blocked;

    public OrcafisHomeSwim(PlayerEntity calf, OrcafisEntity mother, BlockPos home) {
        this.calf = calf;
        this.mother = mother;
        this.home = home;
        lastMother = mother.getPos();
        lastCalf = calf.getPos();
        Vec3d course = Vec3d.ofBottomCenter(home).subtract(lastMother).multiply(1, 0, 1);
        forward = course.horizontalLengthSquared() < .01 ? Vec3d.fromPolar(0, mother.getYaw()) : course.normalize();
        bearing = OrcafisBabyRush.heading(forward.x, forward.z);
        Vec3d right = new Vec3d(-forward.z, 0, forward.x);
        side = lastCalf.subtract(lastMother).dotProduct(right) < 0 ? -1 : 1;
        trail[0] = lastMother;
        count = 1;
    }

    public static boolean arrived(PlayerEntity calf, BlockPos home) {
        return calf.squaredDistanceTo(home.getX() + .5, home.getY(), home.getZ() + .5) <= 32 * 32;
    }

    public float bearing() {
        return bearing;
    }

    public boolean finished() {
        return !calf.isAlive() || !mother.isAlive() || mother.isDowned() || !mother.isMotherTo(calf)
                || mother.getWorld() != calf.getWorld() || calf.isSpectator() || calf.isSleeping()
                || calf.isSneaking() || calf.hasVehicle() || calf.isFallFlying() || blocked >= 60
                || calf.squaredDistanceTo(mother) > 24 * 24 || arrived(calf, home)
                || OrcafisBabySkills.rushing(calf) || !OrcafisBabyForm.is(calf) || AbilityUseGuard.blocked(calf);
    }

    // Store only this trip's recent positions. Sample by distance so that pauses,
    // vertical climbs and varying swim speed cannot erase the way around a corner.
    private void recordCourse(Vec3d lead) {
        if (lead.squaredDistanceTo(trail[newest]) < .25) return;
        newest = (newest + 1) % trail.length;
        trail[newest] = lead;
        count = Math.min(count + 1, trail.length);
        // Average several samples so that zigzags between block centres do not swing
        // the swimming lane from side to side.
        Vec3d past = trail[(newest + trail.length - Math.min(count - 1, 4)) % trail.length];
        double dx = lead.x - past.x, dz = lead.z - past.z;
        if (dx * dx + dz * dz > .04) {
            bearing = MathHelper.stepUnwrappedAngleTowards(bearing, OrcafisBabyRush.heading(dx, dz), 14);
            forward = Vec3d.fromPolar(0, bearing);
        }
    }

    private Vec3d behind(Vec3d lead) {
        Vec3d from = lead;
        double remaining = TRAILING;
        for (int i = 0; i < count; i++) {
            Vec3d to = trail[(newest + trail.length - i) % trail.length];
            double length = from.distanceTo(to);
            if (length >= remaining) return from.lerp(to, remaining / length);
            remaining -= length;
            from = to;
        }
        return from;
    }

    void steer() {
        Vec3d lead = mother.getPos(), here = calf.getPos();
        recordCourse(lead);
        Vec3d advance = lead.subtract(lastMother);
        Vec3d flank = lead.add(-forward.z * FLANK * side, 0, forward.x * FLANK * side);
        if (narrow > 0) narrow--;
        // The mother's fluke has its own collision box. Only a blocked lane in the
        // terrain should send the calf behind her or keep it there.
        if (narrow == 0 && (calf.horizontalCollision || calf.age % 4 == 0)) {
            var lane = calf.getBoundingBox().contract(.01).stretch(forward.multiply(2.5))
                    .stretch(flank.x - here.x, 0, flank.z - here.z);
            if (calf.getWorld().getBlockCollisions(calf, lane).iterator().hasNext()) narrow = 20;
        }
        spacing = MathHelper.stepTowards(spacing, narrow > 0 ? 0 : 1, .085f);
        cruise = MathHelper.lerp(.25, cruise, MathHelper.clamp(advance.dotProduct(forward), 0, .45));
        Vec3d goal = flank.subtract(forward);
        if (spacing < 1) goal = behind(lead).lerp(goal, spacing);
        Vec3d delta = goal.subtract(here);
        boolean swimming = calf.isTouchingWater() || calf.getAbilities().flying;
        double dx = forward.x * cruise * spacing + delta.x * .22;
        double dz = forward.z * cruise * spacing + delta.z * .22;
        double scale = Math.min(1, (swimming ? .55 : .34) / Math.max(.001, Math.sqrt(dx * dx + dz * dz)));
        double dy = swimming ? MathHelper.clamp((delta.y - .25) * .24, -.32, .32) : calf.getVelocity().y;
        if (calf.horizontalCollision) {
            if (Double.isNaN(bankY) && calf.isTouchingWater())
                bankY = landing(new Vec3d(dx * scale, 0, dz * scale));
            if (calf.isOnGround() && delta.y > 0) dy = .42;
        }
        // A normal water jump loses its impulse on the first air tick. Continue only
        // the short climb over a verified lip. Vanilla still clips each movement.
        if (!Double.isNaN(bankY)) {
            if (here.y >= bankY || !calf.horizontalCollision) bankY = Double.NaN;
            else dy = Math.min(.35, bankY - here.y);
        }
        calf.setVelocity(dx * scale, dy, dz * scale);
        blocked = here.squaredDistanceTo(lastCalf) < .0001 && delta.horizontalLengthSquared() > 4 ? blocked + 1 : 0;
        lastMother = lead;
        lastCalf = here;
    }

    private double landing(Vec3d step) {
        double line = OrcafisBabyRush.waterline(calf);
        var body = calf.getBoundingBox();
        if (Double.isNaN(line) || line - body.minY > .9) return Double.NaN;
        double top = OrcafisBabyRush.bankTop(calf, body, step);
        if (top <= body.minY || top > Math.ceil(line) + 2 || !crossedBank(top)) return Double.NaN;
        return calf.getWorld().isSpaceEmpty(calf, body.offset(0, top - body.minY, 0).stretch(step))
                ? top : Double.NaN;
    }

    // The mother may already have descended on the far side of a one-block shelf.
    // Only assist at a spot where she actually stood, never at an unrelated wall.
    private boolean crossedBank(double top) {
        for (int i = 0; i < count; i++) {
            Vec3d p = trail[(newest + trail.length - i) % trail.length];
            if (Math.abs(p.y - top) > .25) continue;
            double dx = p.x - calf.getX(), dz = p.z - calf.getZ();
            if (dx * dx + dz * dz <= 1.5 * 1.5) return true;
        }
        return false;
    }
}
