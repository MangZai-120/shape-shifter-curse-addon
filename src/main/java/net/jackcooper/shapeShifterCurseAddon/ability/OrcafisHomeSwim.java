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
    public final PlayerEntity calf;
    private final OrcafisEntity mother;
    private final BlockPos home;
    private final Vec3d forward, side;
    private Vec3d lastMother, lastCalf;
    private double cruise, spacing = 1;
    private int narrow, blocked;

    public OrcafisHomeSwim(PlayerEntity calf, OrcafisEntity mother, BlockPos home) {
        this.calf = calf;
        this.mother = mother;
        this.home = home;
        lastMother = mother.getPos();
        lastCalf = calf.getPos();
        forward = Vec3d.ofBottomCenter(home).subtract(lastMother).multiply(1, 0, 1).normalize();
        Vec3d right = new Vec3d(-forward.z, 0, forward.x);
        side = lastCalf.subtract(lastMother).dotProduct(right) < 0 ? right.negate() : right;
    }

    public static boolean arrived(PlayerEntity calf, BlockPos home) {
        return calf.squaredDistanceTo(home.getX() + .5, home.getY(), home.getZ() + .5) <= 32 * 32;
    }

    public boolean finished() {
        return !calf.isAlive() || !mother.isAlive() || mother.isDowned() || !mother.isMotherTo(calf)
                || mother.getWorld() != calf.getWorld() || calf.isSpectator() || calf.isSleeping()
                || calf.isSneaking() || calf.hasVehicle() || calf.isFallFlying() || blocked >= 60
                || calf.squaredDistanceTo(mother) > 24 * 24 || arrived(calf, home)
                || OrcafisBabySkills.rushing(calf) || !OrcafisBabyForm.is(calf) || AbilityUseGuard.blocked(calf);
    }

    void steer() {
        Vec3d lead = mother.getPos(), here = calf.getPos();
        if (narrow > 0) narrow--;
        // The mother's fluke has its own collision box. Only a blocked lane in the
        // terrain should send the calf behind her or keep it there.
        if (narrow == 0 && (calf.horizontalCollision || calf.age % 4 == 0)) {
            Vec3d flank = lead.add(side.multiply(4.5)).subtract(here);
            var lane = calf.getBoundingBox().contract(.01).stretch(forward.multiply(2.5))
                    .stretch(flank.x, 0, flank.z);
            if (calf.getWorld().getBlockCollisions(calf, lane).iterator().hasNext()) narrow = 20;
        }
        // Keep the starting side even when the mother turns to round an obstacle.
        // Tuck in behind her in a narrow passage and fan back out gradually.
        spacing = MathHelper.lerp(.16, spacing, narrow > 0 ? 0 : 1);
        cruise = MathHelper.lerp(.25, cruise, MathHelper.clamp(lead.subtract(lastMother).dotProduct(forward), 0, .45));
        Vec3d delta = lead.add(side.multiply(4.5 * spacing)).subtract(forward.multiply(7.5 - 6.5 * spacing)).subtract(here);
        boolean swimming = calf.isTouchingWater() || calf.getAbilities().flying;
        double dx = forward.x * cruise + delta.x * .22;
        double dz = forward.z * cruise + delta.z * .22;
        double scale = Math.min(1, (swimming ? .55 : .34) / Math.max(.001, Math.sqrt(dx * dx + dz * dz)));
        double dy = swimming ? MathHelper.clamp((delta.y - .25) * .24, -.32, .32) : calf.getVelocity().y;
        if (calf.horizontalCollision && (calf.isOnGround() || swimming && delta.y > .45)) dy = .42;
        calf.setVelocity(dx * scale, dy, dz * scale);
        blocked = here.squaredDistanceTo(lastCalf) < .0001 && delta.horizontalLengthSquared() > 4 ? blocked + 1 : 0;
        lastMother = lead;
        lastCalf = here;
    }
}
