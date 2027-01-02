package net.jackcooper.shapeShifterCurseAddon.evolution;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.MultiplePowerType;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import java.util.LinkedHashSet;
import java.util.Set;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisIncubation;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.additional_power.BatBlockAttachPower;
import net.onixary.shapeShifterCurseFabric.networking.ModPacketsS2CServer;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import org.slf4j.LoggerFactory;

/**
 * Current talent eligibility shared by powers, Java abilities, perks and the HUD.
 * Acquisition history, purchase prerequisites and migrations use EvolutionComponent.isUnlocked.
 */
public final class EvolutionTalents {
    // 保留雪狐旧存档的来源，避免重建已存在的能力及冷却。
    private static final Identifier SNOW_FOX_SOURCE = new Identifier("ssc_addon", "snow_fox_talents");
    private static final Identifier TALENT_SOURCE = new Identifier("ssc_addon", "evolution_talents");
    private static final Identifier ORCA_GROWTH_20 = new Identifier("ssc_addon", "orca_growth_20");
    private static final Identifier ORCA_GROWTH_40 = new Identifier("ssc_addon", "orca_growth_40");

    private EvolutionTalents() { }

    public static boolean isActive(PlayerEntity player, String talentId) {
        if (player == null || talentId == null || talentId.isEmpty()) return false;
        EvolutionComponent progress = RegEvolutionComponent.EVOLUTION.get(player);
        EvolutionRoute route = activeRoute(player, progress);
        EvolutionNode node = route == null ? null : route.getNode(talentId);
        return node != null && route.isUnlocked(progress, node);
    }

    private static EvolutionRoute activeRoute(PlayerEntity player, EvolutionComponent progress) {
        if (!progress.isOnSscaRoute()) return null;
        EvolutionRoute route = EvolutionRegistry.forWorld(player.getWorld()).getRoute(progress.getRoute());
        if (route == null || route.startForm == null) return null;

        var form = RegPlayerFormComponent.PLAYER_FORM.get(player).nowForm;
        var currentForm = form == null ? null : FormIdMigration.canonical(form.getFormID());
        if (!route.startForm.equals(currentForm)) return null;
        String enteredForm = FormIdMigration.canonical(progress.getRouteStartForm());
        if (!enteredForm.isEmpty() && !enteredForm.equals(currentForm.toString())) return null;

        // enabled controls new entry. Previously acquired talents do not re-pay or re-check
        // changed prerequisites/levels. Admin unlocks still require the valid current route above.
        // Before a job-change midpoint, the old form/route remain active; after it they mismatch
        // until settlement. Initial entry becomes active on reaching the form, before started ticks.
        return route;
    }

    static void reconcilePowers(ServerPlayerEntity player, EvolutionComponent progress) {
        reconcilePowers(player, progress, false);
    }

    /** SSC can rebuild the Apoli component without changing the player's evolution progress. */
    public static void refreshPowers(ServerPlayerEntity player) {
        // The egg commits its new route through completeGuardedHatch after the form is installed.
        if (OrcafisIncubation.hatching(player)) return;
        reconcilePowers(player, RegEvolutionComponent.EVOLUTION.get(player), true);
    }

    private static void reconcilePowers(ServerPlayerEntity player, EvolutionComponent progress, boolean force) {
        EvolutionRoute route = activeRoute(player, progress);
        if (!progress.needsPowerUpdate(route) && !force) return;
        if (route != null && progress.mergeOrcafisMining(route)) RegEvolutionComponent.EVOLUTION.sync(player);

        Set<PowerType<?>> wanted = new LinkedHashSet<>();
        if (route != null) {
            // Growth belongs to the current route's level, independent of spent points or entry method.
            if (FormIdentifiers.ORCAFIS_BABY.equals(route.startForm)) {
                int level = progress.getEvoLevel();
                if (level >= 20) collectPower(wanted, route, "level 20", ORCA_GROWTH_20);
                if (level >= 40) collectPower(wanted, route, "level 40", ORCA_GROWTH_40);
            }
            for (EvolutionNode node : route.nodes) {
                if (node.grantsPowers.isEmpty() || !route.isUnlocked(progress, node)) continue;
                for (Identifier id : node.grantsPowers) collectPower(wanted, route, node.id, id);
            }
        }
        PowerHolderComponent holder = PowerHolderComponent.KEY.get(player);
        boolean snowFox = route != null && route.routeId.equals("snow_fox");
        boolean changed = updateSource(player, holder, SNOW_FOX_SOURCE, snowFox ? wanted : Set.of());
        changed |= updateSource(player, holder, TALENT_SOURCE, snowFox ? Set.of() : wanted);
        if (!changed) return;
        PowerHolderComponent.KEY.sync(player);
        // Apoli 全量同步会重建客户端能力。SSC 把吸附状态单独发包，未写入能力 NBT。
        for (BatBlockAttachPower bat : holder.getPowers(BatBlockAttachPower.class)) {
            if (bat.isAttached()) {
                ModPacketsS2CServer.sendBatAttachState(player, true, bat.getAttachType().ordinal(),
                        bat.getAttachedBlockPos(), bat.getAttachedSide());
            }
        }
    }

    private static void collectPower(Set<PowerType<?>> wanted, EvolutionRoute route, String grant, Identifier id) {
        if (!PowerTypeRegistry.contains(id)) {
            LoggerFactory.getLogger(EvolutionTalents.class).warn(
                    "Missing power {} for evolution grant {}/{}", id, route.routeId, grant);
            return;
        }
        PowerType<?> type = PowerTypeRegistry.get(id);
        wanted.add(type);
        // Apoli 按来源同时列出父子能力。旧存档也可能只剩父项。
        if (type instanceof MultiplePowerType<?> multiple) {
            for (Identifier child : multiple.getSubPowers()) wanted.add(PowerTypeRegistry.get(child));
        }
    }

    private static boolean updateSource(ServerPlayerEntity player, PowerHolderComponent holder,
                                        Identifier source, Set<PowerType<?>> wanted) {
        var removed = holder.getPowersFromSource(source);
        removed.removeIf(wanted::contains);
        // 删除父项会一并删除子项，须先让 SSC 停止挂墙动作并通知旁观者。
        for (PowerType<?> type : removed) {
            if (holder.getPower(type) instanceof BatBlockAttachPower bat && bat.isAttached()
                    && holder.getSources(type).size() == 1) bat.detach(player, false);
        }
        for (PowerType<?> type : removed) holder.removePower(type, source);
        boolean changed = !removed.isEmpty();
        for (PowerType<?> type : wanted) {
            if (!holder.hasPower(type, source)) changed |= holder.addPower(type, source);
        }
        return changed;
    }
}
