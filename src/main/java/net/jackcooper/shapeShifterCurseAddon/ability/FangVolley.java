package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.cooldown.SkillCooldowns;
import net.jackcooper.shapeShifterCurseAddon.entity.ThrownFangEntity;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.network.StompSync;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.sound.SalticidaeSound;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.SkillBlocker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** 首发立即出手，后续每两刻按新的视线再投一枚。 */
public final class FangVolley {
    public static final String SKILL = "ssc_addon:" + FormSkillLoadout.FANG_VOLLEY;
    private static final int INTERVAL = 2;
    private static final int LAST_THROW = 4 * INTERVAL;
    private static final Map<ServerPlayerEntity, Volley> ACTIVE = new IdentityHashMap<>();

    private record Volley(ServerWorld world, int startTick, long castId) {}

    private FangVolley() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var it = ACTIVE.entrySet().iterator(); it.hasNext();) {
                var entry = it.next();
                ServerPlayerEntity player = entry.getKey();
                Volley volley = entry.getValue();
                int elapsed = server.getTicks() - volley.startTick();
                if (player.getWorld() == volley.world() && equipped(player)
                        && SkillCooldowns.currentCastId(player, SKILL) == volley.castId()) {
                    if (elapsed == 0 || elapsed % INTERVAL != 0) continue;
                    if (throwFang(player, elapsed / INTERVAL) && elapsed < LAST_THROW) continue;
                }
                it.remove();
                finish(player, volley);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player) clear(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> clear(player));
        PlayerSessionCleanup.register((handler, server) -> clear(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    // begin 会检查 cannotStart。连掷途中仍受强控影响，但踏跃下砸的锁手不打断余下投掷。
    private static boolean equipped(ServerPlayerEntity player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && !player.hasStatusEffect(SscAddon.PURIFIED) && !player.hasStatusEffect(SscAddon.SHEEP_FORM)
                && !AbilityUseGuard.fullyControlled(player)
                && FormUtils.isForm(player, FormIdentifiers.SPIDER_SALTICIDAE)
                && FormSkillLoadout.slotOf(player, FormIdentifiers.SPIDER_SALTICIDAE, 3) >= 0;
    }

    public static void start(ServerPlayerEntity player) {
        if (!equipped(player) || player.isSleeping() || player.hasVehicle()
                || SkillBlocker.isSkillBlocked(player, "spider_salticidae", FormSkillLoadout.FANG_VOLLEY)
                || !SkillCooldowns.begin(player, SKILL)) return;
        long castId = SkillCooldowns.currentCastId(player, SKILL);
        if (!throwFang(player, 0)) {
            SkillCooldowns.failed(player, SKILL, castId);
            return;
        }
        SkillCooldowns.released(player, SKILL, castId);
        ACTIVE.put(player, new Volley(player.getServerWorld(), player.getServer().getTicks(), castId));
        SkillBarSync.countdown(player, SKILL, LAST_THROW);
    }

    private static boolean throwFang(ServerPlayerEntity player, int index) {
        if (!player.getServerWorld().spawnEntity(new ThrownFangEntity(player, (index - 2) * 10))) return false;
        StompSync.throwFang(player, index);
        SalticidaeSound.DART.play(player.getServerWorld(), player.getEyePos());
        return true;
    }

    private static void clear(ServerPlayerEntity player) {
        Volley volley = ACTIVE.remove(player);
        if (volley != null) finish(player, volley);
    }

    private static void finish(ServerPlayerEntity player, Volley volley) {
        SkillBarSync.clear(player, SKILL);
        SkillCooldowns.ended(player, SKILL, volley.castId());
    }
}
