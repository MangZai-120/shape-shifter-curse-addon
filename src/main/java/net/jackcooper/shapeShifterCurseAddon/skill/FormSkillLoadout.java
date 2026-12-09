package net.jackcooper.shapeShifterCurseAddon.skill;

import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import java.util.HashMap;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

/** Each saved pair is owned by the player and uses stable skill IDs, independent of cooldowns and equipment. */
public final class FormSkillLoadout implements AutoSyncedComponent {
    public record Pair(String primary, String secondary) {
        public Pair reversed() { return new Pair(secondary, primary); }
        public String slot(boolean first) { return first ? primary : secondary; }
    }

    private static final Map<Identifier, Pair> INITIAL = Map.ofEntries(
            Map.entry(FormIdentifiers.FAMILIAR_FOX_SP, new Pair("blue_fire_ring", "fox_fire_breath")),
            Map.entry(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, new Pair("contract_mark", "soul_teleport")),
            Map.entry(FormIdentifiers.SNOW_FOX_SP, new Pair("snow_teleport", "snow_dash")),
            Map.entry(FormIdentifiers.SNOW_FOX_FROSTSPINE, new Pair("frost_spikes", "frost_forge")),
            Map.entry(FormIdentifiers.ALLAY_SP, new Pair("purify", "group_heal")),
            Map.entry(FormIdentifiers.FALLEN_ALLAY_SP, new Pair("summon_vex", "shadow_scream")),
            Map.entry(FormIdentifiers.WILD_CAT_SP, new Pair("invisibility", "intimidating_dash")),
            Map.entry(FormIdentifiers.WILD_CAT_NIGHTMARE, new Pair("nightmare_fear", "nightmare_spook")),
            Map.entry(FormIdentifiers.OCELOT_SP, new Pair("wind_dash", "wind_claws")),
            Map.entry(FormIdentifiers.OCELOT_NOVA, new Pair("nova_explosion", "spirit_leap")),
            Map.entry(FormIdentifiers.AXOLOTL_SP, new Pair("vortex_impact", "play_dead")),
            Map.entry(FormIdentifiers.AXOLOTL_FLUORESCENT, new Pair("fluorescent_laser", "tidal_wave")),
            Map.entry(FormIdentifiers.ANUBIS_WOLF_SP, new Pair("death_domain", "summon_wolves")),
            Map.entry(FormIdentifiers.GOLDEN_SANDSTORM_SP, new Pair("wither_sand", "brand_detonation")),
            Map.entry(FormIdentifiers.BAT_DESMODUS, new Pair("blood_mist", "sonic_wave")),
            Map.entry(FormIdentifiers.BAT_PARASITIC_FRUIT, new Pair("parasitic_seed", "spore_bomb")),
            Map.entry(FormIdentifiers.SPIDER_MOON_WEAVER, new Pair("moon_web", "web_swing")),
            Map.entry(FormIdentifiers.SPIDER_SALTICIDAE, new Pair("jump_kill", "venom_strike")));
    private final PlayerEntity owner;
    private final Map<Identifier, Pair> equipped = new HashMap<>();

    FormSkillLoadout(PlayerEntity owner) { this.owner = owner; }

    private static Identifier family(Identifier form) {
        Identifier id = FormIdMigration.canonical(form);
        if (FormIdentifiers.AXOLOTL_ALING.equals(id)) return FormIdentifiers.AXOLOTL_FLUORESCENT;
        if (FormIdentifiers.FAMILIAR_FOX_RED.equals(id)) return FormIdentifiers.FAMILIAR_FOX_SP;
        return id;
    }

    public static @Nullable Pair initial(@Nullable Identifier form) {
        return form == null ? null : INITIAL.get(family(form));
    }

    public static boolean isReversed(PlayerEntity player, @Nullable Identifier form) {
        if (player == null || form == null) return false;
        FormSkillLoadout data = FormSkills.LOADOUT.getNullable(player);
        return data != null && data.equipped.containsKey(family(form));
    }

    void equip(Identifier form, boolean primarySlot, int skillIndex) {
        Identifier key = family(form);
        Pair initial = INITIAL.get(key);
        Pair next = primarySlot == (skillIndex == 0) ? initial : initial.reversed();
        if (next.equals(equipped.getOrDefault(key, initial))) return;
        if (next.equals(initial)) equipped.remove(key);
        else equipped.put(key, next);
        FormSkills.LOADOUT.sync(owner);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) { return recipient == owner; }

    @Override
    public void writeToNbt(NbtCompound nbt) {
        NbtCompound forms = new NbtCompound();
        equipped.forEach((key, pair) -> {
            NbtCompound slots = new NbtCompound();
            slots.putString("primary", pair.primary());
            slots.putString("secondary", pair.secondary());
            forms.put(key.toString(), slots);
        });
        nbt.put("forms", forms);
    }

    @Override
    public void readFromNbt(NbtCompound nbt) {
        equipped.clear();
        NbtCompound forms = nbt.getCompound("forms");
        for (String key : forms.getKeys()) {
            Identifier form = Identifier.tryParse(key);
            Pair initial = initial(form);
            if (initial == null || !forms.contains(key, NbtElement.COMPOUND_TYPE)) continue;
            NbtCompound slots = forms.getCompound(key);
            Pair saved = new Pair(slots.getString("primary"), slots.getString("secondary"));
            if (saved.equals(initial.reversed())) equipped.put(family(form), saved);
        }
    }
}
