package net.jackcooper.shapeShifterCurseAddon.ability;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.jackcooper.shapeShifterCurseAddon.entity.FrostStormEntity;
import net.jackcooper.shapeShifterCurseAddon.power.FailAwareActiveSelfPower;
import net.jackcooper.shapeShifterCurseAddon.util.ParticleUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;

/**
 * SP雪狐远程次要技能 - 冰风暴
 * 1.5秒蓄力后在准星位置释放冰风暴
 * 蓄力期间减少50%准星移动速度
 */
public class SnowFoxSpFrostStorm {

    private SnowFoxSpFrostStorm() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }
    
    private static final ConcurrentHashMap<UUID, ChargingData> CHARGING_PLAYERS = new ConcurrentHashMap<>();
    
    private static final int CHARGE_TICKS = 30; // 默认 1.5秒蓄力；balance 可覆盖（abilities.snow_fox_sp_frost_storm）
    private static final double MAX_RANGE = 30.0; // 默认最大释放距离
    private static final int MANA_COST = 30; // 默认霜寒值消耗
    private static final int REGEN_LOCK_TICKS = 100; // 默认 5秒回能锁；balance regen_lock_ticks 可覆盖

    // 阶段 5：服务端权威快照读取
    private static final BalanceReader BAL =
            new BalanceReader("abilities.snow_fox_sp_frost_storm");
    //未使用: private static final int COOLDOWN = 600;  30秒CD = 600tick（CD 已回归 power JSON 原生管理）
    
    private static final Identifier RESOURCE_ID = new Identifier("ssc_addon", "form_snow_fox_sp_resource");
    public static final String SKILL_ID = "ssc_addon:form_snow_fox_sp_ranged_secondary";
    private static final Identifier REGEN_COOLDOWN_ID = new Identifier("ssc_addon", "form_snow_fox_sp_frost_regen_cooldown_resource");
    
    /**
     * 开始蓄力（点按技能键时调用）
     */
    public static boolean startCharging(ServerPlayerEntity player) {
        // 检查是否已经在蓄力
        if (CHARGING_PLAYERS.containsKey(player.getUuid())) {
            FailAwareActiveSelfPower.markFail();
            return false;
        }

        // 检查霜寒值
        int currentMana = getResourceValue(player);
        if (currentMana < BAL.i("mana_cost", MANA_COST)) {
            AddonSoundRange.play(player, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 0.5f, 1.0f);
            FailAwareActiveSelfPower.markFail();
            return false;
        }

        // 消耗霜寒值（在蓄力开始时就消耗）
        if (!SkillCooldowns.begin(player, SKILL_ID)) return false;
        changeResourceValue(player, -BAL.i("mana_cost", MANA_COST));
        // 设置回复冷却（默认5秒；balance regen_lock_ticks 可覆盖）
        setRegenCooldown(player, BAL.i("regen_lock_ticks", REGEN_LOCK_TICKS));

        CHARGING_PLAYERS.put(player.getUuid(), new ChargingData(0, SkillCooldowns.currentCastId(player, SKILL_ID)));
        SkillBarSync.charge(player, SKILL_ID, BAL.i("charge_ticks", CHARGE_TICKS));
        
        // 播放蓄力开始音效
        AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.PLAYERS, 0.5f, 1.5f);
        
        return true;
    }
    
    /**
     * 取消蓄力（被净化时调用）
     */
    public static void cancelCharging(ServerPlayerEntity player) {
        ChargingData data = CHARGING_PLAYERS.remove(player.getUuid());
        if (data != null) {
            SkillBarSync.clear(player, SKILL_ID);
            SkillCooldowns.failed(player, SKILL_ID, data.castId);
            // 播放打断音效
            AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 0.5f, 1.5f);
        }
    }

    /**
     * 玩家断线时清理所有状态，防止内存泄漏
     */
    public static void clearPlayer(UUID uuid) {
        CHARGING_PLAYERS.remove(uuid);
    }

    /**
     * Cancel pending charges on reload. Spawned storms own their lifetime/NBT;
     * active cooldowns must not be reset by a data-pack reload.
     */
    public static void clearAll() {
        CHARGING_PLAYERS.clear();
    }

    /** A new server has a new tick clock; discard states left by the previous world. */
    public static void resetForServerStart() {
        clearAll();
    }
    
    /**
     * 每tick更新蓄力状态
     */
    public static void tick(ServerPlayerEntity player) {
        ChargingData data = CHARGING_PLAYERS.get(player.getUuid());
        if (data == null) return;
        if (!player.isAlive()) {
            cancelCharging(player);
            return;
        }
        
        // 检查是否被净化 - 如果有purified效果则取消蓄力
        if (player.hasStatusEffect(SscAddon.PURIFIED)) {
            cancelCharging(player);
            return;
        }
        
        data.chargeTicks++;
        
        // 生成蓄力粒子效果
        if (player.getWorld() instanceof ServerWorld serverWorld) {
            Vec3d pos = player.getPos();
            double angle = (data.chargeTicks * 0.3) % (Math.PI * 2);
            double radius = 0.8;
            double x = pos.x + Math.cos(angle) * radius;
            double z = pos.z + Math.sin(angle) * radius;
            // 充能态每 tick 单发：只广播 64 格（原 512 格 ParticleUtils.spawnParticles），减少远处玩家高频网络包；充能主体特效不受影响
            DecorationParticles.forced(serverWorld, player,
                    ParticleTypes.SNOWFLAKE, x, pos.y + 1, z, 1, 0, 0.1, 0, 0, 64);
        }
        
        // 蓄力完成
        if (data.chargeTicks >= BAL.i("charge_ticks", CHARGE_TICKS)) {
            releaseStorm(player, data.castId);
            CHARGING_PLAYERS.remove(player.getUuid());
        }
    }
    
    /**
     * 释放冰风暴
     */
    private static void releaseStorm(ServerPlayerEntity player, long castId) {
        if (castId < 0 || SkillCooldowns.currentCastId(player, SKILL_ID) != castId) return;
        SkillCooldowns.released(player, SKILL_ID, castId);

        // 计算准星位置（射线检测）
        Vec3d start = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d end = start.add(look.multiply(BAL.d("max_range", MAX_RANGE)));
        
        BlockHitResult hitResult = player.getWorld().raycast(new RaycastContext(
            start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player
        ));
        
        Vec3d targetPos;
        if (hitResult.getType() == HitResult.Type.BLOCK) {
            targetPos = hitResult.getPos();
        } else {
            targetPos = end;
        }
        
        // 创建冰风暴实体（绑定本次 cast：旧风暴/重登后不误伤新施放）
        FrostStormEntity storm = new FrostStormEntity(
            player.getWorld(),
            targetPos.x, targetPos.y, targetPos.z,
            player
        );
        storm.bindCast(castId);
        player.getWorld().spawnEntity(storm);
        
        // 播放释放音效
        AddonSoundRange.play(player.getWorld(), null, targetPos.x, targetPos.y, targetPos.z,
            SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, SoundCategory.PLAYERS, 1.0f, 0.8f);
        
        // 生成释放粒子
        if (player.getWorld() instanceof ServerWorld serverWorld) {
            ParticleUtils.spawnParticles(serverWorld, ParticleTypes.CLOUD,
                targetPos.x, targetPos.y + 1, targetPos.z,
                30, 1.5, 1.0, 1.5, 0.05);
        }
    }

    /**
     * 获取霜寒值
     */
    private static int getResourceValue(ServerPlayerEntity player) {
        return PowerUtils.getResourceValue(player, RESOURCE_ID);
    }

    /**
     * 修改霜寒值
     */
    private static void changeResourceValue(ServerPlayerEntity player, int change) {
        PowerUtils.changeResourceValueAndSync(player, RESOURCE_ID, change);
    }

    /**
     * 设置回复冷却（使用后5秒内无法自然回复霜寒值）
     */
    private static void setRegenCooldown(ServerPlayerEntity player, int value) {
        PowerUtils.setResourceValueAndSync(player, REGEN_COOLDOWN_ID, value);
    }

    /**
     * 蓄力数据
     */
    private static class ChargingData {
        int chargeTicks;
        final long castId;

        ChargingData(int chargeTicks, long castId) {
            this.castId = castId;
            this.chargeTicks = chargeTicks;
        }
    }
}
