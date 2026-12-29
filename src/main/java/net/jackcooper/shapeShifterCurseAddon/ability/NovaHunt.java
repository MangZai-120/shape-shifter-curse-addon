package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.jackcooper.shapeShifterCurseAddon.util.WhitelistUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class NovaHunt {
    private static final Identifier PAWS = FormIdentifiers.OCELOT_NOVA_PAWS;
    private static final int ASSIST_TICKS = 200;
    private static final Map<UUID, Map<UUID, Long>> ASSISTS = new HashMap<>();

    private NovaHunt() {}

    // One source per cast. Only an eligible mob death spends that cast's paw credit.
    static final class Detonation extends DamageSource {
        private boolean pawGranted;

        Detonation(DamageSource explosion) {
            super(explosion.getTypeRegistryEntry(), explosion.getSource(), explosion.getAttacker());
        }
    }

    static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(NovaHunt::death);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ASSISTS.clear());
        PlayerSessionCleanup.register((handler, server) -> forget(handler.player.getUuid()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ASSISTS.isEmpty() || server.getTicks() % 20 != 0) return;
            long now = server.getOverworld().getTime();
            ASSISTS.values().removeIf(hits -> {
                hits.values().removeIf(end -> end < now);
                return hits.isEmpty();
            });
        });
    }

    private static void forget(UUID player) {
        ASSISTS.remove(player);
        for (var hits : ASSISTS.values()) hits.remove(player);
    }

    private static boolean nova(ServerPlayerEntity player) {
        return player != null && player.isAlive() && !player.isSpectator()
                && FormUtils.isForm(player, FormIdentifiers.OCELOT_NOVA);
    }

    private static boolean enemy(ServerPlayerEntity attacker, ServerPlayerEntity target) {
        return attacker != target && !target.isCreative() && !target.isSpectator()
                && !attacker.isTeammate(target) && attacker.shouldDamagePlayer(target)
                && !AllaySPGroupHeal.isInWhitelist(attacker.getCommandTags(), target.getUuid());
    }

    // 实际扣掉生命或黄心才会调用。按攻击者去重，最后一击与助攻共享一份记录。
    public static void recordHit(ServerPlayerEntity victim, DamageSource source) {
        if (source.getAttacker() instanceof ServerPlayerEntity attacker && nova(attacker) && enemy(attacker, victim)) {
            ASSISTS.computeIfAbsent(victim.getUuid(), id -> new HashMap<>())
                    .put(attacker.getUuid(), victim.getWorld().getTime() + ASSIST_TICKS);
        }
    }

    private static void death(LivingEntity victim, DamageSource source) {
        ServerPlayerEntity killer = source.getAttacker() instanceof ServerPlayerEntity player ? player : null;
        if (victim instanceof ServerPlayerEntity target) {
            var hits = ASSISTS.remove(target.getUuid());
            if (nova(killer) && enemy(killer, target)) gainLife(killer);
            if (hits != null) {
                long now = target.getWorld().getTime();
                for (var hit : hits.entrySet()) {
                    if (hit.getValue() < now) continue;
                    var helper = target.getServerWorld().getServer().getPlayerManager().getPlayer(hit.getKey());
                    if (helper != killer && nova(helper) && enemy(helper, target)) gainLife(helper);
                }
            }
            forget(target.getUuid());
            return;
        }
        if (!(victim instanceof MobEntity) || !nova(killer) || victim.isTeammate(killer)
                || NpcCombatEnhancements.owner(victim) == killer || WhitelistUtils.isProtected(killer, victim)) return;
        if (NineLivesManager.lives(killer) >= NineLivesManager.maxLives()) return;
        if (source instanceof Detonation blast) {
            if (blast.pawGranted) return;
            blast.pawGranted = true;
        }
        int paws = PowerUtils.getResourceValue(killer, PAWS) + 1;
        if (paws >= 3) {
            clearPaws(killer);
            gainLife(killer);
        } else PowerUtils.setResourceValueAndSync(killer, PAWS, paws);
    }

    static void gainLife(ServerPlayerEntity player) {
        int lives = NineLivesManager.lives(player);
        int cap = NineLivesManager.maxLives();
        if (lives < cap) PowerUtils.changeResourceValueAndSync(player, FormIdentifiers.OCELOT_NOVA_NINE_LIVES, 1);
        if (lives + 1 >= cap) clearPaws(player);
    }

    static void clearPaws(ServerPlayerEntity player) {
        if (PowerUtils.getResourceValue(player, PAWS) != 0) PowerUtils.setResourceValueAndSync(player, PAWS, 0);
    }
}
