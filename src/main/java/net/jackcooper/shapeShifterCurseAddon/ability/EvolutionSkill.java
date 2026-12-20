package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.List;
import java.util.function.Predicate;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.SpellDamageSource;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.LineOfSightUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

/** 单次释放的进化天赋。按键与冷却来自节点授予的 fail_aware_active_self。 */
public enum EvolutionSkill {
    BRAND(FormIdentifiers.UPGRADE_ANUBIS_WOLF, "anubis_wolf_brand", EvolutionSkill::brand),
    REAP(FormIdentifiers.UPGRADE_ANUBIS_WOLF, "anubis_wolf_reap", EvolutionSkill::reap);

    private final Identifier form;
    public final String node;
    private final Predicate<ServerPlayerEntity> cast;

    EvolutionSkill(Identifier form, String node, Predicate<ServerPlayerEntity> cast) {
        this.form = form;
        this.node = node;
        this.cast = cast;
    }

    public void use(Entity actor) {
        if (!(actor instanceof ServerPlayerEntity player) || !player.isAlive() || player.isSpectator()
                || player.isSleeping() || player.hasVehicle() || player.hasStatusEffect(SscAddon.PURIFIED)
                || AbilityUseGuard.cannotStart(player) || !FormUtils.isForm(player, form)
                || !EvolutionTalents.isActive(player, node) || SkillBlocker.isSkillBlocked(player, form.getPath(), node)
                || !cast.test(player)) FailAwareActiveSelfPower.markFail();
    }

    private static boolean enemy(ServerPlayerEntity player, LivingEntity target) {
        return target.canHit() && target.isAttackable() && AbilityUseGuard.enemy(player, target)
                && !NightmareDreamManager.isBlocked(player, target);
    }

    private static List<LivingEntity> visible(ServerPlayerEntity player, double radius, Predicate<LivingEntity> filter) {
        return player.getServerWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius),
                t -> t != player && t.isAlive() && !t.isSpectator() && player.squaredDistanceTo(t) <= radius * radius
                        && filter.test(t) && LineOfSightUtils.hasLineOfSight(player.getWorld(), player, t));
    }

    private static void effect(ServerPlayerEntity player, LivingEntity target, StatusEffect effect, int ticks, int amplifier) {
        target.addStatusEffect(fromAbility(new StatusEffectInstance(effect, ticks, amplifier, false, false, true)), player);
    }

    private static boolean brand(ServerPlayerEntity player) {
        var target = MancianimaPrimary.raycastLiving(player, 14, e -> enemy(player, e));
        if (target == null) return false;
        ServerWorld world = player.getServerWorld();
        Vec3d from = player.getEyePos(), end = target.getBoundingBox().getCenter();
        if (DomainManager.blocksPath(world, from, end, 0)) return false;
        Vec3d step = end.subtract(from).multiply(1.0 / 12);
        for (int i = 1; i <= 12; i++) {
            Vec3d at = from.add(step.multiply(i));
            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 1, .04, .04, .04, .008);
        }
        AddonSoundRange.playIncludingSource(player, SoundEvents.ENTITY_WITHER_SHOOT, .5f, 1.58f);
        if (target.damage(SpellDamageSource.of(player.getDamageSources(), player), 5) && target.isAlive())
            effect(player, target, StatusEffects.WITHER, 100, 0);
        return true;
    }

    private static boolean reap(ServerPlayerEntity player) {
        var victims = visible(player, 6, t -> t.hasStatusEffect(StatusEffects.WITHER) && enemy(player, t));
        if (victims.isEmpty()) return false;
        int hits = 0;
        for (var t : victims) {
            if (!t.damage(SpellDamageSource.of(player.getDamageSources(), player), 6)) continue;
            hits++;
            Vec3d source = t.getBoundingBox().getCenter();
            Vec3d direction = player.getBoundingBox().getCenter().subtract(source);
            player.getServerWorld().spawnParticles(ParticleTypes.SOUL, source.x, source.y, source.z,
                    0, direction.x, direction.y, direction.z, .1);
        }
        if (hits > 0 && player.isAlive()) {
            player.heal(Math.min(6, hits * 2));
            player.getServerWorld().spawnParticles(ParticleTypes.SOUL, player.getX(), player.getBodyY(.5), player.getZ(),
                    12, .4, .25, .4, .025);
        }
        AddonSoundRange.playIncludingSource(player, SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, .8f, 1.5f);
        return true;
    }
}
