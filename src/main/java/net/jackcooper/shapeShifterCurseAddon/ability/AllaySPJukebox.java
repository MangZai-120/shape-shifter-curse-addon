package net.jackcooper.shapeShifterCurseAddon.ability;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;
import java.util.HashMap;
import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.entity.LivingEntity;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.item.AllayJukeboxItem;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;

import java.util.List;
import java.util.UUID;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.server.MinecraftServer;

/**
 * SP悦灵唱片机区域效果Tick逻辑
 * - 回血模式：每5秒给20格内白名单生物回1HP
 * - 加速模式：持续给20格内白名单生物+10%移速
 * - 每秒消耗1点充能
 * - 播放自定义音乐
 */
public class AllaySPJukebox {
    private AllaySPJukebox() {
        // Utility class
    }

    // 唱片机参数：默认与注释一致；运行时从 balance 快照读取（abilities.allay_sp_jukebox）
    public static final double RANGE = 20.0;
    private static final UUID SPEED_MODIFIER_UUID = UUID.fromString("a3b4c5d6-e7f8-9012-3456-789abcdef012");
    private static final String SPEED_MODIFIER_NAME = "allay_jukebox_speed";
    private static final double SPEED_BONUS = 0.10; // 默认；10% speed

    // 增益 status effect 刷新时长（tick）：每 5 tick 补挂一次，20t 覆盖刷新间隔保证图标常亮不闪断；
    // 黄心(ABSORPTION)用此时长：退出回血模式后停止刷新，剩余 effect 会在 ≤20t 内过期，
    // AbsorptionStatusEffect.onRemoved 会自动扣除它施加的护盾，不误删玩家其它来源护盾。
    private static final int BUFF_REFRESH_DURATION = 20;

    // 阶段 5：服务端权威快照读取（快照未初始化回退默认常量）
    private static final BalanceReader BAL =
            new BalanceReader("abilities.allay_sp_jukebox");

    public static final Identifier MUSIC = new Identifier("ssc_addon", "allay_jukebox_music");
    private record Playback(int entityId, int mode, long seed) {}
    private static final Map<UUID, Playback> PLAYING = new HashMap<>();
    private static final Map<MinecraftServer, SourceLeaseBook<LivingEntity, UUID>> SPEED_LEASES = new IdentityHashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var leases = SPEED_LEASES.get(server);
            if (leases != null) leases.expire(server.getOverworld().getTime()).forEach(AllaySPJukebox::removeSpeedModifier);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            var leases = SPEED_LEASES.remove(server);
            if (leases != null) leases.clear().forEach(AllaySPJukebox::removeSpeedModifier);
            PLAYING.clear();
        });
    }

    private static SourceLeaseBook<LivingEntity, UUID> leases(ServerPlayerEntity player) {
        return SPEED_LEASES.computeIfAbsent(player.getServer(), ignored -> new SourceLeaseBook<>());
    }

    /**
     * 只清理这个持有者的音源和速度加成。
     */
    public static void deactivate(ServerPlayerEntity player) {
        removeSpeedFromAll(player);
        stopAllMusic(player);
    }

    private static void send(ServerPlayerEntity owner, ServerPlayerEntity listener, Playback playback) {
        if (listener.networkHandler == null || !ServerPlayNetworking.canSend(listener, MUSIC)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(owner.getWorld().getRegistryKey().getValue());
        buf.writeVarInt(owner.getId());
        buf.writeUuid(owner.getUuid());
        buf.writeByte(playback == null ? -1 : playback.mode);
        if (playback != null) buf.writeLong(playback.seed);
        ServerPlayNetworking.send(listener, MUSIC, buf);
    }

    /** Called after the listener has received the owner's spawn packet. */
    public static void syncMusicTo(ServerPlayerEntity owner, ServerPlayerEntity listener) {
        Playback playback = PLAYING.get(owner.getUuid());
        if (playback != null && playback.entityId == owner.getId() && listener.getWorld() == owner.getWorld()) {
            send(owner, listener, playback);
        }
    }

    private static void broadcast(ServerPlayerEntity player, Playback playback) {
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(player)) send(player, viewer, playback);
        send(player, player, playback);
    }

    public static void stopAllMusic(ServerPlayerEntity player) {
        if (PLAYING.remove(player.getUuid()) != null) broadcast(player, null);
    }

    public static void tick(ServerPlayerEntity player) {
        if (!FormUtils.isForm(player, FormIdentifiers.ALLAY_SP)
                || SkillBlocker.isSkillBlocked(player, "allay", "jukebox_charge")) {
            if (PLAYING.containsKey(player.getUuid())) deactivate(player);
            return;
        }

        ItemStack jukeboxStack = player.getInventory().getStack(1);
        if (!jukeboxStack.isOf(SscAddon.ALLAY_JUKEBOX) || !AllayJukeboxItem.isActive(jukeboxStack)) {
            deactivate(player);
            return;
        }
        int charge = AllayJukeboxItem.getCharge(jukeboxStack);
        if (charge <= 0) {
            AllayJukeboxItem.setActive(jukeboxStack, false);
            deactivate(player);
            return;
        }

        // Consume 1 charge per second (every 20 ticks)
        if (player.age % 20 == 0) {
            AllayJukeboxItem.setCharge(jukeboxStack, charge - 1);
        }

        int mode = AllayJukeboxItem.getMode(jukeboxStack);

        Playback current = PLAYING.get(player.getUuid());
        if (current == null || current.mode != mode || current.entityId != player.getId()) {
            Playback next = new Playback(player.getId(), mode, player.getRandom().nextLong());
            PLAYING.put(player.getUuid(), next);
            broadcast(player, next);
        }

        // 性能优化：范围实体扫描(getEntitiesByClass) + buff 套用/移除 降频到每 5 tick 一次（原每 tick）。
        // applySpeedModifier 幂等（已有则跳过），回血本就每 60t、cleanup 本就每 40t（均为 5 的倍数，命中不变）；
        // 新进范围者最多晚 5t 获加速/被回血，肉眼不可察。
        if (player.age % 5 == 0) {
            List<LivingEntity> nearbyEntities = getNearbyWhitelistEntities(player);

            if (mode == AllayJukeboxItem.MODE_HEAL) {
                // Heal mode: every 3 seconds (60 ticks), heal 1 HP
                if (player.age % 60 == 0) {
                    for (LivingEntity entity : nearbyEntities) {
                        entity.heal(1.0f);
                    }
                }
                // 额外增益：抵抗 I（20% 减伤，短时刷新）+ 黄心（ABSORPTION，amplifier 0 = 4HP = 2 颗，同模式刷新）
                // 退出回血模式后停止刷新，剩余 effect 在 ≤20t 内过期，onRemoved 自动扣除它施加的护盾，不误删玩家其它护盾
                int buffRefreshDuration = BAL.i("buff_refresh_duration", BUFF_REFRESH_DURATION);
                for (LivingEntity entity : nearbyEntities) {
                    entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.RESISTANCE, buffRefreshDuration, 0, false, false, true)));
                    entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.ABSORPTION, buffRefreshDuration, 0, false, false, true)));
                }
                // Remove speed modifier when in heal mode
                removeSpeedFromAll(player);
            } else {
                // Speed mode: apply 10% speed modifier
                int buffRefreshDuration = BAL.i("buff_refresh_duration", BUFF_REFRESH_DURATION);
                for (LivingEntity entity : nearbyEntities) {
                    leases(player).renew(entity, player.getUuid(), player.getServer().getOverworld().getTime() + 20);
                    applySpeedModifier(entity);
                    // 额外增益：急迫 I（短时刷新，每 5 tick 补挂）
                    entity.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.HASTE, buffRefreshDuration, 0, false, false, true)));
                }
                // Clean up speed modifiers from entities that moved out of range
                cleanupOutOfRangeEntities(player, nearbyEntities);
            }
        }
    }

    private static List<LivingEntity> getNearbyWhitelistEntities(ServerPlayerEntity player) {
        double range = BAL.d("range", RANGE);
        Box box = new Box(
                player.getX() - range, player.getY() - range, player.getZ() - range,
                player.getX() + range, player.getY() + range, player.getZ() + range
        );

        return player.getServerWorld().getEntitiesByClass(LivingEntity.class, box, entity -> {
            double dist = entity.squaredDistanceTo(player);
            if (dist > range * range) return false;
            if (entity == player) return true;
            // Use the allay whitelist
            return AllaySPGroupHeal.isInWhitelist(player, entity);
        });
    }

    private static void applySpeedModifier(LivingEntity entity) {
        EntityAttributeInstance speedAttr = entity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr == null) return;

        EntityAttributeModifier existing = speedAttr.getModifier(SPEED_MODIFIER_UUID);
        if (existing == null) {
            speedAttr.addTemporaryModifier(new EntityAttributeModifier(
                    SPEED_MODIFIER_UUID, SPEED_MODIFIER_NAME,
                    BAL.d("speed_bonus", SPEED_BONUS), EntityAttributeModifier.Operation.MULTIPLY_TOTAL
            ));
        }
    }

    private static void removeSpeedModifier(LivingEntity entity) {
        EntityAttributeInstance speedAttr = entity.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (speedAttr == null) return;
        speedAttr.removeModifier(SPEED_MODIFIER_UUID);
    }

    private static void removeSpeedFromAll(ServerPlayerEntity player) {
        var book = SPEED_LEASES.get(player.getServer());
        if (book != null) book.release(player.getUuid()).forEach(AllaySPJukebox::removeSpeedModifier);
    }

    private static void cleanupOutOfRangeEntities(ServerPlayerEntity player, List<LivingEntity> inRange) {
        leases(player).retain(player.getUuid(), new HashSet<>(inRange))
                .forEach(AllaySPJukebox::removeSpeedModifier);
    }
}
