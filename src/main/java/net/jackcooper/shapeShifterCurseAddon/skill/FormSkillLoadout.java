package net.jackcooper.shapeShifterCurseAddon.skill;

import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.EvolutionStoneItem;
import net.jackcooper.shapeShifterCurseAddon.item.RegAddonItems;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import net.minecraft.item.Item;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.PowerUtils;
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
        private boolean contains(String id) { return primary.equals(id) || secondary.equals(id); }
    }

    public static final String FROST_SPIKES = "frost_spikes", FROST_FORGE = "frost_forge";
    public static final String LEND_LIFE = "nova_lend_life", SHARED_LIFE = "nova_shared_life";
    public static final String STOMP_LEAP = "stomp_leap", FANG_VOLLEY = "fang_volley";
    public static final String MOON_SNARE = "moon_snare", MOON_CURTAIN = "moon_curtain";
    public static final String DREAM_CHASE = "dream_chase", DREAM_WAKE = "dream_wake";
    public static final String FRUIT_TURRET = "fruit_turret", GRUDGE_VINE = "grudge_vine";
    public static final String BAT_DIVE = "bat_dive", BLOOD_ORB = "blood_orb";
    public static final String QUICKSAND = "quicksand", SAND_STRIDE = "sand_stride";
    public static final String SOUL_FALL = "soul_fall", NETHER_SEVER = "nether_sever";
    public static final String PRISM = "prism_pearl", RICOCHET = "ricochet_light";
    public static final String TIDE_GUARD = "tide_guard", EBB = "ebb_tide";
    public static final String TORNADO = "wind_tornado", WIND_WALL = "wind_wall";
    public static final String HUNT_MARK = "frost_hunt_mark", SUSPENDED_THORN = "suspended_thorn";
    private static final Map<Identifier, Pair> INITIAL = Map.ofEntries(
            Map.entry(FormIdentifiers.FAMILIAR_FOX_SP, new Pair("blue_fire_ring", "fox_fire_breath")),
            Map.entry(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, new Pair("contract_mark", "soul_teleport")),
            Map.entry(FormIdentifiers.SNOW_FOX_SP, new Pair("snow_teleport", "snow_dash")),
            Map.entry(FormIdentifiers.SNOW_FOX_FROSTSPINE, new Pair(FROST_SPIKES, FROST_FORGE)),
            Map.entry(FormIdentifiers.ALLAY_SP, new Pair("purify", "group_heal")),
            Map.entry(FormIdentifiers.DREAM_SPIRIT, new Pair(DREAM_CHASE, DREAM_WAKE)),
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
    public static final String SWAP = "mancianima_swap", SUNSET = "mancianima_sunset";
    public static final String SNOW_MANTLE = "snow_mantle", SNOW_BREATH = "snow_breath";
    public static final String SNOW_RECALL = "snow_recall", SNOW_SIPHON = "snow_siphon";
    // 仅保留旧存档中的学习记录。封存招式不参与学习或配装。
    private static final Pair ARCHIVED_ALLAY = new Pair("allay_guard_song", "allay_return_song");
    public static final int RANGED_START = 4;
    private static final Pair RANGED_DEFAULT = new Pair("snow_storm", "snow_ball");
    private static final Pair RANGED_MEMORIES = new Pair(SNOW_RECALL, SNOW_SIPHON);
    private static final Map<Identifier, Pair> MEMORIES = Map.ofEntries(
            Map.entry(FormIdentifiers.FAMILIAR_FOX_SP, new Pair(LANTERN, GUARDIAN)),
            Map.entry(FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, new Pair(SWAP, SUNSET)),
            Map.entry(FormIdentifiers.SNOW_FOX_SP, new Pair(SNOW_MANTLE, SNOW_BREATH)),
            Map.entry(FormIdentifiers.SNOW_FOX_FROSTSPINE, new Pair(HUNT_MARK, SUSPENDED_THORN)),
            Map.entry(FormIdentifiers.OCELOT_SP, new Pair(TORNADO, WIND_WALL)),
            Map.entry(FormIdentifiers.OCELOT_NOVA, new Pair(LEND_LIFE, SHARED_LIFE)),
            Map.entry(FormIdentifiers.AXOLOTL_SP, new Pair(TIDE_GUARD, EBB)),
            Map.entry(FormIdentifiers.AXOLOTL_FLUORESCENT, new Pair(PRISM, RICOCHET)),
            Map.entry(FormIdentifiers.ANUBIS_WOLF_SP, new Pair(SOUL_FALL, NETHER_SEVER)),
            Map.entry(FormIdentifiers.GOLDEN_SANDSTORM_SP, new Pair(QUICKSAND, SAND_STRIDE)),
            Map.entry(FormIdentifiers.BAT_DESMODUS, new Pair(BAT_DIVE, BLOOD_ORB)),
            Map.entry(FormIdentifiers.BAT_PARASITIC_FRUIT, new Pair(FRUIT_TURRET, GRUDGE_VINE)),
            Map.entry(FormIdentifiers.SPIDER_MOON_WEAVER, new Pair(MOON_SNARE, MOON_CURTAIN)),
            Map.entry(FormIdentifiers.SPIDER_SALTICIDAE, new Pair(STOMP_LEAP, FANG_VOLLEY)));
    private final Set<String> learned = new HashSet<>();
    private final PlayerEntity owner;
    private final Map<Identifier, Pair> equipped = new HashMap<>();
    private Pair snowRanged = RANGED_DEFAULT;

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

    public static boolean snowFox(@Nullable Identifier form) {
        return FormIdentifiers.SNOW_FOX_SP.equals(FormIdMigration.canonical(form));
    }

    public static boolean snowRanged(PlayerEntity player) {
        return player instanceof ServerPlayerEntity server
                ? PowerUtils.getResourceValue(server, FormIdentifiers.SNOW_FOX_SWITCH_STATE) == 1
                : player != null && player.getWorld().isClient
                && PowerUtils.getClientResourceValue(player, FormIdentifiers.SNOW_FOX_SWITCH_STATE) == 1;
    }

    public static @Nullable Pair initial(Identifier form, boolean ranged) {
        return ranged && snowFox(form) ? RANGED_DEFAULT : initial(form);
    }

    public static boolean familiar(Identifier form) {
        return FormIdentifiers.FAMILIAR_FOX_SP.equals(family(form));
    }

    public static Item learningItem(@Nullable Identifier form) {
        return EvolutionStoneItem.isTarget(family(form))
                ? RegAddonItems.EVOLUTION_MEMORY_STONE : RegAddonItems.MOONMARROW_MEMORY_RING;
    }

    public static boolean hasMemories(@Nullable Identifier form) {
        return form != null && MEMORIES.containsKey(family(form));
    }

    public static int poolSize(@Nullable Identifier form) {
        if (snowFox(form)) return 8;
        return hasMemories(form) ? 4 : initial(form) == null ? 0 : 2;
    }

    /** The menu addresses both sets at once. Each set lists two native skills then two memories. */
    public static String skill(Identifier form, int index) {
        if (index < 0 || index >= poolSize(form)) {
            throw new IllegalArgumentException("Unknown skill index " + index + " for form " + form);
        }
        boolean ranged = index >= RANGED_START;
        Pair pair = isMemory(index) ? (ranged ? RANGED_MEMORIES : MEMORIES.get(family(form))) : initial(form, ranged);
        return pair.slot(index % 2 == 0);
    }

    public static boolean isMemory(int index) {
        return index % RANGED_START >= 2;
    }

    public Pair equipped(Identifier form) {
        return equipped(form, snowFox(form) && snowRanged(owner));
    }

    public Pair equipped(Identifier form, boolean ranged) {
        if (ranged && snowFox(form)) return snowRanged;
        return equipped.getOrDefault(family(form), initial(form));
    }

    /** Gameplay addresses the four skills of the active stance. */
    public static int slotOf(PlayerEntity player, Identifier form, int index) {
        if (index < 0 || index >= RANGED_START) return -1;
        return slotOf(player, form, index, snowFox(form) && snowRanged(player));
    }

    public static int slotOf(PlayerEntity player, Identifier form, int index, boolean ranged) {
        if (index < 0 || index >= RANGED_START) return -1;
        if (player == null || index >= poolSize(form)) return index < 2 ? index : -1;
        FormSkillLoadout data = FormSkills.LOADOUT.getNullable(player);
        Pair pair = data == null ? initial(form, ranged) : data.equipped(form, ranged);
        String id = skill(form, ranged && snowFox(form) ? index + RANGED_START : index);
        return pair.primary().equals(id) ? 0 : pair.secondary().equals(id) ? 1 : -1;
    }

    public boolean knows(Identifier form, int index) {
        return index >= 0 && index < poolSize(form) && (!isMemory(index) || learned.contains(skill(form, index)));
    }

    boolean learn(Identifier form, int index) {
        if (!isMemory(index) || index >= poolSize(form) || !learned.add(skill(form, index))) return false;
        FormSkills.LOADOUT.sync(owner);
        return true;
    }

    // 长按主槽始终凝聚冰锥。换装与读取旧配装都要给凝棘留出副槽。
    private static Pair normalizeSlots(Pair pair) {
        return FROST_FORGE.equals(pair.primary()) ? pair.reversed() : pair;
    }

    void equip(Identifier form, boolean primarySlot, int skillIndex) {
        if (!knows(form, skillIndex)) return;
        Identifier key = family(form);
        boolean ranged = skillIndex >= RANGED_START;
        Pair current = equipped(form, ranged);
        String id = skill(form, skillIndex);
        if (id.equals(current.slot(primarySlot))) return;
        Pair next = id.equals(current.slot(!primarySlot)) ? current.reversed()
                : primarySlot ? new Pair(id, current.secondary()) : new Pair(current.primary(), id);
        next = normalizeSlots(next);
        if (ranged) snowRanged = next;
        else if (next.equals(initial(form))) equipped.remove(key);
        else equipped.put(key, next);
        FormSkills.LOADOUT.sync(owner);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) { return recipient == owner; }

    @Override
    public void writeToNbt(NbtCompound nbt) {
        NbtCompound forms = new NbtCompound();
        equipped.forEach((key, pair) -> forms.put(key.toString(), writePair(pair)));
        nbt.put("forms", forms);
        // Include the default ranged order when melee is reversed, to distinguish it from old saves.
        if (equipped.containsKey(FormIdentifiers.SNOW_FOX_SP) || !snowRanged.equals(RANGED_DEFAULT)) {
            nbt.put("snowRanged", writePair(snowRanged));
        }
        NbtCompound knowledge = new NbtCompound();
        for (String id : learned) knowledge.putBoolean(id, true);
        nbt.put("familiarSkills", knowledge);
    }

    private static NbtCompound writePair(Pair pair) {
        NbtCompound slots = new NbtCompound();
        slots.putString("primary", pair.primary());
        slots.putString("secondary", pair.secondary());
        return slots;
    }

    private void readMemories(NbtCompound knowledge, Pair memories) {
        if (knowledge.getBoolean(memories.primary())) learned.add(memories.primary());
        if (knowledge.getBoolean(memories.secondary())) learned.add(memories.secondary());
    }

    private Pair readPair(NbtCompound slots, Pair initial, @Nullable Pair memories) {
        Pair saved = new Pair(slots.getString("primary"), slots.getString("secondary"));
        return !saved.primary().equals(saved.secondary()) && canEquip(saved.primary(), initial, memories)
                && canEquip(saved.secondary(), initial, memories) ? normalizeSlots(saved) : initial;
    }

    @Override
    public void readFromNbt(NbtCompound nbt) {
        learned.clear();
        NbtCompound knowledge = nbt.getCompound("familiarSkills");
        for (Pair memories : MEMORIES.values()) readMemories(knowledge, memories);
        readMemories(knowledge, RANGED_MEMORIES);
        readMemories(knowledge, ARCHIVED_ALLAY);
        equipped.clear();
        NbtCompound forms = nbt.getCompound("forms");
        for (String key : forms.getKeys()) {
            Identifier form = Identifier.tryParse(key);
            Pair initial = initial(form);
            if (initial == null || !forms.contains(key, NbtElement.COMPOUND_TYPE)) continue;
            Identifier family = family(form);
            Pair saved = readPair(forms.getCompound(key), initial, MEMORIES.get(family));
            if (!saved.equals(initial)) equipped.put(family, saved);
        }
        if (nbt.contains("snowRanged")) {
            snowRanged = readPair(nbt.getCompound("snowRanged"), RANGED_DEFAULT, RANGED_MEMORIES);
        } else {
            // Before separate loadouts the two modes always shared their slot order.
            Pair melee = equipped.get(FormIdentifiers.SNOW_FOX_SP);
            snowRanged = INITIAL.get(FormIdentifiers.SNOW_FOX_SP).reversed().equals(melee)
                    ? RANGED_DEFAULT.reversed() : RANGED_DEFAULT;
        }
    }

    private boolean canEquip(String id, Pair initial, @Nullable Pair memories) {
        return initial.contains(id) || memories != null && memories.contains(id) && learned.contains(id);
    }
}
