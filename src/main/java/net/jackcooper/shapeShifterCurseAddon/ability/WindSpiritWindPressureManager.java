package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 风灵被动「风压领域」。
 *
 * <p>风灵周围 8 格半径内，<b>严格白名单外的生物发射的弹射物</b>（箭矢/火球/三叉戟等）
 * 速度降低 30%（×0.7）。白名单内的生物（玩家、驯服宠物、召唤物）发射的弹射物不受影响。
 * 风灵本人发射的弹射物也不受影响（owner==风灵）。
 *
 * <p>判定逻辑由 {@link WindSpiritProjectilePressureMixin}（拦 {@code ProjectileEntity.tick}）调用本类的
 * {@link #tryApplySlow(ProjectileEntity)}，每枚弹射物只处理一次（用 age + command tag 控制）。
 */
public final class WindSpiritWindPressureManager {

    // 以下均为默认值；运行时从 balance 快照读取（abilities.wind_pressure）
    private static final double RANGE = 8.0;
    private static final double SLOW_FACTOR = 0.7;
    /** 弹射物发射后前 N tick 内应用减速（超过则不再处理）。 */
    private static final int APPLY_WITHIN_AGE = 5;

    // 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
    private static final BalanceReader BAL = new BalanceReader("abilities.wind_pressure");
    /** 已减速标记（防反复减速）。 */
    static final String SLOWED_TAG = "ssc_addon_wind_slowed";
    /** 当前风灵形态在线玩家缓存：每 20t 刷新；空集 = 全服无风灵，
    //  弹射物前 5 tick 的玩家扫描直接短路（箭矢农场场景免白跑）。形态切换最多 20t 后生效，
    //  减速判定仅影响新发射弹射物，短暂误差可接受。 */
    private static final Map<RegistryKey<World>, Set<UUID>> WIND_SPIRITS = new ConcurrentHashMap<>();
    private static final Map<ServerWorld, Long> REFRESH_TICKS = new WeakHashMap<>();

    private WindSpiritWindPressureManager() {
    }

    /**
     * 由弹射物 tick mixin 调用：检查并应用风压减速。
     * 返回 true 表示已应用减速（mixin 可据此做额外处理）。
     */
    public static boolean tryApplySlow(ProjectileEntity projectile) {
        // 仅服务端处理（多人一致）
        if (projectile.getWorld().isClient()) return false;
        if (!(projectile.getWorld() instanceof ServerWorld world)) return false;

        // 发射后超过窗口期不再处理
        if (projectile.age > BAL.i("apply_within_age", APPLY_WITHIN_AGE)) return false;
        // 已减速过则跳过
        if (projectile.getCommandTags().contains(SLOWED_TAG)) return false;

        Entity ownerEntity = projectile.getOwner();
        if (ownerEntity == null) return false;

        // 寻找范围内是否有风灵：先扫玩家（数量极小）找不到直接返回，避免无风灵时
        // 每枚弹射物前 5 tick 都全实体扫描（getOtherEntities 是重调用）。
        ServerPlayerEntity windSpirit = findWindSpiritInRange(world, projectile);
        if (windSpirit == null) return false;

        // 风灵本人发射的弹射物不受影响
        if (ownerEntity == windSpirit) return false;

        // 严格白名单：owner 是受保护的（玩家/宠物/召唤物）则不减速
        if (ownerEntity instanceof LivingEntity ownerLiving) {
            if (WhitelistUtils.isProtected(windSpirit, ownerLiving)) return false;
        }

        // 应用减速
        Vec3d v = projectile.getVelocity();
        projectile.setVelocity(v.multiply(BAL.d("slow_factor", SLOW_FACTOR)));
        projectile.velocityModified = true;
        projectile.addCommandTag(SLOWED_TAG);
        return true;
    }

    /** 在范围内找一个风灵玩家。 */
    private static ServerPlayerEntity findWindSpiritInRange(ServerWorld world, Entity projectile) {
        // 只扫玩家列表（getPlayers），不做 getOtherEntities 全实体 AABB 扫描；
        // 判定与原版一致：8 格半径内且为风灵形态。
        // 先查风灵缓存，无风灵在线（常态）直接短路，
        // 免去箭矢农场场景下每枚弹射物的全玩家扫描；命中缓存后仍做实时距离判定。
        refreshWindSpirits(world);
        Set<UUID> cached = WIND_SPIRITS.get(world.getRegistryKey());
        if (cached == null || cached.isEmpty()) return null;
        for (PlayerEntity p : world.getPlayers()) {
            if (!(p instanceof ServerPlayerEntity sp)) continue;
            if (!cached.contains(p.getUuid())) continue;
            if (p.squaredDistanceTo(projectile) <= BAL.d("range", RANGE) * BAL.d("range", RANGE)) {
                return sp;
            }
        }
        return null;
    }

    /** 每 20t 重建各维度风灵在线集合（无风灵维度移除键）。 */
    private static void refreshWindSpirits(ServerWorld world) {
        long now = world.getTime();
        // 哨兵判断：首次刷新必须执行，防止 now - Long.MIN_VALUE 下溢为负导致缓存永远为空、风压减速从不生效
        Long previous = REFRESH_TICKS.get(world);
        if (previous != null && now >= previous && now - previous < 20) return;
        REFRESH_TICKS.put(world, now);
        Set<UUID> spirits = new HashSet<>();
        for (PlayerEntity p : world.getPlayers()) {
            if (p instanceof ServerPlayerEntity sp && FormUtils.isOcelotSP(sp)) {
                spirits.add(p.getUuid());
            }
        }
        if (spirits.isEmpty()) WIND_SPIRITS.remove(world.getRegistryKey());
        else WIND_SPIRITS.put(world.getRegistryKey(), spirits);
    }
    public static void clearAll() { WIND_SPIRITS.clear(); REFRESH_TICKS.clear(); }

}

