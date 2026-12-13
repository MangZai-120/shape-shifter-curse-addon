package net.jackcooper.shapeShifterCurseAddon.ability;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.entity.LivingEntity;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.StopSoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Box;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.item.AllayJukeboxItem;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;

import java.util.List;
import java.util.UUID;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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

    // Track per-player: -1 = not playing, 0 = speed music, 1 = heal music
    private static final ConcurrentHashMap<UUID, Integer> playerMusicState = new ConcurrentHashMap<>();
    private static final Map<MinecraftServer, SourceLeaseBook<LivingEntity, UUID>> SPEED_LEASES = new IdentityHashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var leases = SPEED_LEASES.get(server);
            if (leases != null) leases.expire(server.getOverworld().getTime()).forEach(AllaySPJukebox::removeSpeedModifier);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            var leases = SPEED_LEASES.remove(server);
            if (leases != null) leases.clear().forEach(AllaySPJukebox::removeSpeedModifier);
            playerMusicState.clear();
        });
    }

    private static SourceLeaseBook<LivingEntity, UUID> leases(ServerPlayerEntity player) {
        return SPEED_LEASES.computeIfAbsent(player.getServer(), ignored -> new SourceLeaseBook<>());
    }

    /**
     * 玩家断线时清理音乐状态并移除速度加成，防止内存泄漏和其他玩家永久保留速度buff
     */
    public static void onPlayerDisconnect(ServerPlayerEntity player) {
        removeSpeedFromAll(player);
        Integer currentState = playerMusicState.remove(player.getUuid());
        if (currentState != null && currentState != -1) {
            stopAllMusic(player);
            playerMusicState.remove(player.getUuid());
        }
    }

    /**
     * 收集应当听到该唱片机音乐的玩家：持有者本人 + 追踪持有者的所有玩家（即附近能看到他的玩家）。
     * PlayerLookup.tracking 不含玩家自己，故手动加入持有者。
     * 修复：客机播放时其他人听不见（原先只发持有者）——改为向附近玩家范围广播，主客机一致。
     */
    private static Set<ServerPlayerEntity> getAudience(ServerPlayerEntity player) {
        Set<ServerPlayerEntity> audience = new HashSet<>(PlayerLookup.tracking(player));
        audience.add(player);
        return audience;
    }

    /**
     * Stop all jukebox music for a player by sending StopSoundS2CPacket
     */
    public static void stopAllMusic(ServerPlayerEntity player) {
        // 向持有者 + 附近所有玩家发停止包，保证范围广播的音乐对所有听众都能停下（主客机一致）
        for (ServerPlayerEntity audience : getAudience(player)) {
            audience.networkHandler.sendPacket(new StopSoundS2CPacket(SscAddon.ALLAY_HEAL_MUSIC_ID, SoundCategory.RECORDS));
            audience.networkHandler.sendPacket(new StopSoundS2CPacket(SscAddon.ALLAY_SPEED_MUSIC_ID, SoundCategory.RECORDS));
        }
        playerMusicState.put(player.getUuid(), -1);
    }

    /**
     * Stop old music and immediately play the new mode's music from the beginning
     */
    private static void switchMusic(ServerPlayerEntity player, int newMode) {
        SoundEvent newSound = (newMode == AllayJukeboxItem.MODE_SPEED) ? SscAddon.ALLAY_SPEED_MUSIC_EVENT : SscAddon.ALLAY_HEAL_MUSIC_EVENT;
        RegistryEntry<SoundEvent> entry = Registries.SOUND_EVENT.getEntry(newSound);
        // 所有听众用同一随机种子，保证范围内玩家听到的音乐起播一致
        long seed = player.getRandom().nextLong();
        // 向持有者和追踪者广播：只停止本功能两个明确的音乐 ID，再播放新模式。
        for (ServerPlayerEntity audience : getAudience(player)) {
            audience.networkHandler.sendPacket(new StopSoundS2CPacket(SscAddon.ALLAY_HEAL_MUSIC_ID, SoundCategory.RECORDS));
            audience.networkHandler.sendPacket(new StopSoundS2CPacket(SscAddon.ALLAY_SPEED_MUSIC_ID, SoundCategory.RECORDS));
            // 音量 0.12（原 0.06 的 2 倍）；用实体跟踪音效包，让音乐声源跟随持有者移动（而非钉在释放位置）
            audience.networkHandler.sendPacket(AddonSoundRange.trackingPacket(entry, SoundCategory.RECORDS,
                    player, 0.25f, 1.0f, seed));
        }

        playerMusicState.put(player.getUuid(), newMode);
    }


    /**
     * Called every tick for each allay_sp player from the server tick event
     */
    public static void tick(ServerPlayerEntity player) {
        // 廉价形态门控前置：先判形态再查 SkillBlocker（字符串拼接 + commandTags 线性扫描），
        // 非悦灵 SP 玩家每 tick 只花一次 CCA 查询（原还要先过 SkillBlocker 才判形态）
        IForm currentForm = FormUtils.getCurrentForm(player);
        boolean isAllaySp = currentForm != null && currentForm.getFormID().equals(FormIdentifiers.ALLAY_SP);
        if (!isAllaySp) {
            Integer currentState = playerMusicState.getOrDefault(player.getUuid(), -1);
            if (currentState != -1) {
                stopAllMusic(player);
                removeSpeedFromAll(player);
            }
            return;
        }
        if (SkillBlocker.isSkillBlocked(player, "allay", "jukebox_charge")) {
            return;
        }

        // Find jukebox item in inventory (should be in slot 1)
        ItemStack jukeboxStack = player.getInventory().getStack(1);
        
        // If item is missing, treat as inactive -> cleanup
        if (!jukeboxStack.isOf(SscAddon.ALLAY_JUKEBOX)) {
            Integer currentState = playerMusicState.getOrDefault(player.getUuid(), -1);
            if (currentState != -1) {
                stopAllMusic(player);
                removeSpeedFromAll(player);
            }
            return;
        }

        boolean isActive = AllayJukeboxItem.isActive(jukeboxStack);

        if (!isActive) {
            // Remove speed modifiers from all nearby entities when deactivated
            removeSpeedFromAll(player);
            // Stop music if it was playing
            Integer lastState = playerMusicState.get(player.getUuid());
            if (lastState != null && lastState != -1) {
                stopAllMusic(player);
            }
            return;
        }

        int charge = AllayJukeboxItem.getCharge(jukeboxStack);
        if (charge <= 0) {
            // Out of charge, deactivate
            AllayJukeboxItem.setActive(jukeboxStack, false);
            removeSpeedFromAll(player);
            stopAllMusic(player);
            return;
        }

        // Consume 1 charge per second (every 20 ticks)
        if (player.age % 20 == 0) {
            AllayJukeboxItem.setCharge(jukeboxStack, charge - 1);
        }

        int mode = AllayJukeboxItem.getMode(jukeboxStack);

        // ===== Music: 每 tick 检测 mode 变化（不依赖实体扫描，保证切模即时） =====
        Integer lastMusicMode = playerMusicState.getOrDefault(player.getUuid(), -1);
        if (lastMusicMode != mode) {
            // Mode changed or first time: stop old, play new immediately
            switchMusic(player, mode);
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
