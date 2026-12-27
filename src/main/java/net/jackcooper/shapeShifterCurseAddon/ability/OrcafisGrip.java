package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisBabyHitboxes;
import net.jackcooper.shapeShifterCurseAddon.entity.RegAddonEntities;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.Saddleable;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.mob.AmbientEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Vec3d;

/** One selected bite per attempt. A successful catch stays exempt from this rush's ram even after release. */
final class OrcafisGrip {
    private static final Set<UUID> HELD = new HashSet<>();
    private enum Phase { WINDUP, CARRYING, RELEASED, EARNED }

    final MobEntity target;
    private Phase phase = Phase.WINDUP;
    private Vec3d last;
    private int ticks;
    private int stationary;
    private double distance;
    private boolean steady;

    private OrcafisGrip(MobEntity target) {
        this.target = target;
    }

    static OrcafisGrip prepare(ServerPlayerEntity owner, LivingEntity target) {
        if (target instanceof MobEntity mob && OrcafisBabyRush.inWater(owner)
                && FormPerks.has(owner, FormPerks.GRIP) && !HELD.contains(mob.getUuid()) && eligible(owner, mob)) {
            return new OrcafisGrip(mob);
        }
        return null;
    }

    private static boolean eligible(ServerPlayerEntity owner, MobEntity mob) {
        if (!(mob instanceof Monster || mob instanceof AnimalEntity || mob instanceof WaterCreatureEntity
                || mob instanceof AmbientEntity) || mob.hasVehicle() || mob.hasPassengers() || mob.noClip
                || mob instanceof Tameable pet && pet.getOwnerUuid() != null
                || mob instanceof TameableEntity pet && pet.isTamed()
                || mob instanceof AbstractHorseEntity horse && horse.isTame()
                || mob instanceof Saddleable mount && mount.isSaddled()
                || owner.isTeammate(mob) || mob.getType().isIn(RegAddonEntities.PULL_IMMUNE)
                || VortexChargeManager.getMovementForceScale(mob) <= 0) return false;
        Box box = mob.getBoundingBox();
        return Math.max(box.getXLength(), box.getZLength()) <= 1.4 && box.getYLength() <= 2.2f;
    }

    boolean pending() { return phase == Phase.WINDUP; }
    boolean carrying() { return phase == Phase.CARRYING; }
    boolean earned() { return phase == Phase.EARNED; }

    private boolean valid(ServerPlayerEntity owner) {
        return OrcafisBabyRush.inWater(owner) && FormPerks.has(owner, FormPerks.GRIP)
                && OrcafisBabyCombat.enemy(owner, target) && eligible(owner, target)
                && LineOfSightUtils.hasLineOfSight(owner.getWorld(), owner, target);
    }

    // Acquire only after the ordinary bite has actually dealt damage. Another player may have bitten first.
    boolean catchPrey(ServerPlayerEntity owner) {
        if (!owner.getMainHandStack().isEmpty() || !OrcafisBabyCombat.inBiteRange(owner, target)
                || !valid(owner) || !HELD.add(target.getUuid())) return false;
        phase = Phase.CARRYING;
        steady = FormPerks.has(owner, FormPerks.STEADY_JAW);
        last = target.getPos();
        target.getNavigation().stop();
        target.setVelocity(Vec3d.ZERO);
        target.velocityModified = true;
        return true;
    }

    void release() {
        if (!carrying()) return;
        HELD.remove(target.getUuid());
        phase = Phase.RELEASED;
    }

    void carry(ServerPlayerEntity owner, Vec3d step) {
        int maxTicks = steady ? 30 : 20;
        double maxDistance = steady ? 5 : 3;
        if (owner.horizontalCollision || target.horizontalCollision || target.squaredDistanceTo(last) > 1
                || !valid(owner)) {
            release();
            return;
        }
        // The first step while braking can be slower than the ram's 0.04 block threshold.
        if (step.lengthSquared() >= 1e-6) {
            stationary = 0;
            Box[] parts = OrcafisBabyTargets.parts(owner);
            if (parts == null || !pull(owner, parts[OrcafisBabyHitboxes.HEAD].getCenter(),
                    Math.min(maxDistance - distance, step.length() * 1.25))) {
                release();
                return;
            }
        } else if (++stationary > 2 || owner.getWorld().getBlockCollisions(owner, owner.getBoundingBox().expand(.05, 0, .05))
                .iterator().hasNext()) {
            release();
            return;
        }
        // Count continuous server-side carrying, not the number of movement packets.
        // An isolated network gap adds no distance. A blocked pull always releases above.
        if (++ticks < maxTicks && distance < maxDistance - 1e-6) return;
        release();
        if (steady && distance > 0 && FormPerks.has(owner, FormPerks.PURSUIT)) {
            phase = Phase.EARNED;
            owner.sendMessage(Text.translatable("message.ssc_addon.orca.pursuit_ready"), true);
        }
    }

    private boolean pull(ServerPlayerEntity owner, Vec3d head, double limit) {
        ServerWorld world = owner.getServerWorld();
        Box box = target.getBoundingBox();
        Vec3d toHead = head.subtract(box.getCenter());
        if (toHead.lengthSquared() < 1e-6) return true;
        Vec3d pull = toHead.multiply(Math.min(1, limit / toHead.length()));
        Vec3d from = target.getPos();
        Box path = box.stretch(pull);
        if (path.minY < world.getBottomY() || path.maxY > world.getTopY() || !world.getWorldBorder().contains(path)
                || !loaded(world, path) || DomainManager.blocksCrossBoundary(world, from, from.add(pull))) return false;
        // Resolve the prey's own collider, including low ceilings and corners. Never mount or teleport it.
        target.setVelocity(Vec3d.ZERO);
        target.velocityModified = true;
        target.fallDistance = 0;
        target.move(MovementType.SELF, pull);
        last = target.getPos();
        Vec3d moved = last.subtract(from);
        if (!target.isAlive() || target.isRemoved() || target.getWorld() != world
                || moved.squaredDistanceTo(pull) > 1e-8 || !LineOfSightUtils.hasLineOfSight(world, owner, target)) return false;
        distance += moved.length();
        return true;
    }

    private static boolean loaded(ServerWorld world, Box path) {
        int maxX = ChunkSectionPos.getSectionCoord(path.maxX), maxZ = ChunkSectionPos.getSectionCoord(path.maxZ);
        for (int x = ChunkSectionPos.getSectionCoord(path.minX); x <= maxX; x++) {
            for (int z = ChunkSectionPos.getSectionCoord(path.minZ); z <= maxZ; z++) {
                if (!world.getChunkManager().isChunkLoaded(x, z)) return false;
            }
        }
        return true;
    }
}
