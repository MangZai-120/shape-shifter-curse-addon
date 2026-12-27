/*
 * Copyright (c) 2026 MangZai-120
 * This file is part of the "shape shifter curse addon" project.
 * SPDX-License-Identifier: LicenseRef-AGPLNC-1.0
 */
package net.jackcooper.shapeShifterCurseAddon.ability;

import net.onixary.shapeShifterCurseFabric.util.CustomEdibleUtils;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.List;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.minecraft.item.Item;

/**
 * 寄生果蝠形态吃种子机制：
 *   1. 复用原版 SSC 的 {@code shape-shifter-curse:custom_edible} power（form_bat_parasitic_fruit_seed_eat.json）
 *      把种子物品标记成可吃食物，原版吃食物动画接管"持续约 1.6 秒进度"的视觉表现；
 *   2. 玩家面对方块时 BlockItem.useOnBlock 默认会触发种植；本类用 UseBlockCallback 在玩家潜行 + 持种子 +
 *      寄生果蝠形态时直接转调 ItemStack.use(...)，绕过种植走食物分支；
 *   3. 实际"加能量 + 推配额"在 {@link #onSeedEaten(ServerPlayerEntity)} 中完成，由
 *      ItemStack.finishUsing 的 mixin 在吃食物完成时调用；
 *   4. 配额：每 3 分钟最多吃 8 颗，超额时红字 actionBar 提示且不进入吃食流程。
 */
public final class SeedEnergyEatingHandler {

    /** 视为可"吃"的原版种子物品集合（与 form_bat_parasitic_fruit_seed_eat.json 列表对齐）。 */
    public static final Set<Item> EDIBLE_SEEDS = Set.of(
            Items.MELON_SEEDS,
            Items.PUMPKIN_SEEDS,
            Items.BEETROOT_SEEDS,
            Items.WHEAT_SEEDS,
            Items.TORCHFLOWER_SEEDS,
            Items.PITCHER_POD
    );

    /** 配额窗口：3 分钟（未登记，不开放）。 */
    private static final long QUOTA_WINDOW_TICKS = 60L * 20L * 3L;
    /** 配额上限：3 分钟内最多 8 次；默认值，运行时从 balance 快照读取（abilities.parasitic_seed_system）。 */
    private static final int QUOTA_LIMIT = 8;
    /** 超额提示节流（未登记，不开放）。 */
    private static final int OVER_QUOTA_HINT_COOLDOWN_TICKS = 40;

    /** balance 快照读取（快照未初始化回退默认常量） */
    private static final BalanceReader BAL = new BalanceReader("abilities.parasitic_seed_system");

    /** 每个玩家近期完成时间戳队列（3 分钟滑动窗口配额）。 */
    private static final Map<UUID, Deque<Long>> RECENT_EATS = new HashMap<>();
    /** 上次发送"吃不下了"提示的 tick，避免每 tick 刷屏。 */
    private static final Map<UUID, Long> LAST_OVER_QUOTA_HINT_TICK = new HashMap<>();

    private SeedEnergyEatingHandler() {
    }

    public static void register() {
        // 玩家面对方块持种子时，原版会优先触发 BlockItem.useOnBlock 种植；
        // 在寄生果蝠潜行场景下，主动转调 ItemStack.use 进入食物分支
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (!player.isSneaking()) return ActionResult.PASS;
            ItemStack stack = player.getStackInHand(hand);
            if (!prepareSeed(player, stack)) return ActionResult.PASS;
            if (player instanceof ServerPlayerEntity sp && !canEat(sp)) return ActionResult.FAIL;
            return stack.use(world, player, hand).getResult();
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (prepareSeed(player, stack) && player instanceof ServerPlayerEntity sp && !canEat(sp)) {
                return TypedActionResult.fail(stack);
            }
            return TypedActionResult.pass(stack);
        });
    }

    public static boolean prepareSeed(PlayerEntity player, ItemStack stack) {
        if (stack.isEmpty() || !EDIBLE_SEEDS.contains(stack.getItem()) || !ResourceBars.has(player, BarKeys.SEED)) {
            return false;
        }
        // A client can try to eat immediately after the power sync, before SSC's periodic refresh.
        if (CustomEdibleUtils.getPowerFoodComponent(player, stack) == null) {
            CustomEdibleUtils.ReloadPlayerCustomEdible(player);
        }
        return true;
    }

    /** Recheck at completion because regeneration may fill the bar during the eating animation. */
    public static boolean canEat(ServerPlayerEntity player) {
        long now = player.getWorld().getTime();
        pruneQuota(player.getUuid(), now);
        Deque<Long> recent = RECENT_EATS.get(player.getUuid());
        if (recent != null && recent.size() >= BAL.i("quota_limit", QUOTA_LIMIT)) {
            sendOverQuotaHint(player, now);
            return false;
        }
        return ResourceBars.get(player, BarKeys.SEED) < ResourceBars.maxOf(player, BarKeys.SEED);
    }

    public static void onSeedEaten(ServerPlayerEntity player) {
        ResourceBars.gain(player, BarKeys.SEED, 1);
        RECENT_EATS.computeIfAbsent(player.getUuid(), k -> new ArrayDeque<>()).addLast(player.getWorld().getTime());
    }

    private static void pruneQuota(UUID uuid, long now) {
        Deque<Long> recent = RECENT_EATS.get(uuid);
        if (recent == null) return;
        while (!recent.isEmpty() && now - recent.peekFirst() >= QUOTA_WINDOW_TICKS) {
            recent.pollFirst();
        }
    }

    private static void sendOverQuotaHint(ServerPlayerEntity sp, long now) {
        Long last = LAST_OVER_QUOTA_HINT_TICK.get(sp.getUuid());
        if (last != null && now - last < OVER_QUOTA_HINT_COOLDOWN_TICKS) return;
        LAST_OVER_QUOTA_HINT_TICK.put(sp.getUuid(), now);
        sp.sendMessage(Text.translatable("msg.ssc_addon.seed_eat_too_much")
                .formatted(Formatting.RED), true);
    }

    /** Keep unexpired quotas across reconnects; discard only entries whose window has elapsed. */
    public static void pruneAll(long now) {
        for (UUID uuid : List.copyOf(RECENT_EATS.keySet())) {
            pruneQuota(uuid, now);
            Deque<Long> recent = RECENT_EATS.get(uuid);
            if (recent != null && recent.isEmpty()) RECENT_EATS.remove(uuid);
        }
        LAST_OVER_QUOTA_HINT_TICK.values().removeIf(t -> now - t >= OVER_QUOTA_HINT_COOLDOWN_TICKS);
    }

    public static void clearAll() {
        RECENT_EATS.clear();
        LAST_OVER_QUOTA_HINT_TICK.clear();
    }

}
