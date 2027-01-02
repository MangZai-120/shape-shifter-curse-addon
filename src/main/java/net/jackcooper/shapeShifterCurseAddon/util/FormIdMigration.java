package net.jackcooper.shapeShifterCurseAddon.util;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.jackcooper.shapeShifterCurseAddon.forms.BoughForm;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;
import net.minecraft.util.Pair;

/** Form names may change; the existing Origins, powers and their saved state must not. */
public final class FormIdMigration {
    private static final Map<Identifier, Identifier> ALIASES;
    private static final Map<Identifier, Identifier> SAVED_ALIASES;
    private static final Map<Identifier, Identifier> LEGACY;
    private static final Map<String, String> STRINGS;
    private static final Map<String, String> PATHS;
    private static final String[] COMPONENT_FIELDS = {
            "nowFormID", "currentForm", "fallbackFormID", "BeforeCursedMoonAppliedForm",
            "AfterCursedMoonAppliedForm", "transformTargetForm", "customPotionFormID"
    };
    private static final String[] COMPONENT_LISTS = {"formHistory", "free_perk_forms"};

    static {
        Map<Identifier, Identifier> aliases = loadAliases();
        ALIASES = Map.copyOf(aliases);
        Map<Identifier, Identifier> legacy = new LinkedHashMap<>();
        Map<String, String> strings = new LinkedHashMap<>();
        Map<String, String> paths = new LinkedHashMap<>();
        aliases.forEach((oldId, newId) -> {
            legacy.put(newId, oldId);
            paths.put(oldId.getPath(), newId.getPath());
        });
        // Prefer the newest representation when a partially migrated color save contains both.
        Map<Identifier, Identifier> saved = new LinkedHashMap<>(aliases);
        saved.put(new Identifier("ssc_addon", "bough_feral"), new Identifier("ssc_addon", "bough"));
        paths.put("bough_feral", "bough");
        for (Identifier id : List.of(FormIdentifiers.SHEEP_FORM, FormIdentifiers.AXOLOTL_SP,
                FormIdentifiers.UPGRADE_AXOLOTL, FormIdentifiers.AXOLOTL_FLUORESCENT, FormIdentifiers.AXOLOTL_ALING,
                FormIdentifiers.FAMILIAR_FOX_SP, FormIdentifiers.UPGRADE_FAMILIAR_FOX, FormIdentifiers.FAMILIAR_FOX_RED,
                FormIdentifiers.FAMILIAR_FOX_MANCIANIMA, FormIdentifiers.SNOW_FOX_SP, FormIdentifiers.UPGRADE_SNOW_FOX,
                FormIdentifiers.SNOW_FOX_FROSTSPINE, FormIdentifiers.ALLAY_SP, FormIdentifiers.FALLEN_ALLAY_SP,
                FormIdentifiers.WILD_CAT_SP, FormIdentifiers.WILD_CAT_NIGHTMARE, FormIdentifiers.OCELOT_SP,
                FormIdentifiers.OCELOT_NOVA, FormIdentifiers.ANUBIS_WOLF_SP, FormIdentifiers.GOLDEN_SANDSTORM_SP,
                FormIdentifiers.BAT_DESMODUS, FormIdentifiers.BAT_PARASITIC_FRUIT, FormIdentifiers.SPIDER_MOON_WEAVER,
                FormIdentifiers.SPIDER_SALTICIDAE)) {
            saved.put(new Identifier("my_addon", id.getPath()), id);
        }
        aliases.forEach((oldId, newId) -> saved.put(new Identifier("my_addon", oldId.getPath()), newId));
        SAVED_ALIASES = Collections.unmodifiableMap(saved);
        saved.forEach((oldId, newId) -> strings.put(oldId.toString(), newId.toString()));
        LEGACY = Map.copyOf(legacy);
        STRINGS = Map.copyOf(strings);
        PATHS = Map.copyOf(paths);
    }

    private FormIdMigration() { }

    // The build uses the same names for power layers. Resource packs must never alter save migration.
    private static Map<Identifier, Identifier> loadAliases() {
        String file = "ssc_addon/form_aliases.json";
        var path = FabricLoader.getInstance().getModContainer("ssc_addon").orElseThrow().findPath(file)
                .orElseThrow(() -> new IllegalStateException("Missing SSCA form aliases: " + file));
        Map<Identifier, Identifier> aliases = new LinkedHashMap<>();
        try (var reader = Files.newBufferedReader(path)) {
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(entry ->
                    aliases.put(new Identifier("ssc_addon", entry.getKey()),
                            new Identifier("ssc_addon", entry.getValue().getAsString())));
        } catch (IOException e) {
            throw new UncheckedIOException(file, e);
        }
        return aliases;
    }

    public static Map<Identifier, Identifier> aliases() {
        return ALIASES;
    }

    public static Map<Identifier, Identifier> savedAliases() {
        return SAVED_ALIASES;
    }

    public static Identifier canonical(Identifier id) {
        return id == null ? null : SAVED_ALIASES.getOrDefault(id, id);
    }

    /** Only complete, exact old IDs are rewritten; unrelated or malformed strings pass through. */
    public static String canonical(String id) {
        return id == null ? null : STRINGS.getOrDefault(id, id);
    }

    /** For SSCA's own path-keyed keybind/color settings, never for other namespaces. */
    public static String canonicalPath(String path) {
        return path == null ? null : PATHS.getOrDefault(path, path);
    }

    /** Stable resource identity: existing Origins/powers, models and cooldowns retain their IDs. */
    public static Identifier legacy(Identifier id) {
        Identifier current = canonical(id);
        return current == null ? null : LEGACY.getOrDefault(current, current);
    }

    /** SSCA-owned forms keep their existing Origin even when their display/registry ID changes. */
    public static Pair<Identifier, Identifier> originLayer(Identifier formId) {
        Identifier resource = legacy(formId);
        return new Pair<>(new Identifier("origins", "origin"),
                new Identifier(resource.getNamespace(), "form_" + resource.getPath()));
    }

    public static boolean removedEvolution(String id) {
        return "ssc_addon:wild_cat_upgrade".equals(id) || "ssc_addon:allay_upgrade".equals(id);
    }

    /** Copy on change: callers may also retain the original save or packet for another consumer. */
    public static NbtCompound migrateComponentNbt(NbtCompound source) {
        NbtCompound result = source;
        // SSC gives its oldest currentForm field precedence when both representations are present.
        String current = source.contains("currentForm", NbtElement.STRING_TYPE) ? source.getString("currentForm")
                : source.getBoolean("no_form_id") ? "" : source.getString("nowFormID");
        if ("ssc_addon:bough_feral".equals(current)) {
            result = source.copy();
            result.putBoolean(BoughForm.PRONE_TAG, true);
        }
        for (String key : COMPONENT_FIELDS) {
            if (!source.contains(key, NbtElement.STRING_TYPE)) continue;
            String oldId = source.getString(key);
            if (removedEvolution(oldId)) {
                if (result == source) result = source.copy();
                if (key.equals("nowFormID") || key.equals("currentForm")) {
                    result.putString(key, "shape-shifter-curse:original_before_enable");
                } else result.remove(key);
                continue;
            }
            String newId = canonical(oldId);
            if (oldId.equals(newId)) continue;
            if (result == source) result = source.copy();
            result.putString(key, newId);
        }
        for (String key : COMPONENT_LISTS) {
            if (!source.contains(key, NbtElement.LIST_TYPE)) continue;
            NbtList list = source.getList(key, NbtElement.STRING_TYPE);
            NbtList changed = null;
            for (int index = list.size() - 1; index >= 0; index--) {
                String oldId = list.getString(index);
                if (removedEvolution(oldId)) {
                    if (changed == null) changed = list.copy();
                    changed.remove(index);
                    continue;
                }
                String newId = canonical(oldId);
                if (oldId.equals(newId)) continue;
                if (changed == null) changed = list.copy();
                changed.set(index, NbtString.of(newId));
            }
            if (changed != null) {
                if (result == source) result = source.copy();
                result.put(key, changed);
            }
        }
        return result;
    }
}
