package net.jackcooper.shapeShifterCurseAddon.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.jackcooper.shapeShifterCurseAddon.compat.OriginPowerCompatibility;
import net.jackcooper.shapeShifterCurseAddon.compat.PowerEngine;
import net.jackcooper.shapeShifterCurseAddon.compat.SscSnapshotCompatibility;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionTalents;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;

/** SSC can keep the same registered form across respawn and data-pack reload. */
public final class FormPowerRefresh {
    private FormPowerRefresh() { }

    public static void register() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            var server = player.getServer();
            server.execute(() -> {
                if (server.getPlayerManager().getPlayer(player.getUuid()) == player) restore(player);
            });
        });
        var reload = ServerLifecycleEvents.END_DATA_PACK_RELOAD;
        boolean engine = SscSnapshotCompatibility.usesPowerEngine();
        Identifier phase = engine ? new Identifier("ssc_addon", "refresh_unchanged_forms") : Event.DEFAULT_PHASE;
        if (engine) reload.addPhaseOrdering(phase, Event.DEFAULT_PHASE);
        reload.register(phase, (server, manager, success) -> {
            if (!success) return;
            for (var player : server.getPlayerManager().getPlayerList()) {
                // Check before SSC replaces dynamic forms. Its default phase already calls
                // _loadForm for missing or changed instances (including prone Bough).
                if (engine) {
                    var component = PlayerFormComponent.COMPONENT.get(player);
                    if (RegPlayerForms.getPlayerForm(component.nowFormID) != component.nowForm) continue;
                }
                restore(player);
            }
        });
    }

    private static void restore(ServerPlayerEntity player) {
        if (!SscSnapshotCompatibility.usesPowerEngine()) {
            OriginPowerCompatibility.restore(player);
            return;
        }
        var form = FormUtils.getPlayerForm(player);
        if (!"ssc_addon".equals(form.getFormID().getNamespace())) return;
        // Recompute the engine diff without replaying the transformation or consuming a login snapshot.
        PowerEngine.reapply(player);
        if (form instanceof BoughForm bough) bough.onApplyPowerEnd(player);
        EvolutionTalents.refreshPowers(player);
    }

    /** Called after SSC's own form, perk and accessory grants, before restoring saved values. */
    public static void afterFormLoad(ServerPlayerEntity player) {
        if (SscSnapshotCompatibility.usesPowerEngine()) EvolutionTalents.refreshPowers(player);
        LoginResourceRestoreHandler.restore(player);
    }
}
