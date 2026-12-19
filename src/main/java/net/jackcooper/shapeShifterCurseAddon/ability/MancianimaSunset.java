package net.jackcooper.shapeShifterCurseAddon.ability;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.jackcooper.shapeShifterCurseAddon.balance.BalanceReader;
import net.jackcooper.shapeShifterCurseAddon.network.SkillBarSync;
import net.jackcooper.shapeShifterCurseAddon.event.PlayerSessionCleanup;
import net.jackcooper.shapeShifterCurseAddon.mixin.entity.MobEntityGoalAccessor;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.goal.PrioritizedGoal;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;

/** The most recent cast owns the mark. A replacement entity after respawn starts unmarked. */
public final class MancianimaSunset {
    public static final int DURATION_TICKS = 200;
    private static final String SKILL = "ssc_addon:mancianima_sunset";
    public static final Identifier BLINDNESS = new Identifier("ssc_addon", "mancianima_sunset");
    private static final BalanceReader BAL = new BalanceReader("abilities.mancianima_sunset");
    private static final Map<LivingEntity, Mark> ACTIVE = new IdentityHashMap<>();
    private static final Set<MemoryModuleType<?>> COMBAT_MEMORIES = Set.of(
            MemoryModuleType.ATTACK_TARGET, MemoryModuleType.ANGRY_AT, MemoryModuleType.UNIVERSAL_ANGER,
            MemoryModuleType.HURT_BY, MemoryModuleType.HURT_BY_ENTITY, MemoryModuleType.NEAREST_ATTACKABLE,
            MemoryModuleType.ROAR_TARGET, MemoryModuleType.RAM_TARGET);

    private MancianimaSunset() {}

    public interface BlindedBrain {
        void ssca$setSunset(boolean active);
    }

    private record Mark(ServerPlayerEntity caster, long expiresAt) {
        boolean expired(LivingEntity victim) {
            return victim.getWorld().getTime() >= expiresAt;
        }
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
        PlayerSessionCleanup.register((handler, server) -> leave(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> leave(player));
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (player instanceof ServerPlayerEntity caster
                    && !FormIdentifiers.FAMILIAR_FOX_MANCIANIMA.equals(current.getFormID())) {
                clearCasts(caster);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    public static void apply(ServerPlayerEntity caster, LivingEntity victim) {
        int duration = BAL.i("duration_ticks", DURATION_TICKS);
        if (duration <= 0 || !victim.isAlive() || caster.getWorld() != victim.getWorld()) return;
        Mark old = ACTIVE.put(victim, new Mark(caster, victim.getWorld().getTime() + duration));
        if (old != null && old.caster != caster) SkillBarSync.clear(old.caster, SKILL);
        SkillBarSync.countdown(caster, SKILL, duration);
        if (victim instanceof ServerPlayerEntity player) sync(player, duration);
        if (victim instanceof MobEntity mob) blind(mob);
    }

    public static boolean isMarkedBy(LivingEntity victim, ServerPlayerEntity caster) {
        Mark mark = ACTIVE.get(victim);
        return mark != null && mark.caster == caster && !mark.expired(victim);
    }

    public static boolean isActive(LivingEntity victim) {
        if (victim.getWorld().isClient || ACTIVE.isEmpty()) return false;
        Mark mark = ACTIVE.get(victim);
        return mark != null && !mark.expired(victim);
    }

    public static boolean hasActiveCast(ServerPlayerEntity caster) {
        for (var entry : ACTIVE.entrySet()) {
            if (entry.getValue().caster == caster && !entry.getValue().expired(entry.getKey())) return true;
        }
        return false;
    }

    public static void clear(LivingEntity victim) {
        Mark mark = ACTIVE.remove(victim);
        if (mark != null) release(victim, mark);
    }

    private static void leave(ServerPlayerEntity player) {
        clear(player);
        clearCasts(player);
    }

    private static void clearCasts(ServerPlayerEntity caster) {
        if (ACTIVE.isEmpty()) return;
        var iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getValue().caster != caster) continue;
            release(entry.getKey(), entry.getValue());
            iterator.remove();
        }
    }

    private static void tick() {
        if (ACTIVE.isEmpty()) return;
        var iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            LivingEntity victim = entry.getKey();
            Mark mark = entry.getValue();
            if (mark.expired(victim) || !victim.isAlive() || !mark.caster.isAlive()
                    || mark.caster.getWorld() != victim.getWorld()) {
                release(victim, mark);
                iterator.remove();
            } else if (victim instanceof MobEntity mob) {
                suppressAggro(mob);
            }
        }
    }

    private static void release(LivingEntity victim, Mark mark) {
        SkillBarSync.clear(mark.caster, SKILL);
        if (victim instanceof ServerPlayerEntity player) sync(player, 0);
        if (victim instanceof MobEntity mob) ((BlindedBrain) mob.getBrain()).ssca$setSunset(false);
    }

    private static void sync(ServerPlayerEntity player, int duration) {
        if (player.networkHandler == null || !player.networkHandler.isConnectionOpen()) return;
        if (!ServerPlayNetworking.canSend(player, BLINDNESS)) return;
        var buf = PacketByteBufs.create();
        buf.writeIdentifier(player.getWorld().getRegistryKey().getValue());
        buf.writeUuid(player.getUuid());
        buf.writeVarInt(duration);
        ServerPlayNetworking.send(player, BLINDNESS, buf);
    }

    public static boolean blocksMemory(MemoryModuleType<?> memory) {
        return COMBAT_MEMORIES.contains(memory);
    }

    private static void blind(MobEntity mob) {
        var lamp = SoulLanternTaunt.current(mob);
        if (lamp != null) SoulLanternTaunt.release(mob, lamp);
        ((MobEntityGoalAccessor) mob).ssca$getTargetSelector().getRunningGoals().forEach(PrioritizedGoal::stop);
        mob.getNavigation().stop();
        Brain<?> brain = mob.getBrain();
        ((BlindedBrain) brain).ssca$setSunset(true);
        for (MemoryModuleType<?> memory : COMBAT_MEMORIES) brain.forget(memory);
        brain.forget(MemoryModuleType.WALK_TARGET);
        brain.forget(MemoryModuleType.LOOK_TARGET);
        suppressAggro(mob);
    }

    // Revenge, neutral anger and boss targets can be written independently of MobEntity.setTarget.
    private static void suppressAggro(MobEntity mob) {
        if (mob.getTarget() != null) mob.setTarget(null);
        if (mob.getAttacker() != null) mob.setAttacker(null);
        MancianimaAggroTracker.forget(mob.getUuid());
        if (mob instanceof Angerable angry && (angry.getAngryAt() != null || angry.hasAngerTime())) {
            angry.stopAnger();
        }
        if (mob instanceof WardenEntity warden) {
            warden.getAngerManager().getPrimeSuspect().ifPresent(warden::removeSuspect);
        }
        if (mob instanceof WitherEntity wither) {
            for (int head = 0; head < 3; head++) {
                if (wither.getTrackedEntityId(head) != 0) wither.setTrackedEntityId(head, 0);
            }
        }
        if (mob instanceof EnderDragonEntity dragon
                && dragon.getPhaseManager().getCurrent().getType() == PhaseType.STRAFE_PLAYER) {
            dragon.getPhaseManager().setPhase(PhaseType.HOLDING_PATTERN);
        }
    }
}
