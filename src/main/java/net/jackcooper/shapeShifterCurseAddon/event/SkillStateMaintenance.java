package net.jackcooper.shapeShifterCurseAddon.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.jackcooper.shapeShifterCurseAddon.ability.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.onixary.shapeShifterCurseFabric.event.SSCEvent;

/** Lifecycle cleanup for transient skill data. Unexpired quotas and persistent resources are retained. */
public final class SkillStateMaintenance {
    private SkillStateMaintenance() {}

    private static void clearAttunement(ServerPlayerEntity player) {
        BoughAttunement.clear(player);
        DeerSkills.clear(player);
        OrcafisEscort.clear(player);
    }

    public static void init() {
        PlayerSessionCleanup.register((handler, server) -> {
            OrcafisEscort.disconnect(handler.player);
            clearAttunement(handler.player);
            BatDesmodusBloodThirst.clearPlayer(handler.player.getUuid());
            ParasiticCombatTracker.clearPlayer(handler.player.getUuid());
        });
        SSCEvent.FORM_CHANGE_END.register((player, previous, current) -> {
            if (player instanceof ServerPlayerEntity serverPlayer && (previous == null || current == null
                    || !previous.getFormID().equals(current.getFormID()))) clearAttunement(serverPlayer);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> {
            clearAttunement(player);
            OrcafisBabySkills.clear(player);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((previous, current, alive) -> clearAttunement(previous));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            MancianimaAggroTracker.forget(entity.getUuid());
            if (entity instanceof ServerPlayerEntity player) {
                clearAttunement(player);
                NightmareFearManager.onCasterRemoved(player);
                ControlledAbilityInterruption.cancelTransient(player);
                AnubisWolfSpDeathDomain.clearPlayer(player);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) ->
                MancianimaAggroTracker.forget(entity.getUuid()));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof LivingEntity living) {
                NightmareFearManager.removeOrphanedSlow(living);
                if (living instanceof MerchantEntity merchant) MancianimaPassive.removeFleeSlow(merchant);
                AnubisWolfSpDeathDomain.removeLegacyHealthReduction(living);
                CompanionResonanceManager.removeLegacyModifier(living);
            }
            if ((entity.getCommandTags().contains("ssca_ghost_creeper")
                    || entity.getCommandTags().contains("ssca_ghost_cat"))
                    && !NightmareSpookManager.ownsGhost(entity.getUuid())) entity.discard();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0 || server.getOverworld() == null) return;
            long now = server.getOverworld().getTime();
            SeedEnergyEatingHandler.pruneAll(now);
            AllaySPRangedHitPassive.prune(now);
            AnubisWolfSpSoulEnergy.pruneSources(now);
            GoldenSandstormRegen.pruneSources(now);
            NightmareFearManager.pruneImmunity(now);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SeedEnergyEatingHandler.clearAll();
            ParasiticCombatTracker.clearAll();
            AllaySPRangedHitPassive.clearAll();
            AnubisWolfSpSoulEnergy.clearSources();
            NightmareFearManager.clearAll();
            MancianimaPassive.clearFleeTracking();
            PlayerGravityLease.clearAll();
            MancianimaAggroTracker.clearAll();
            WindSpiritWindPressureManager.clearAll();
            CompanionResonanceManager.clearAll();
            PlayDeadAbsorptionManager.clearAll();
        });
    }
}
