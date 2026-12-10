package net.jackcooper.shapeShifterCurseAddon.skill;

import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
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
    public static final String LANTERN = "soul_lantern", GUARDIAN = "guardian_foxfire";
    private final Set<String> learned = new HashSet<>();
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

    public static boolean familiar(Identifier form) {
        return FormIdentifiers.FAMILIAR_FOX_SP.equals(family(form));
    }

    public static int poolSize(Identifier form) { return familiar(form) ? 4 : initial(form) == null ? 0 : 2; }

    public static String skill(Identifier form, int index) {
        return switch (index) {
            case 0, 1 -> initial(form).slot(index == 0);
            case 2 -> LANTERN;
            case 3 -> GUARDIAN;
            default -> throw new IllegalArgumentException("Unknown skill index " + index);
        };
    }

    public Pair equipped(Identifier form) {
        return equipped.getOrDefault(family(form), initial(form));
    }

    public static int slotOf(PlayerEntity player, Identifier form, int index) {
        if (player == null || index < 0 || index >= poolSize(form)) return index < 2 ? index : -1;
        FormSkillLoadout data = FormSkills.LOADOUT.getNullable(player);
        Pair pair = data == null ? initial(form) : data.equipped(form);
        String id = skill(form, index);
        return pair.primary().equals(id) ? 0 : pair.secondary().equals(id) ? 1 : -1;
    }

    public boolean knows(Identifier form, int index) {
        return index >= 0 && index < poolSize(form) && (index < 2 || learned.contains(skill(form, index)));
    }

    boolean learn(Identifier form, int index) {
        if (!familiar(form) || index < 2 || index >= poolSize(form) || !learned.add(skill(form, index))) return false;
        FormSkills.LOADOUT.sync(owner);
        return true;
    }

    void equip(Identifier form, boolean primarySlot, int skillIndex) {
        if (!knows(form, skillIndex)) return;
        Identifier key = family(form);
        Pair current = equipped(form);
        String id = skill(form, skillIndex);
        if (id.equals(current.slot(primarySlot))) return;
        Pair next = id.equals(current.slot(!primarySlot)) ? current.reversed()
                : primarySlot ? new Pair(id, current.secondary()) : new Pair(current.primary(), id);
        if (next.equals(initial(form))) equipped.remove(key);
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
        NbtCompound knowledge = new NbtCompound();
        for (String id : learned) knowledge.putBoolean(id, true);
        nbt.put("familiarSkills", knowledge);
    }

    @Override
    public void readFromNbt(NbtCompound nbt) {
        learned.clear();
        NbtCompound knowledge = nbt.getCompound("familiarSkills");
        for (String id : Set.of(LANTERN, GUARDIAN)) if (knowledge.getBoolean(id)) learned.add(id);
        equipped.clear();
        NbtCompound forms = nbt.getCompound("forms");
        for (String key : forms.getKeys()) {
            Identifier form = Identifier.tryParse(key);
            Pair initial = initial(form);
            if (initial == null || !forms.contains(key, NbtElement.COMPOUND_TYPE)) continue;
            NbtCompound slots = forms.getCompound(key);
            Pair saved = new Pair(slots.getString("primary"), slots.getString("secondary"));
            Set<String> permitted = new HashSet<>(Set.of(initial.primary(), initial.secondary()));
            if (familiar(form)) permitted.addAll(learned);
            if (!saved.equals(initial) && !saved.primary().equals(saved.secondary())
                    && permitted.contains(saved.primary()) && permitted.contains(saved.secondary())) equipped.put(family(form), saved);
        }
    }
}
