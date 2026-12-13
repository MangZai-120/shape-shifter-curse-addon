package net.jackcooper.shapeShifterCurseAddon.spell.spells;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyContext;
import net.jackcooper.shapeShifterCurseAddon.anomaly.SpellAnomalyHits;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.jackcooper.shapeShifterCurseAddon.network.visual.ParametricVisuals;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FormAffinity;
import net.jackcooper.shapeShifterCurseAddon.spell.FormationElement;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoLegacyCasting;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellBacklash;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellHitHelper;
import net.jackcooper.shapeShifterCurseAddon.spell.WrathMark;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneCastContext;
import net.jackcooper.shapeShifterCurseAddon.spell.research.RuneModifiers;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** 画地为牢。固定圆心，只检查水平距离，跳跃和落差不会让目标越界。 */
public final class CurseCircleSpell extends LockedTargetSpell {
    private static final BalanceReader BAL = new BalanceReader("spells.curse_circle");
    private static final double RADIUS = 3;
    private static final int WARNING_TICKS = 10;
    private static final int DURATION_TICKS = 80;
    private static final int DURATION_PER_LEVEL = 10;
    private static final DustParticleEffect WARNING = new DustParticleEffect(new Vector3f(1F, .64F, .29F), .9F);
    private static final DustParticleEffect ARMED = new DustParticleEffect(new Vector3f(.76F, .17F, 1F), 1.15F);
    private static final Map<LivingEntity, Circle> ACTIVE = new HashMap<>();

    public CurseCircleSpell() {
        super("curse_circle");
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty()) return;
            // 越界伤害可能触发另一轮施法，先固定本刻要判定的咒圈。
            for (Circle circle : List.copyOf(ACTIVE.values())) circle.tick();
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof LivingEntity living && ACTIVE.remove(living) != null)
                living.removeStatusEffect(RegAddonEffects.CURSE_CIRCLE);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    @Override
    protected boolean eligible(ServerPlayerEntity caster, LivingEntity target) {
        return super.eligible(caster, target) && WrathMark.canMark(caster, target)
                && !target.hasStatusEffect(RegAddonEffects.CURSE_CIRCLE);
    }

    @Override
    public SpellBacklash.Effects backlashEffects(ServerPlayerEntity caster, float power, boolean solo, int level) {
        return SpellBacklash.Effects.hit(power);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo) {
        cast(caster, power, solo, 1);
    }

    @Override
    public void cast(ServerPlayerEntity caster, float power, boolean solo, int level) {
        LivingEntity target = takeTarget(caster);
        if (target == null) {
            NeoLegacyCasting.miss();
            return;
        }
        int warning = BAL.i("warning_ticks", WARNING_TICKS);
        int duration = BAL.i("duration_ticks", DURATION_TICKS)
                + (level - 1) * BAL.i("duration_per_level", DURATION_PER_LEVEL);
        if (!solo) duration = FormAffinity.curseDurationTicks(caster, duration);
        duration = RuneCastContext.current().duration(duration, RuneModifiers.Stat.NEGATIVE);
        // The real status lets milk, Lunar Mend and Purified disarm the circle before its next check.
        var mark = new StatusEffectInstance(RegAddonEffects.CURSE_CIRCLE, warning + duration + 1, 0, false, false, true);
        if (!target.addStatusEffect(BoughEffectLayers.fromAbility(mark), caster)) {
            NeoLegacyCasting.miss();
            return;
        }
        long armedAt = caster.getWorld().getTime() + warning;
        var circle = new Circle(caster, target, target.getPos(), BAL.d("radius", RADIUS),
                armedAt, armedAt + duration, power, solo ? null : ssc_addon$getRefundCastId(), SpellAnomalyHits.current());
        ACTIVE.put(target, circle);
        circle.draw(WARNING);
        AddonSoundRange.play(caster.getWorld(), null, target.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                SoundCategory.PLAYERS, .9F, .75F);
    }

    private record Circle(ServerPlayerEntity caster, LivingEntity target, Vec3d center, double radius,
                          long armedAt, long expires, float power, UUID refund, SpellAnomalyContext anomaly) {
        void tick() {
            if (ACTIVE.get(target) != this) return;
            long time = target.getWorld().getTime();
            if (time >= expires || !target.isAlive() || !caster.isAlive() || caster.isRemoved()
                    || caster.getWorld() != target.getWorld() || !target.hasStatusEffect(RegAddonEffects.CURSE_CIRCLE)
                    || !WrathMark.canMark(caster, target) || WhitelistUtils.isProtected(caster, target)
                    || DomainManager.blocksTargeting(caster, target)) {
                clear();
                return;
            }
            double dx = target.getX() - center.x, dz = target.getZ() - center.z;
            if (dx * dx + dz * dz > radius * radius) {
                clear();
                if (time >= armedAt) punish();
                return;
            }
            if (time == armedAt) {
                AddonSoundRange.play(caster.getWorld(), null, target.getBlockPos(), SoundEvents.BLOCK_CHAIN_PLACE,
                        SoundCategory.PLAYERS, .85F, .7F);
            }
            if ((time - armedAt) % 4 == 0) draw(time < armedAt ? WARNING : ARMED);
        }

        void draw(DustParticleEffect color) {
            Vec3d offset = center.add(0, .12, 0).subtract(target.getPos());
            ParametricVisuals.circle(target, color, true, 1, 0, Vec3d.ZERO, offset, radius, 48,
                    viewer -> viewer.squaredDistanceTo(center) <= 64 * 64, null);
        }

        void clear() {
            ACTIVE.remove(target);
            target.removeStatusEffect(RegAddonEffects.CURSE_CIRCLE);
        }

        void punish() {
            // A hit that pushed the target out must not absorb the one crossing penalty.
            int previous = target.timeUntilRegen;
            try {
                target.timeUntilRegen = 0;
                SpellHitHelper.projectileHit(caster, target, power, FormationElement.CURSE, refund, 0, anomaly, center);
            } finally {
                target.timeUntilRegen = Math.max(previous, target.timeUntilRegen);
            }
            ServerWorld world = caster.getServerWorld();
            world.spawnParticles(ARMED, target.getX(), target.getBodyY(.5), target.getZ(), 20, .3, .4, .3, .03);
            AddonSoundRange.play(world, null, target.getBlockPos(), SoundEvents.BLOCK_CHAIN_BREAK,
                    SoundCategory.PLAYERS, 1F, .8F);
        }
    }
}
