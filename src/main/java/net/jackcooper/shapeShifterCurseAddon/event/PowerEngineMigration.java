package net.jackcooper.shapeShifterCurseAddon.event;

import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.CooldownPower;
import io.github.apace100.apoli.power.PowerType;
import io.github.apace100.apoli.power.PowerTypeRegistry;
import io.github.apace100.apoli.power.VariableIntPower;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.NamespaceMigration;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtLong;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.ability.PlayerAbilityUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;

/** One login only. Never grant a power from saved NBT or restore the old Origin sources. */
record PowerEngineMigration(Identifier form, Set<Identifier> legacySources, List<Value> values) {
    private static final Identifier SNOW_TALENTS = new Identifier("ssc_addon", "snow_fox_talents");
    private static final Set<Identifier> OWNED_SOURCES = Set.of(PlayerAbilityUtils.PowerSource, SNOW_TALENTS,
            new Identifier("ssc_addon", "evolution_talents"), new Identifier("ssc_addon", "bough_stance"));
    // These countdowns live in Apoli, outside the independently saved SkillCastManager.
    // Cast flags, invulnerability, active effects and HUD mirrors must start clean.
    private static final Set<Identifier> COUNTDOWNS = Set.of(
            FormIdentifiers.SP_PRIMARY_CD, FormIdentifiers.SP_SECONDARY_CD,
            FormIdentifiers.ALLAY_MANA_COOLDOWN, FormIdentifiers.SNOW_FOX_REGEN_COOLDOWN,
            FormIdentifiers.GOLDEN_SANDSTORM_COUNTER_BURST_CD, FormIdentifiers.MANCIANIMA_LINK_CD,
            FormIdentifiers.MANCIANIMA_REGEN_PAUSE,
            new Identifier("ssc_addon", "form_snow_fox_sp_gain_cooldown"),
            new Identifier("ssc_addon", "form_familiar_fox_mancianima_villager_drain_cd"),
            new Identifier("ssc_addon", "form_familiar_fox_red_mana_regen_regen_pause_timer"),
            new Identifier("ssc_addon", "form_familiar_fox_sp_mana_regen_regen_pause_timer"),
            new Identifier("ssc_addon", "form_upgrade_familiar_fox_mana_regen_pause_pause_timer"));

    private record Value(Identifier type, Set<Identifier> sources, NbtElement data) { }

    static PowerEngineMigration capture(NbtCompound savedForm, NbtCompound savedPowers) {
        var tag = FormIdMigration.migrateComponentNbt(savedForm);
        String current = tag.contains("currentForm", NbtElement.STRING_TYPE) ? tag.getString("currentForm")
                : tag.getBoolean("no_form_id") ? "" : tag.getString("nowFormID");
        Identifier form = Identifier.tryParse(current);
        if (form == null || !"ssc_addon".equals(form.getNamespace())) return null;
        String origin = FormIdMigration.originLayer(form).getRight().getPath();
        Set<Identifier> legacySources = new HashSet<>();
        for (String namespace : List.of("ssc_addon", "my_addon", "ssca_neomagic")) {
            legacySources.add(new Identifier(namespace, origin));
        }
        if (FormIdentifiers.BOUGH.equals(form)) legacySources.add(new Identifier("ssc_addon", "form_bough_feral"));
        var powers = NamespaceMigration.powers(savedPowers).getList("Powers", NbtElement.COMPOUND_TYPE);
        List<Value> values = new ArrayList<>();
        for (int i = 0; i < powers.size(); i++) {
            var row = powers.getCompound(i);
            Identifier id = Identifier.tryParse(row.getString("Type"));
            if (id == null || !("ssc_addon".equals(id.getNamespace())
                    || "shape-shifter-curse".equals(id.getNamespace()))) continue;
            NbtElement data = row.get("Data");
            if (!(data instanceof NbtLong) && !(data instanceof NbtInt
                    && (LoginResourceRestoreHandler.isPersistentResource(id) || COUNTDOWNS.contains(id)))) continue;
            Set<Identifier> sources = new HashSet<>();
            for (var source : row.getList("Sources", NbtElement.STRING_TYPE)) {
                Identifier grant = Identifier.tryParse(source.asString());
                if (grant == null) continue;
                if (legacySources.contains(grant)) {
                    sources.add(PlayerAbilityUtils.PowerSource);
                } else if ("my_addon:snow_fox_talents".equals(source.asString())) {
                    sources.add(SNOW_TALENTS);
                } else if (OWNED_SOURCES.contains(grant)) sources.add(grant);
            }
            if (!sources.isEmpty()) values.add(new Value(id, sources, data));
        }
        return new PowerEngineMigration(form, legacySources, values);
    }

    void unloadLegacyPowers(ServerPlayerEntity player) {
        // Apoli has already run onAdded while reading the old player NBT. SSC #620 clears
        // the backing maps without onRemoved, leaving the old attribute UUIDs attached.
        var holder = PowerHolderComponent.KEY.get(player);
        legacySources.forEach(holder::removeAllPowersFromSource);
        for (var source : OWNED_SOURCES) {
            if (!source.equals(PlayerAbilityUtils.PowerSource)) holder.removeAllPowersFromSource(source);
        }
        holder.removeAllPowersFromSource(new Identifier("my_addon", "snow_fox_talents"));
    }

    void restore(ServerPlayerEntity player) {
        if (!form.equals(FormUtils.getPlayerForm(player).getFormID())) return;
        var holder = PowerHolderComponent.KEY.get(player);
        for (Value value : values) {
            if (!PowerTypeRegistry.contains(value.type)) continue;
            PowerType<?> type = PowerTypeRegistry.get(value.type);
            var sources = holder.getSources(type);
            if (!OWNED_SOURCES.containsAll(sources) || Collections.disjoint(sources, value.sources)) continue;
            var power = holder.getPower(type);
            if (power instanceof VariableIntPower resource && value.data instanceof NbtInt saved) {
                if (resource.getValue() == saved.intValue()) continue;
                resource.setValue(saved.intValue());
            } else if (power instanceof CooldownPower cooldown && value.data instanceof NbtLong saved) {
                // Apoli stores the absolute last-use time in world ticks.
                long now = player.getWorld().getTime();
                if (saved.longValue() <= now - cooldown.cooldownDuration || saved.longValue() > now
                        || !(cooldown.toTag() instanceof NbtLong)) continue;
                cooldown.fromTag(saved);
            } else continue;
            PowerHolderComponent.syncPower(player, type);
        }
    }
}
