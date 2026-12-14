package net.jackcooper.shapeShifterCurseAddon.ability;

import io.github.apace100.apoli.power.Power;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.anomaly.AnomalyTeleportGuard;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.spell.DomainManager;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public final class NetherSever {
    public static final String SKILL = "ssc_addon:" + FormSkillLoadout.NETHER_SEVER;
    public static final int CHARGE = 16;
    private static final RegistryKey<DamageType> DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier(SKILL));
    private static final Map<ServerPlayerEntity, Lock> LOCKS = new IdentityHashMap<>();
    private record Lock(ServerWorld world, LivingEntity target, boolean enhanced, long cast, long end) {}
    private record Strike(ServerPlayerEntity owner, LivingEntity victim, boolean enhanced, DamageSource source) {}
    // 只在本次同步伤害调用内排除图腾和二次斩杀，不改装备、状态或其他伤害的规则。
    private static Strike strike;

    private NetherSever() {}

    public static boolean reserved(ServerPlayerEntity p) {
        var lock = LOCKS.get(p);
        return lock != null && lock.enhanced;
    }

    public static boolean executing(DamageSource source) {
        var hit = strike;
        return hit != null && hit.source == source;
    }

    public static boolean sealsTotem(DamageSource source) {
        var hit = strike;
        return hit != null && hit.source == source && hit.enhanced;
    }

    public static boolean excludesPower(LivingEntity entity, Power power) {
        var hit = strike;
        if (hit == null || (entity != hit.owner && entity != hit.victim) || power.getType() == null) return false;
        var id = power.getType().getIdentifier();
        if (!"shape-shifter-curse".equals(id.getNamespace())) return false;
        if (entity == hit.owner) return id.getPath().equals("form_anubis_wolf_3_wither_instant_kill");
        return hit.enhanced && id.getPath().startsWith("form_spider_3_totem_of_undying_extra_slot");
    }

    private static float health(LivingEntity e) { return e.getHealth() + e.getAbsorptionAmount(); }
    private static int limit(LivingEntity e, boolean enhanced) {
        return e instanceof PlayerEntity ? (enhanced ? 14 : 8) : (enhanced ? 20 : 15);
    }

    private static boolean qualifies(ServerPlayerEntity p, LivingEntity e, boolean enhanced) {
        return health(e) <= limit(e, enhanced) && p.squaredDistanceTo(e) <= (enhanced ? 1024 : 256)
                && SoulFall.eligible(p, e);
    }

    // 只有准星能点名中立动物。次序为准星、有效生命、距离，选人不因普通墙面截断。
    private static List<LivingEntity> candidates(ServerPlayerEntity p, boolean enhanced, @Nullable LivingEntity exclude) {
        int radius = enhanced ? 32 : 16;
        Vec3d eye = p.getEyePos(), end = eye.add(p.getRotationVector().multiply(radius));
        var choices = new ArrayList<LivingEntity>();
        LivingEntity aimed = null;
        double nearest = Double.MAX_VALUE;
        for (var e : p.getServerWorld().getEntitiesByClass(LivingEntity.class, p.getBoundingBox().expand(radius),
                e -> e != exclude && qualifies(p, e, enhanced))) {
            Box box = e.getBoundingBox().expand(e.getTargetingMargin());
            Vec3d hit = box.contains(eye) ? eye : box.raycast(eye, end).orElse(null);
            if (hit != null && eye.squaredDistanceTo(hit) < nearest) {
                aimed = e;
                nearest = eye.squaredDistanceTo(hit);
            }
            if (e instanceof PlayerEntity || e instanceof Monster || e instanceof EnderDragonEntity
                    || e instanceof MobEntity mob && mob.getTarget() == p) choices.add(e);
        }
        choices.sort(Comparator.comparingDouble(NetherSever::health).thenComparingDouble(e -> p.squaredDistanceTo(e)));
        if (aimed != null) {
            choices.remove(aimed);
            choices.add(0, aimed);
        }
        return choices;
    }

    static void start(ServerPlayerEntity p) {
        if (!SoulFall.allowed(p, 3) || SoulFall.silenced(p) || LOCKS.containsKey(p)
                || !SkillCooldowns.ready(p, SKILL) || AnomalyTeleportGuard.reject(p)) return;
        boolean enhanced = AnubisWolfSpSoulEnergy.isFullEnergy(p);
        var choices = candidates(p, enhanced, null);
        if (choices.isEmpty() || !SkillCooldowns.begin(p, SKILL)) return;
        var victim = choices.get(0);
        var world = p.getServerWorld();
        LOCKS.put(p, new Lock(world, victim, enhanced, SkillCooldowns.currentCastId(p, SKILL), world.getTime() + CHARGE));
        SkillBarSync.charge(p, SKILL, CHARGE);
        SoulFall.visual(p, SoulFall.LOCK, victim.getPos(), victim, enhanced);
        AddonSoundRange.play(world, null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ENTITY_WOLF_GROWL,
                SoundCategory.PLAYERS, 2.2f, enhanced ? .55f : .78f);
    }

    static void clear() { LOCKS.clear(); }

    static void cancel(ServerPlayerEntity p) {
        var lock = LOCKS.remove(p);
        if (lock != null) abort(p, lock);
    }

    private static void abort(ServerPlayerEntity p, Lock lock) {
        SkillBarSync.clear(p, SKILL);
        SkillCooldowns.aborted(p, SKILL, lock.cast);
        SoulFall.visual(p, SoulFall.UNLOCK, p.getPos(), null, false);
    }

    static void tick() {
        if (LOCKS.isEmpty()) return;
        for (var p : List.copyOf(LOCKS.keySet())) {
            var lock = LOCKS.get(p);
            if (lock == null) continue;
            if (p.getWorld() != lock.world || !SoulFall.allowed(p, 3)
                    || SkillCooldowns.currentCastId(p, SKILL) != lock.cast) {
                cancel(p);
                continue;
            }
            if (lock.world.getTime() < lock.end) continue;
            LOCKS.remove(p);
            if (!finish(p, lock)) abort(p, lock);
        }
    }

    private static boolean finish(ServerPlayerEntity p, Lock lock) {
        var target = lock.target;
        if (!qualifies(p, target, lock.enhanced) || AnomalyTeleportGuard.reject(p)
                || lock.enhanced && !AnubisWolfSpSoulEnergy.isFullEnergy(p)) return false;
        Vec3d to = landing(p, target);
        if (to == null) {
            for (var next : candidates(p, lock.enhanced, target)) {
                to = landing(p, next);
                if (to != null) {
                    target = next;
                    break;
                }
            }
        }
        if (to == null) return false;
        Vec3d from = p.getPos();
        Vec3d dir = target.getPos().subtract(to);
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        p.stopRiding();
        p.networkHandler.requestTeleport(to.x, to.y, to.z, yaw, 0);
        p.fallDistance = 0;
        p.setVelocity(Vec3d.ZERO);
        p.velocityModified = true;
        if (lock.enhanced) AnubisWolfSpSoulEnergy.consumeEnergy(p);
        SkillCooldowns.completed(p, SKILL, lock.cast);
        SkillBarSync.clear(p, SKILL);
        SoulFall.visual(p, SoulFall.FLASH, from, target, lock.enhanced);
        AddonSoundRange.play(lock.world, null, to.x, to.y, to.z, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP,
                SoundCategory.PLAYERS, 1.5f, .65f);
        var source = new DamageSource(lock.world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).entryOf(DAMAGE), p);
        var previous = strike;
        try {
            strike = new Strike(p, target, lock.enhanced, source);
            if (target instanceof EnderDragonEntity dragon) dragon.head.damage(source, limit(target, lock.enhanced));
            else target.damage(source, limit(target, lock.enhanced));
        } finally {
            strike = previous;
        }
        return true;
    }

    private static @Nullable Vec3d landing(ServerPlayerEntity p, LivingEntity target) {
        ServerWorld world = p.getServerWorld();
        Vec3d facing = Vec3d.fromPolar(0, target.getYaw());
        for (int radius = 1; radius <= 2; radius++) {
            for (int i = 0; i < 8; i++) {
                var pos = target.getPos().add(facing.rotateY((float)(i * Math.PI / 4)).multiply(radius));
                for (int height : HEIGHTS) {
                    BlockPos feet = BlockPos.ofFloored(pos).up(height);
                    if (!world.isChunkLoaded(feet) || !world.getWorldBorder().contains(feet)) continue;
                    var floor = world.getBlockState(feet.down());
                    if (!floor.isSideSolidFullSquare(world, feet.down(), Direction.UP) || floor.isOf(Blocks.MAGMA_BLOCK)
                            || floor.isOf(Blocks.CACTUS) || floor.isIn(BlockTags.CAMPFIRES)) continue;
                    Vec3d to = new Vec3d(pos.x, feet.getY(), pos.z);
                    Box body = p.getBoundingBox().offset(to.subtract(p.getPos()));
                    if (!world.isSpaceEmpty(p, body) || world.containsFluid(body)
                            || world.getBlockState(feet).isIn(BlockTags.FIRE)
                            || world.getBlockState(feet).isOf(Blocks.POWDER_SNOW)
                            || world.getBlockState(feet).isOf(Blocks.SWEET_BERRY_BUSH)
                            || DomainManager.blocksTeleport(p, world, to)) continue;
                    return to;
                }
            }
        }
        return null;
    }

    private static final int[] HEIGHTS = {0, 1, -1};
}
