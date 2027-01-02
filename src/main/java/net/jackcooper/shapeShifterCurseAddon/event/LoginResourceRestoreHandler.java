package net.jackcooper.shapeShifterCurseAddon.event;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.jackcooper.shapeShifterCurseAddon.compat.SscSnapshotCompatibility;
import net.jackcooper.shapeShifterCurseAddon.resource.BarKeys;
import net.jackcooper.shapeShifterCurseAddon.resource.ResourceBars;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.NamespaceMigration;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.additional_power.ManaAttributePower;
import net.onixary.shapeShifterCurseFabric.mana.ManaUtils;

/** Restore persistent resources at the end of SSC's form rebuild, before gameplay ticks. */
public final class LoginResourceRestoreHandler {
    private LoginResourceRestoreHandler() { }

    private record Pending(Map<Identifier, Integer> resources, double mana, String manaType,
                           PowerEngineMigration migration) { }
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Identifier FOX_MANA_POWER = new Identifier("ssc_addon", "form_upgrade_familiar_fox_mana_system_max_mana");
    private static final Identifier LEGACY_FOX_MANA_POWER = new Identifier("my_addon", FOX_MANA_POWER.getPath());
    private static final Identifier FOX_MANA_MODIFIER = new Identifier("ssc_addon", "upgrade_familiar_fox_max_mana");
    private static final Identifier LEGACY_FOX_MANA_MODIFIER = new Identifier("my_addon", FOX_MANA_MODIFIER.getPath());
    private static final Set<Identifier> OTHER_PERSISTENT = Set.of(
            new Identifier("ssc_addon", "form_mancianima_resistance"),
            FormIdentifiers.OCELOT_NOVA_NINE_LIVES,
            FormIdentifiers.OCELOT_NOVA_PAWS,
            new Identifier("ssc_addon", "form_snow_fox_sp_switch_state"));

    /** Only actual persistent resource bars participate; timers, charge and toggle states do not. */
    public static boolean isPersistentResource(Identifier id) {
        for (var bar : BarKeys.ALL) if (bar.id.equals(id)) return true;
        return OTHER_PERSISTENT.contains(id);
    }

    public static void recordSnapshot(UUID uuid, NbtCompound playerNbt) {
        PENDING.remove(uuid);
        NbtCompound components = playerNbt.getCompound("cardinal_components");
        if (components.isEmpty()) return;
        NbtCompound form = components.getCompound("shape-shifter-curse:player_form");
        NbtCompound powers = components.getCompound("apoli:powers");
        // SSC clears both maps before its first engine load. Only replay values whose
        // source is still entitled to grant the power after the new calculation.
        boolean upgrading = SscSnapshotCompatibility.usesPowerEngine() && form.getInt("version") < 1;
        PowerEngineMigration migration = upgrading ? PowerEngineMigration.capture(form, powers) : null;
        Map<Identifier, Integer> resources = upgrading ? Map.of() : savedResources(powers);
        NbtCompound mana = components.getCompound("shape-shifter-curse:mana");
        double savedMana = mana.contains("Mana", NbtElement.NUMBER_TYPE) ? mana.getDouble("Mana") : -1;
        if (!resources.isEmpty() || savedMana >= 0 || migration != null) {
            PENDING.put(uuid, new Pending(resources, savedMana,
                    mana.contains("ManaTypeID") ? mana.getString("ManaTypeID") : null, migration));
        }
    }

    private static Map<Identifier, Integer> savedResources(NbtCompound component) {
        Map<Identifier, Integer> resources = new HashMap<>();
        NbtList powers = component.getList("Powers", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < powers.size(); i++) {
            NbtCompound power = powers.getCompound(i);
            String savedId = power.getString("Type");
            Identifier id = Identifier.tryParse(NamespaceMigration.powerId(savedId));
            if (id != null && isPersistentResource(id) && power.contains("Data", NbtElement.INT_TYPE)) {
                if (id.toString().equals(savedId)) resources.put(id, power.getInt("Data"));
                else resources.putIfAbsent(id, power.getInt("Data"));
            }
        }
        return resources;
    }

    public static void restore(ServerPlayerEntity player) {
        Pending pending = PENDING.remove(player.getUuid());
        if (pending == null) return;
        restoreFamiliarFoxManaModifier(player);
        if (pending.migration != null) pending.migration.restore(player);
        for (var entry : pending.resources.entrySet()) {
            if (ResourceBars.hasPowerId(player, entry.getKey())) {
                PowerUtils.setResourceValueAndSync(player, entry.getKey(), entry.getValue());
            }
        }
        if (Double.isFinite(pending.mana) && pending.mana >= 0
                && pending.manaType != null
                && pending.manaType.equals(String.valueOf(ManaUtils.getPlayerManaTypeID(player)))) {
            ManaUtils.setPlayerMana(player, pending.mana);
        }
    }

    private static void restoreFamiliarFoxManaModifier(ServerPlayerEntity player) {
        // SSC persists these separately from Apoli. The old key survives even on forms without a mana bar.
        var modifiers = ManaUtils.getManaComponent(player).MaxManaModifierPlayerSide.getModifiers();
        if (modifiers.containsKey(LEGACY_FOX_MANA_MODIFIER) && !PowerTypeRegistry.contains(LEGACY_FOX_MANA_POWER)) {
            ManaUtils.removeMaxManaModifier(player, LEGACY_FOX_MANA_MODIFIER, true);
        }
        // CCA may restore the old modifier list after onAdded. Use the equipped power's current data before
        // setPlayerMana clamps the saved amount to the player's maximum.
        if (modifiers.containsKey(FOX_MANA_MODIFIER) || !PowerTypeRegistry.contains(FOX_MANA_POWER)) return;
        PowerType<?> type = PowerTypeRegistry.get(FOX_MANA_POWER);
        if (PowerHolderComponent.KEY.get(player).getPower(type) instanceof ManaAttributePower power && power.isActive()) {
            power.onAdded();
        }
    }

    public static void register() {
        if (SscSnapshotCompatibility.usesPowerEngine()) {
            var beforeUpgrade = new Identifier("ssc_addon", "unload_legacy_form");
            ServerPlayConnectionEvents.JOIN.addPhaseOrdering(beforeUpgrade, Event.DEFAULT_PHASE);
            ServerPlayConnectionEvents.JOIN.register(beforeUpgrade, (handler, sender, server) -> {
                Pending pending = PENDING.get(handler.player.getUuid());
                if (pending != null && pending.migration != null)
                    pending.migration.unloadLegacyPowers(handler.player);
            });
        }
        // OriginFormReloadMixin calls restore after _loadForm finishes. No listener-order
        // assumption or delayed writeback may overwrite the player's subsequent actions.
        PlayerSessionCleanup.register((handler, server) -> PENDING.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
    }
}
