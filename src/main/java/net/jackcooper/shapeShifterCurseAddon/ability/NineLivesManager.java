/*
 * Copyright (c) 2026 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * Licensed under the GNU Affero General Public License v3.0 (AGPL-3.0).
 */
package net.jackcooper.shapeShifterCurseAddon.ability;

import static net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers.fromAbility;

import net.jackcooper.shapeShifterCurseAddon.sound.AddonSoundRange;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.TrinketUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.DecorationParticles;
import net.jackcooper.shapeShifterCurseAddon.spell.OcelotSpellLink;

/**
 * 朔望「九命」核心管理器（服务端权威）。
 * <p>
 * 机制：<b>被动死亡触发</b>——致死伤害时若剩余命数 &gt; 0，消耗 1 命并原地复活
 * （回 6 血 + 6 颗黄心吸收 30s + 1s 无敌 + 全员可闻的复活音效/特效）；自身九命触发后的 3s 内可由同命额外保护一次。
 * 默认可额外复活 8 次；<b>脱离战斗</b>（10s 未受伤/未攻击）后每 20s 回 1 命；重生后补至配置上限。
 * 全部判定在服务端，多人一致。
 */
public final class NineLivesManager {
    // ==== 以下常量为默认值；运行时从 balance 快照读取（scope: abilities.nine_lives，数据包可覆盖）====
    private static final int MAX_LIVES = 8;             // 默认命数上限
    private static final int REGEN_INTERVAL = 400;      // 默认：脱战每 20s 回 1 命
    private static final int OUT_OF_COMBAT_TICKS = 200; // 默认：10s 未战斗算脱战
    private static final int REVIVE_CD_TICKS = 60;      // 默认：复活后 3s 内不重复触发自身九命
    private static final int INVULN_TICKS = 20;         // 默认：复活后 1s 无敌
    private static final float REVIVE_HEAL = 6.0f;      // 默认：复活回血
    private static final int ABSORB_DURATION = 600;     // 默认：6 颗黄心吸收持续 30s
    private static final int ABSORB_AMPLIFIER = 2;      // 默认：Absorption III = 6 颗黄心
    private static final float REVIVE_HEAL_NECKLACE = 8.0f; // 默认：戴朔望专属项链复活回血 8
    private static final int INVULN_TICKS_NECKLACE = 36;    // 默认：戴朔望专属项链复活无敌 1.8s

    /** 服务端权威 balance 快照读取（快照未初始化时回退上方默认常量）。 */
    private static final BalanceReader BAL = new BalanceReader("abilities.nine_lives");

    private static final Map<UUID, Long> LAST_COMBAT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> REVIVE_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> INVULN_END = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> REGEN_ACC = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> RESPAWN_REFILL = new ConcurrentHashMap<>();

    private NineLivesManager() {
    }

    static int lives(ServerPlayerEntity player) {
        return PowerUtils.getResourceValue(player, FormIdentifiers.OCELOT_NOVA_NINE_LIVES);
    }

    static int maxLives() {
        return BAL.i("max_lives", MAX_LIVES);
    }

    static void spend(ServerPlayerEntity player) {
        PowerUtils.changeResourceValueAndSync(player, FormIdentifiers.OCELOT_NOVA_NINE_LIVES, -1);
        if (lives(player) == 0) NovaRescue.endAll(player);
    }

    public static void init() {
        NovaHunt.register();
        NovaRescue.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                tickPlayer(p);
            }
        });
        // 断线清理状态表：防止离线玩家条目残留（缓慢泄漏），也避免重连后残留旧 CD/蓄力起点
        PlayerSessionCleanup.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            LAST_COMBAT.remove(id);
            REVIVE_TICK.remove(id);
            INVULN_END.remove(id);
            REGEN_ACC.remove(id);
            RESPAWN_REFILL.remove(id);
        });
        // 留到服务端 tick 补满，等待重生玩家的九命资源就绪。
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive) return;
            UUID id = newPlayer.getUuid();
            INVULN_END.remove(id);
            REVIVE_TICK.remove(id);
            RESPAWN_REFILL.put(id, Boolean.TRUE);
        });
    }

    /** 标记进入战斗（受伤或攻击时调用）。 */
    public static void markCombat(ServerPlayerEntity player) {
        LAST_COMBAT.put(player.getUuid(), player.getWorld().getTime());
    }

    /** 是否脱离战斗（超过 10s 未战斗）。 */
    public static boolean isOutOfCombat(ServerPlayerEntity player) {
        long last = LAST_COMBAT.getOrDefault(player.getUuid(), Long.MIN_VALUE / 2);
        return player.getWorld().getTime() - last > BAL.i("out_of_combat_ticks", OUT_OF_COMBAT_TICKS);
    }

    /** 复活后无敌窗口（此期间 mixin 取消一切伤害）；时长由复活时是否戴朔望专属项链决定（1s / 1.8s）。 */
    public static boolean isInvulnerable(ServerPlayerEntity player) {
        long end = INVULN_END.getOrDefault(player.getUuid(), Long.MIN_VALUE / 2);
        return player.getWorld().getTime() < end;
    }

    /**
     * 致死伤害时尝试用九命复活。返回 true 表示已复活（调用方应取消本次死亡）。
     */
    public static boolean tryRevive(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        long rev = REVIVE_TICK.getOrDefault(player.getUuid(), Long.MIN_VALUE / 2);
        if (now - rev < BAL.i("revive_cd_ticks", REVIVE_CD_TICKS)) {
            return false; // 复活间隔内转交同命判定
        }
        int lives = lives(player);
        if (lives <= 0) {
            return false; // 无命可用，交给其余免死机制
        }
        doRevive(player);
        return true;
    }

    /**
     * 舍身自爆专用复活：绕过复活 cd（保证「必定复活」），仅要求尚有命数。
     * 供 {@link NovaSkillManager} 引爆时对自己调用——自己也被炸倒，但九命必定接住，净消耗 1 命。
     */
    public static void reviveForSelfDetonate(ServerPlayerEntity player) {
        int lives = lives(player);
        if (lives <= 0) {
            return; // 发动门控已保证有命；万一无命则不复活（也不真死，自己不受本次自爆影响）
        }
        doRevive(player);
    }

    /**
     * 复活核心：消耗 1 命 + 回血 + 6 颗黄心 30s + 无敌 + 全员可闻的图腾音效/特效。
     * 戴朔望专属项链「轮回猫瞳」时：回血 6→8、无敌 1s→1.8s，并在复活瞬间震退+减速周围敌人。
     */
    static void doRevive(ServerPlayerEntity player) {
        spend(player);
        restore(player, true);
    }

    static void restore(ServerPlayerEntity player, boolean ownLife) {
        boolean hasNecklace = ownLife && TrinketUtils.isWearing(player, SscAddon.NOVA_REVIVE_NECKLACE);
        float heal = hasNecklace
                ? (float) BAL.d("revive_heal_necklace", REVIVE_HEAL_NECKLACE)
                : (float) BAL.d("revive_heal", REVIVE_HEAL);
        int invuln = hasNecklace
                ? BAL.i("invuln_ticks_necklace", INVULN_TICKS_NECKLACE)
                : BAL.i("invuln_ticks", INVULN_TICKS);
        long now = player.getWorld().getTime();
        player.setHealth(heal);
        int amplifier = BAL.i("absorb_amplifier", ABSORB_AMPLIFIER);
        player.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.ABSORPTION,
                BAL.i("absorb_duration", ABSORB_DURATION), amplifier, false, false, true)));
        // 三秒内再次获救时同等级吸收只会续时，需要补足已耗尽的黄心。
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4f * (amplifier + 1)));
        INVULN_END.put(player.getUuid(), now + invuln);
        if (!ownLife) return;
        REVIVE_TICK.put(player.getUuid(), now);
        OcelotSpellLink.onNineLivesRevive(player);
        markCombat(player);
        // 复活音效：全员可闻（第一参 null），音量适中（0.6）避免过响
        AddonSoundRange.play(player.getWorld(), null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 0.6F, 1.2F);
        if (player.getWorld() instanceof ServerWorld sw) {
            DecorationParticles.spawn(sw, player, ParticleTypes.TOTEM_OF_UNDYING,
                    player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.6, 0.4, 0.2);
            if (hasNecklace) {
                reviveBurst(player, sw);
            }
        }
    }

    /** 朔望专属项链专属：复活瞬间对周围 4 格内非白名单敌人震退 + 减速，给自己喘息空间。 */
    private static void reviveBurst(ServerPlayerEntity player, ServerWorld sw) {
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class,
                player.getBoundingBox().expand(4.0), e -> e != player && e.isAlive())) {
            if (WhitelistUtils.isProtected(player, e)) {
                continue;
            }
            double dx = e.getX() - player.getX();
            double dz = e.getZ() - player.getZ();
            if (dx * dx + dz * dz < 1.0e-4) {
                dx = player.getRotationVector().x;
                dz = player.getRotationVector().z;
            }
            e.takeKnockback(0.8, -dx, -dz);
            e.velocityModified = true;
            e.addStatusEffect(fromAbility(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1, false, true, true)), player);
        }
        // owner 打标：仅本人第一人称避让，他人视角原样
        DecorationParticles.spawn(sw, player, ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 0.5, player.getZ(), 8, 1.5, 0.3, 1.5, 0.0);
        AddonSoundRange.play(sw, null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 0.8F);
    }

    private static void tickPlayer(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        if (!FormUtils.isForm(player, FormIdentifiers.OCELOT_NOVA)) {
            RESPAWN_REFILL.remove(id);
            REGEN_ACC.remove(id);
            return;
        }
        int maxLives = maxLives();
        if (RESPAWN_REFILL.containsKey(id) && ResourceBars.hasPowerId(player, FormIdentifiers.OCELOT_NOVA_NINE_LIVES)) {
            PowerUtils.setResourceValueAndSync(player, FormIdentifiers.OCELOT_NOVA_NINE_LIVES, maxLives);
            NovaHunt.clearPaws(player);
            RESPAWN_REFILL.remove(id);
        }
        int lives = lives(player);
        if (lives <= 0 || lives >= maxLives) {
            REGEN_ACC.remove(id);
            return;
        }
        if (!isOutOfCombat(player)) {
            return; // 战斗中不恢复
        }
        int acc = REGEN_ACC.getOrDefault(id, 0) + 1;
        if (acc >= BAL.i("regen_interval", REGEN_INTERVAL)) {
            NovaHunt.gainLife(player);
            acc = 0;
        }
        REGEN_ACC.put(id, acc);
    }
}
