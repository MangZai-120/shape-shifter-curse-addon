package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.entity.MistDeerEntity;
import net.jackcooper.shapeShifterCurseAddon.network.DeerSignals;
import net.jackcooper.shapeShifterCurseAddon.network.DeerSignals.Kind;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Both ranks of a pincer are one cast, including the hit limit and the trail. */
public final class MistHerd {
    private record Footprint(Vec3d at, long until) {}
    private record Call(ServerPlayerEntity viewer, LivingEntity target, long until) {}
    private final ServerPlayerEntity player;
    private final ServerWorld world;
    private final Set<UUID> hit = new HashSet<>();
    private final List<MistDeerEntity> deer = new ArrayList<>(7);
    private final List<Footprint> trail = new ArrayList<>();
    private final List<Call> calls = new ArrayList<>();
    private Box bounds;

    MistHerd(ServerPlayerEntity player) {
        this.player = player;
        world = player.getServerWorld();
    }

    boolean spawn(Vec3d at, Vec3d direction, int count) {
        int before = deer.size();
        Vec3d side = direction.rotateY((float) Math.PI / 2);
        for (int i = 0; i < count; i++) {
            double offset = i - (count - 1) * .5;
            Vec3d pos = at.add(side.multiply(offset * 1.18)).subtract(direction.multiply(Math.abs(offset) * .48));
            if (!PlayerMomentum.safe(player, pos)) continue;
            var member = MistDeerEntity.spawn(player, pos, direction.rotateY((float) (-.035 * offset)), this);
            if (member != null) deer.add(member);
        }
        return deer.size() > before;
    }

    public void charge(MistDeerEntity member, Vec3d heading) {
        if (member.age % 3 == 0 && FormPerks.has(player, FormPerks.MIST_TRAIL)) {
            Vec3d pos = member.getPos();
            trail.add(new Footprint(pos, world.getTime() + 80));
            Box step = Box.of(pos, 2.6, 3, 2.6);
            bounds = bounds == null ? step : bounds.union(step);
        }
        for (var target : world.getEntitiesByClass(LivingEntity.class, member.getBoundingBox().expand(.62, .15, .62),
                e -> !(e instanceof MistDeerEntity) && !hit.contains(e.getUuid()) && AbilityUseGuard.enemy(player, e))) {
            if (!member.canSee(target) || !hit.add(target.getUuid())) continue;
            if (!target.damage(world.getDamageSources().playerAttack(player), 12)) continue;
            target.takeKnockback(.8, -heading.x, -heading.z);
            if (!target.isAlive() || !FormPerks.has(player, FormPerks.MIST_CALL)) continue;
            for (var viewer : world.getPlayers()) {
                if (viewer.squaredDistanceTo(player) > 256 || !DeerSkills.friend(player, viewer)) continue;
                DeerSignals.mark(viewer, player, target, Kind.HERD, 80);
                calls.add(new Call(viewer, target, world.getTime() + 80));
            }
        }
    }

    boolean tick() {
        long now = world.getTime();
        deer.removeIf(Entity::isRemoved);
        if (!calls.isEmpty()) {
            boolean enabled = FormPerks.has(player, FormPerks.MIST_CALL);
            calls.removeIf(call -> {
                if (now >= call.until || call.viewer.getWorld() != world || call.viewer.isRemoved()) return true;
                if (enabled && call.target.isAlive() && call.target.getWorld() == world
                        && DeerSkills.friend(player, call.viewer) && !NightmareDreamManager.isBlocked(call.viewer, call.target)) return false;
                DeerSignals.mark(call.viewer, player, call.target, Kind.HERD, 0);
                return true;
            });
        }
        if (!trail.isEmpty()) {
            if (!FormPerks.has(player, FormPerks.MIST_TRAIL)) trail.clear();
            else trail.removeIf(step -> now >= step.until);
            if (!trail.isEmpty() && now % 4 == 0) refreshTrail(now);
        }
        return !deer.isEmpty() || !trail.isEmpty() || !calls.isEmpty();
    }

    private void refreshTrail(long now) {
        // One query for the whole herd. Stagger the wisps across the four-second lifetime.
        for (int i = (int) (now / 4 % 10); i < trail.size(); i += 10) {
            Vec3d at = trail.get(i).at;
            world.spawnParticles(ParticleTypes.CLOUD, at.x, at.y + .12, at.z, 1, .18, .03, .18, .005);
        }
        for (var friend : world.getEntitiesByClass(LivingEntity.class, bounds,
                e -> !(e instanceof MistDeerEntity) && DeerSkills.friend(player, e))) {
            for (Footprint step : trail) {
                if (step.at.squaredDistanceTo(friend.getPos()) > 1.69) continue;
                friend.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 40, 1, false, false, true), player);
                break;
            }
        }
    }

    void clear() {
        deer.forEach(Entity::discard);
        for (Call call : calls) {
            if (!call.viewer.isRemoved() && call.viewer.getWorld() == world)
                DeerSignals.mark(call.viewer, player, call.target, Kind.HERD, 0);
        }
        deer.clear();
        calls.clear();
        trail.clear();
    }
}
