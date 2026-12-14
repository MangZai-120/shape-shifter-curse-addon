package net.jackcooper.shapeShifterCurseAddon.ability.snowfox;

import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpMeleeAbility;
import net.jackcooper.shapeShifterCurseAddon.ability.SnowFoxSpTeleportAttack;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostSpellLink;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 霜衣和寒息各自占用一次施放，切换姿态时仅停止持续喷吐。 */
public final class SnowMeleeSkills {
    public static final int MANTLE_COST = 25, BREATH_COST = 5;
    private static final String MANTLE = "ssc_addon:" + FormSkillLoadout.SNOW_MANTLE;
    private static final String BREATH = "ssc_addon:" + FormSkillLoadout.SNOW_BREATH;
    public static final int MANTLE_STRENGTH = 8;
    private static final int BREATH_DURATION = 40;
    private static final double SHATTER_RADIUS = 3, BREATH_RANGE = 4;
    private static final double HALF_ANGLE_COS = Math.cos(Math.toRadians(30));
    private static final BlockStateParticleEffect ICE = new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.ICE.getDefaultState());
    private static final DustParticleEffect MIST = new DustParticleEffect(new Vector3f(.57f, .9f, 1f), .65f);
    private static final Map<UUID, Mantle> MANTLES = new HashMap<>();
    private static final Map<UUID, Breath> BREATHS = new HashMap<>();

    private SnowMeleeSkills() {}

    private static final class Mantle {
        final long castId, start;
        float absorbed;

        Mantle(long castId, long start) {
            this.castId = castId;
            this.start = start;
        }

        float remaining(long now) {
            return Math.max(0, MANTLE_STRENGTH - absorbed - (now - start) / 20);
        }
    }

    private static final class Exposure {
        long since, lastSeen;
        boolean frozen;
        StatusEffectInstance slow;
    }

    private record Breath(long castId, long start, Map<UUID, Exposure> targets) {}

    public static float mantle(ServerPlayerEntity player) {
        Mantle active = MANTLES.get(player.getUuid());
        if (active == null) return 0;
        float left = active.remaining(player.getWorld().getTime());
        // 松开寒息也会同步余量，若恰好融尽，必须在移出活跃玩家集合前结算冷却。
        if (left <= 0) endMantle(player, active);
        return left;
    }

    public static boolean breathing(ServerPlayerEntity player) {
        return BREATHS.containsKey(player.getUuid());
    }

    public static void press(ServerPlayerEntity player, int index) {
        if (!player.isAlive() || player.isSpectator() || AbilityUseGuard.blocked(player)
                || !FormUtils.isSnowFoxSP(player) || FormSkillLoadout.snowRanged(player)) return;
        long now = player.getWorld().getTime();
        UUID id = player.getUuid();
        if (index == 2) {
            Mantle active = MANTLES.get(id);
            if (active != null) {
                float remaining = active.remaining(now);
                boolean live = SkillCooldowns.currentCastId(player, MANTLE) == active.castId;
                endMantle(player, active);
                if (live && remaining > 0) shatter(player, remaining);
                return;
            }
            long cast = begin(player, MANTLE, MANTLE_COST);
            if (cast < 0) return;
            MANTLES.put(id, new Mantle(cast, now));
            SnowFoxSounds.play(player, player.getPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .85f, 1.2f);
            mantleFlakes(player, 0, MANTLE_STRENGTH);
        } else if (index == 3 && !breathing(player)) {
            long cast = begin(player, BREATH, BREATH_COST);
            if (cast < 0) return;
            Breath breath = new Breath(cast, now, new HashMap<>());
            BREATHS.put(id, breath);
            SkillBarSync.countdown(player, BREATH, BREATH_DURATION);
            spray(player, breath, now);
        }
    }

    private static long begin(ServerPlayerEntity player, String skill, int cost) {
        if (!SkillCooldowns.begin(player, skill)) return -1;
        long cast = SkillCooldowns.currentCastId(player, skill);
        if (!SnowMemorySkills.spend(player, cost)) {
            SkillCooldowns.aborted(player, skill, cast);
            return -1;
        }
        SkillCooldowns.released(player, skill, cast);
        return cast;
    }

    /** 独立冰甲只结算自己的余量，提前抵掉的部分不进入霜寒护盾的伤害判定。 */
    public static float absorb(ServerPlayerEntity player, DamageSource source, float amount) {
        Mantle active = MANTLES.get(player.getUuid());
        if (active == null || !player.isAlive() || player.isInvulnerableTo(source)
                || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || !FormUtils.isSnowFoxSP(player)
                || SkillCooldowns.currentCastId(player, MANTLE) != active.castId) return amount;
        float remaining = active.remaining(player.getWorld().getTime());
        if (remaining <= 0) return amount;
        if (SnowFoxSpMeleeAbility.getDashDamageReduction(player) >= 1
                || SnowFoxSpTeleportAttack.getDamageReduction(player) >= 1) return 0;
        float blocked = Math.min(amount, remaining);
        active.absorbed += blocked;
        boolean broken = blocked >= remaining;
        if (broken) endMantle(player, active);
        Vec3d center = player.getBoundingBox().getCenter();
        DecorationParticles.spawn(player.getServerWorld(), player, ICE, center.x, center.y, center.z,
                broken ? 16 : 6, .28, .22, .28, .08);
        SnowFoxSounds.play(player, center, broken ? SoundEvents.BLOCK_GLASS_BREAK : SoundEvents.BLOCK_AMETHYST_BLOCK_HIT,
                .7f, broken ? 1.25f : .9f);
        return amount - blocked;
    }

    private static void endMantle(ServerPlayerEntity player, Mantle active) {
        if (MANTLES.remove(player.getUuid(), active)) SkillCooldowns.ended(player, MANTLE, active.castId);
    }

    public static void releaseBreath(ServerPlayerEntity player) {
        Breath breath = BREATHS.remove(player.getUuid());
        if (breath != null) {
            SkillBarSync.clear(player, BREATH);
            SkillCooldowns.ended(player, BREATH, breath.castId);
        }
    }

    public static void clear(ServerPlayerEntity player) {
        Mantle mantle = MANTLES.get(player.getUuid());
        if (mantle != null) endMantle(player, mantle);
        releaseBreath(player);
    }

    public static void tick(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        Mantle mantle = MANTLES.get(id);
        Breath breath = BREATHS.get(id);
        if (mantle == null && breath == null) return;
        if (!player.isAlive() || player.isSpectator() || !FormUtils.isSnowFoxSP(player)) {
            clear(player);
            return;
        }
        long now = player.getWorld().getTime();
        if (mantle != null) {
            float left = mantle.remaining(now);
            long age = now - mantle.start;
            if (left <= 0 || SkillCooldowns.currentCastId(player, MANTLE) != mantle.castId) endMantle(player, mantle);
            else if (age > 0 && age % 5 == 0) mantleFlakes(player, age, left);
        }
        if (breath == null) return;
        long age = now - breath.start();
        if (FormSkillLoadout.snowRanged(player) || AbilityUseGuard.blocked(player)
                || SkillCooldowns.currentCastId(player, BREATH) != breath.castId() || age > BREATH_DURATION) {
            releaseBreath(player);
            return;
        }
        if (age <= 0) return; // 首次按下已喷出，点按和长按共用第一段消耗。
        // 第 1 至 10 刻已在按下时结算，之后只在第 11、21、31 刻续费。
        if (age > 1 && age % 10 == 1 && !SnowMemorySkills.spend(player, BREATH_COST)) {
            releaseBreath(player);
            return;
        }
        spray(player, breath, now);
        if (age == BREATH_DURATION) releaseBreath(player);
    }

    private static void shatter(ServerPlayerEntity player, float remaining) {
        if (remaining>0) GrudgeVines.area(player,player.getPos(),SHATTER_RADIUS);
        Vec3d center = player.getBoundingBox().getCenter();
        var world = player.getServerWorld();
        SnowFoxSounds.play(player, center, SoundEvents.BLOCK_GLASS_BREAK, 1.1f, .7f);
        DecorationParticles.spawn(world, player, ICE, center.x, center.y, center.z, 32, .4, .35, .4, .26);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * i / 8;
            double x = Math.cos(angle), z = Math.sin(angle);
            DecorationParticles.spawn(world, player, ParticleTypes.SNOWFLAKE, center.x + x * .5, center.y,
                    center.z + z * .5, 0, x, .1, z, .32);
        }
        for (var target : world.getEntitiesByClass(LivingEntity.class, SnowFoxRoll.bounds(center, SHATTER_RADIUS),
                t -> SnowMemorySkills.enemy(player, t))) {
            Vec3d at = SnowFoxRoll.nearest(target.getBoundingBox(), center);
            if (at.squaredDistanceTo(center) <= SHATTER_RADIUS * SHATTER_RADIUS && visible(player, center, at)
                    && target.damage(player.getDamageSources().indirectMagic(player, player), remaining)) {
                FrostSpellLink.onNativeHit(player, target);
            }
        }
    }

    private static boolean visible(ServerPlayerEntity player, Vec3d origin, Vec3d point) {
        return !DomainManager.blocksPath(player.getWorld(), origin, point, 0)
                && player.getWorld().raycast(new RaycastContext(origin, point, RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void spray(ServerPlayerEntity player, Breath breath, long now) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVector();
        long age = now - breath.start();
        if (age % 10 == 0 && age < BREATH_DURATION)
            SnowFoxSounds.play(player, eye, SoundEvents.ENTITY_SNOW_GOLEM_SHOOT, .65f, .65f);
        if (age % 2 == 0) breathMist(player, eye, look);
        for (var target : player.getServerWorld().getEntitiesByClass(LivingEntity.class,
                SnowFoxRoll.bounds(eye, BREATH_RANGE), t -> SnowMemorySkills.enemy(player, t))) {
            Exposure exposure = breath.targets().get(target.getUuid());
            if (exposure != null && exposure.frozen) continue;
            // 以实体碰撞箱上靠近准星的点判定，贴身时矮小的雪狐也能喷中高个目标。
            var box = target.getBoundingBox();
            double along = Math.max(0, box.getCenter().subtract(eye).dotProduct(look));
            Vec3d at = SnowFoxRoll.nearest(box, eye.add(look.multiply(along)));
            Vec3d delta = at.subtract(eye);
            if (delta.lengthSquared() > BREATH_RANGE * BREATH_RANGE
                    || delta.dotProduct(look) < HALF_ANGLE_COS * delta.length() || !visible(player, eye, at)) continue;
            if (exposure == null || exposure.lastSeen != now - 1) {
                exposure = new Exposure();
                exposure.since = now;
                breath.targets().put(target.getUuid(), exposure);
                if (SnowMemorySkills.frost(player, target, SscAddon.FROST_FALL, 40))
                    exposure.slow = target.getStatusEffect(SscAddon.FROST_FALL);
            }
            exposure.lastSeen = now;
            if (now - exposure.since < 20) continue;
            exposure.frozen = true;
            if (exposure.slow != null && exposure.slow == target.getStatusEffect(SscAddon.FROST_FALL)
                    && SnowMemorySkills.ownsFrost(player, target, SscAddon.FROST_FALL)) {
                SnowRangedSkills.takeLayer(target, SscAddon.FROST_FALL);
            }
            boolean damaged = target.damage(player.getDamageSources().indirectMagic(player, player), 6);
            boolean frozen = target.isAlive() && SnowMemorySkills.frost(player, target, SscAddon.FROST_FREEZE, 60);
            if (damaged && !frozen) FrostSpellLink.onNativeHit(player, target);
            if (damaged || frozen) {
                Vec3d center = box.getCenter();
                SnowFoxSounds.play(player, center, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, .9f, 1.6f);
                player.getServerWorld().spawnParticles(ICE, center.x, center.y, center.z, 16, .3, .35, .3, .1);
            }
        }
    }

    private static void mantleFlakes(ServerPlayerEntity player, long age, float left) {
        Vec3d center = player.getBoundingBox().getCenter();
        int points = age == 0 ? 8 : left > 4 ? 3 : 2;
        for (int i = 0; i < points; i++) {
            double angle = age * .09 + i * Math.PI * 2 / points;
            DecorationParticles.spawn(player.getServerWorld(), player, ParticleTypes.SNOWFLAKE,
                    center.x + Math.cos(angle) * .48, center.y + Math.sin(angle * 2) * .15,
                    center.z + Math.sin(angle) * .48, 1, .03, .02, .03, .015);
        }
    }

    private static void breathMist(ServerPlayerEntity player, Vec3d eye, Vec3d look) {
        double length = eye.distanceTo(player.raycast(BREATH_RANGE, 1, false).getPos());
        // Keep the middle of the cone clear. Full-size snowflakes near the camera hide the target.
        if (length < .65) return;
        Vec3d side = Vec3d.fromPolar(0, player.getYaw() + 90);
        double sign = player.age % 4 < 2 ? 1 : -1;
        for (int i = 1; i <= 4; i++) {
            double distance = Math.min(length, i * .92);
            Vec3d at = eye.add(look.multiply(distance)).add(side.multiply(sign * distance * .27));
            double spread = distance * .075;
            DecorationParticles.spawn(player.getServerWorld(), player, i == 4 ? ParticleTypes.SNOWFLAKE : MIST,
                    at.x, at.y, at.z, 2, spread, spread, spread, .015);
            if (distance == length) break;
            sign = -sign;
        }
    }
}
