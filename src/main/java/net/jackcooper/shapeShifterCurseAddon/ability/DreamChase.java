package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.DreamSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/** Only the outward pass moves the player. The echo retraces the actual, possibly shortened, segment. */
final class DreamChase {
    private static final String ID = "ssc_addon:" + FormSkillLoadout.DREAM_CHASE;
    private final DreamSpirit spirit;
    private final ServerPlayerEntity player;
    private final long cast;
    private final Vec3d direction, origin;
    private final double halfHeight;
    private final Set<UUID> struck = new HashSet<>();
    private final Map<LivingEntity, Integer> bites = new HashMap<>();
    private Vec3d feet;
    private DreamSync.Echo echo;
    private int steps, caught;
    private boolean returnedHit;

    private DreamChase(DreamSpirit spirit) {
        this.spirit = spirit;
        player = spirit.owner;
        cast = SkillCooldowns.currentCastId(player, ID);
        origin = feet = player.getPos();
        halfHeight = player.getHeight() * .5;
        direction = player.getRotationVector().normalize();
    }

    static @Nullable DreamChase start(DreamSpirit spirit) {
        var p = spirit.owner;
        if (p.hasPassengers() || SandSkills.rooted(p) || !SkillCooldowns.begin(p, ID)) return null;
        var dash = new DreamChase(spirit);
        SkillCooldowns.released(p, ID, dash.cast);
        AddonSoundRange.playIncludingSource(p, SoundEvents.ENTITY_ALLAY_ITEM_GIVEN, .8f, 1.45f);
        return dash;
    }

    boolean moving() { return echo == null; }

    @Nullable DreamSync.Echo echo() { return echo; }

    void finish() {
        SkillCooldowns.ended(player, ID, cast);
    }

    boolean tick() {
        if (SkillCooldowns.currentCastId(player, ID) != cast) return false;
        if (moving()) return outward();
        long elapsed = spirit.world.getTime() - echo.departure();
        if (elapsed <= 0) return true;
        if (elapsed > echo.ticks()) return false;
        Vec3d from = echo.at(elapsed - 1), to = echo.at(elapsed);
        if (!spirit.clearLine(from, to)) {
            releaseBites();
            return false;
        }
        pass(from, to, false);
        if (elapsed < echo.ticks()) return true;
        releaseBites();
        return false;
    }

    private boolean outward() {
        if (player.hasVehicle() || player.hasPassengers() || player.isSleeping() || SandSkills.rooted(player)
                || AbilityUseGuard.fullyControlled(player) || player.squaredDistanceTo(feet) > 2.25) return false;
        Vec3d from = feet.add(0, halfHeight, 0);
        Vec3d next = advance(from);
        boolean stopped = next.squaredDistanceTo(feet) < .999999;
        feet = next;
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0;
        player.networkHandler.requestTeleport(feet.x, feet.y, feet.z, player.getYaw(), player.getPitch(),
                Set.of(PositionFlag.X_ROT, PositionFlag.Y_ROT));
        Vec3d to = feet.add(0, halfHeight, 0);
        pass(from, to, true);
        steps++;
        if (!stopped && steps < 7) return true;
        if (feet.squaredDistanceTo(origin) < 1e-6) return false;
        echo = new DreamSync.Echo(to, origin.add(0, halfHeight, 0), spirit.world.getTime() + 20);
        spirit.changed();
        return true;
    }

    // Sweep the whole body. Axis-by-axis sliding would let a diagonal dash round a corner.
    private Vec3d advance(Vec3d from) {
        var world = spirit.world;
        Vec3d end = from.add(direction);
        if (!world.isChunkLoaded(BlockPos.ofFloored(end))) return feet;
        var body = player.getBoundingBox().offset(feet.subtract(player.getPos()));
        double halfWidth = player.getWidth() * .5;
        double distance = 1;
        for (var shape : world.getBlockCollisions(player, body.stretch(direction))) {
            for (var obstacle : shape.getBoundingBoxes()) {
                Box expanded = obstacle.expand(halfWidth - 1e-6, halfHeight - 1e-6, halfWidth - 1e-6);
                var hit = expanded.raycast(from, end);
                if (hit.isPresent()) distance = Math.min(distance, Math.max(0, from.distanceTo(hit.get()) - .001));
            }
        }
        Vec3d step = direction.multiply(distance);
        if (DomainManager.blocksPath(world, from, from.add(step), halfWidth)) return feet;
        Vec3d next = feet.add(step);
        return PlayerMomentum.safe(player, next) ? next : feet;
    }

    private void pass(Vec3d from, Vec3d to, boolean outgoing) {
        int previous = caught;
        caught += spirit.collect(from, to, bites);
        if (previous < 2 && caught >= 2) {
            SkillCooldowns.retune(player, ID, cast, SkillCooldowns.cooldown(player, ID) / 2);
        }
        if (outgoing || !returnedHit) {
            Vec3d delta = to.subtract(from);
            double width = player.getWidth() * .5;
            var box = new Box(from, to).expand(width, halfHeight, width);
            var crossed = spirit.world.getEntitiesByClass(LivingEntity.class, box, target -> {
                if (outgoing && struck.contains(target.getUuid()) || !spirit.enemy(target)) return false;
                Box expanded = target.getBoundingBox().expand(width, halfHeight, width);
                return (expanded.contains(from) || expanded.raycast(from, to).isPresent())
                        && spirit.clearLine(from, target.getBoundingBox().getCenter());
            });
            crossed.sort(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(from).dotProduct(delta)));
            for (var target : crossed) {
                if (outgoing) {
                    struck.add(target.getUuid());
                    spirit.strike(target, 4, true);
                } else {
                    int extra = bites.getOrDefault(target, 0);
                    bites.remove(target);
                    spirit.strike(target, 4 + extra, false);
                    returnedHit = true;
                    break;
                }
            }
        }
        if (outgoing || returnedHit) releaseBites();
        spirit.world.spawnParticles(outgoing ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL,
                to.x, to.y, to.z, 4, .14, .14, .14, .012);
    }

    // A butterfly can be collected up to 1.5 blocks before the echo touches its target.
    private void releaseBites() {
        bites.forEach((target, count) -> spirit.strike(target, count, false));
        bites.clear();
    }
}
