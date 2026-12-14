package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.jackcooper.shapeShifterCurseAddon.effect.BoughBindingRootsEffect;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

final class Quicksand extends SandSkills.Cast {
    private static final UUID SLOW_ID = UUID.fromString("46998ad2-9053-43d5-831e-c38e00861bdd");
    private static final EntityAttributeModifier SLOW = new EntityAttributeModifier(SLOW_ID,
            "Quicksand", -.30, EntityAttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final Map<LivingEntity, Integer> COVERAGE = new IdentityHashMap<>();
    private static final BlockStateParticleEffect SAND = new BlockStateParticleEffect(ParticleTypes.FALLING_DUST, Blocks.SAND.getDefaultState());
    private final Map<UUID, Exposure> occupants = new HashMap<>();

    private static final class Exposure {
        LivingEntity inside;
        long last;
        int ticks, required;
        boolean bound;

        void leave() {
            if (inside == null) return;
            int layers = COVERAGE.getOrDefault(inside, 1);
            if (layers > 1) COVERAGE.put(inside, layers-1);
            else {
                COVERAGE.remove(inside);
                var speed = inside.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (speed != null) speed.removeModifier(SLOW_ID);
            }
            inside = null;
        }

        void enter(ServerPlayerEntity owner, LivingEntity target, long now) {
            if (inside != target) {
                leave();
                inside = target;
                if (!bound && (required == 0 || now - last - 1 > 20)) {
                    ticks = 0;
                    required = 40 - 10 * GoldenSandstormErosionBrand.sandLayers(owner, target);
                }
                int layers = COVERAGE.merge(target, 1, Integer::sum);
                var speed = target.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                if (layers == 1 && speed != null && !speed.hasModifier(SLOW)) speed.addTemporaryModifier(SLOW);
            }
            last = now;
        }
    }

    Quicksand(ServerPlayerEntity p) {
        super(p, SandSkills.TRAP, SandSkills.FIELD_TICKS);
    }

    static void clear() { COVERAGE.clear(); }

    @Override boolean advance() {
        long now = world.getTime();
        Vec3d center = owner.getPos();
        int radius = SandSkills.RADIUS;
        for (var e : world.getEntitiesByClass(LivingEntity.class, owner.getBoundingBox().expand(radius, 2, radius),
                e -> e != owner && !(e instanceof WitherEntity || e instanceof EnderDragonEntity))) {
            Vec3d offset = e.getPos().subtract(center);
            if (offset.horizontalLengthSquared() > radius * radius || Math.abs(offset.y) > 2
                    || !AbilityUseGuard.enemy(owner, e)) continue;
            double floor = BoughBindingRootsEffect.groundYInReach(e);
            if (!Double.isFinite(floor) || e.getY()-floor > 1.0001 || !SandSkills.clearLine(owner, center, e)) continue;

            var exposure = occupants.computeIfAbsent(e.getUuid(), ignored -> new Exposure());
            exposure.enter(owner,e,now);
            if (exposure.bound) continue;
            if (++exposure.ticks >= exposure.required) {
                exposure.bound = true;
                e.addStatusEffect(BoughEffectLayers.fromAbility(new StatusEffectInstance(
                        RegAddonEffects.SAND_BOUND,30,0,false,false,false)),owner);
                world.spawnParticles(SAND,e.getX(),e.getY()+.66,e.getZ(),12,.24,.14,.24,.01);
            } else if ((now + e.getId()) % 4 == 0) {
                double t = exposure.ticks/(double)exposure.required;
                world.spawnParticles(SAND,e.getX(),e.getY()+.08+.55*t,e.getZ(),3,.24,.04,.24,.01);
            }
        }
        for (var exposure : occupants.values()) if (exposure.last != now) exposure.leave();
        return true;
    }

    @Override void finish() {
        for (var exposure : occupants.values()) exposure.leave();
        super.finish();
    }
}
