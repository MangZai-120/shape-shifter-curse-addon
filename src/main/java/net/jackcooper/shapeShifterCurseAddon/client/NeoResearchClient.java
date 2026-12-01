package net.jackcooper.shapeShifterCurseAddon.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.jackcooper.shapeShifterCurseAddon.network.NeoPayload;
import net.jackcooper.shapeShifterCurseAddon.spell.FormCastingStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.FormSpellStyle;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoMagic;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Blueprint;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Carrier;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Coefficients;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Core;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Profile;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Quote;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.Tuning;
import net.jackcooper.shapeShifterCurseAddon.spell.NeoState;
import net.jackcooper.shapeShifterCurseAddon.spell.PlayerSpellMastery;
import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.NbtCompound;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;

/** Research snapshots and spell cost previews use the rules published for this connection. */
final class NeoResearchClient {
    private static final double[] DEFAULT_BOOK_EFFECTS = {1, 1};
    private static boolean bookEquipped;

    private NeoResearchClient() {}

    static Tuning tuning(Blueprint blueprint) {
        String identity = blueprint.identity();
        return NeoClient.TUNINGS.getOrDefault(identity + "#" + blueprint.band(),
                NeoClient.TUNINGS.getOrDefault(identity, Tuning.defaults()));
    }

    static double bodyMastery(Blueprint blueprint) {
        double[] progress = NeoClient.data.progress.get(blueprint.identity());
        double configured = tuning(blueprint).mastery();
        double needed = configured > 0 ? configured : NeoModel.masteryNeeded(blueprint);
        return progress == null ? 0 : NeoModel.clamp(progress[blueprint.band()] / needed, 0, 1);
    }

    static double bookPower(Blueprint blueprint) {
        return NeoClient.BOOK_EFFECTS.getOrDefault(blueprint.output(), DEFAULT_BOOK_EFFECTS)[1];
    }

    static Quote preview(Blueprint blueprint) {
        Core core = blueprint.core();
        Quote base = NeoModel.quote(blueprint, bodyMastery(blueprint),
                NeoClient.COSTS.getOrDefault(core, NeoModel.coefficients(core)), tuning(blueprint));
        var player = MinecraftClient.getInstance().player;
        double multiplier = NeoClient.BOOK_EFFECTS.getOrDefault(core, DEFAULT_BOOK_EFFECTS)[0];
        if (NeoClient.hud.contains("BookEquipped") ? NeoClient.hud.getBoolean("BookEquipped") : bookEquipped) {
            multiplier *= FormCastingStyle.tidalCostMultiplier(player);
        }
        multiplier *= FormSpellStyle.collapseMultiplier(player, blueprint.carrier() == Carrier.PROJECTILE,
                blueprint.output() == Core.FROST);
        return new Quote(base.normal() * multiplier, base.actual() * multiplier, base.floor(), base.plan());
    }

    static void acceptSnapshot(NbtCompound snapshot) {
        try {
            var nextData = NeoState.JSON.fromJson(unpackJson(snapshot, "DataJson"), NeoState.PlayerData.class);
            NeoState.validate(nextData);
            Profile nextProfile = NeoState.JSON.fromJson(snapshot.getString("Profile"), Profile.class);
            UUID nextToken = snapshot.getUuid("Token");
            var nextCosts = new EnumMap<Core, Coefficients>(Core.class);
            JsonObject costs = JsonParser.parseString(snapshot.getString("Costs")).getAsJsonObject();
            for (Core core : Core.values()) {
                nextCosts.put(core, NeoState.JSON.fromJson(costs.get(core.name()), Coefficients.class));
            }
            var nextBook = new EnumMap<Core, double[]>(Core.class);
            String bookEffects = snapshot.getString("BookEffects");
            if (!bookEffects.isEmpty()) {
                JsonObject effects = JsonParser.parseString(bookEffects).getAsJsonObject();
                for (Core core : Core.values()) {
                    double[] values = NeoState.JSON.fromJson(effects.get(core.name()), double[].class);
                    if (values == null || values.length != 2 || !Double.isFinite(values[0]) || values[0] <= 0
                            || !Double.isFinite(values[1]) || values[1] < 0) {
                        throw new IllegalArgumentException("Invalid book modifiers");
                    }
                    nextBook.put(core, values);
                }
            }
            var nextTunings = new HashMap<String, Tuning>();
            JsonObject tunings = JsonParser.parseString(unpackJson(snapshot, "Tunings")).getAsJsonObject();
            tunings.entrySet().forEach(entry ->
                    nextTunings.put(entry.getKey(), NeoState.JSON.fromJson(entry.getValue(), Tuning.class)));
            if (nextProfile == null || nextCosts.values().stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Missing snapshot rules");
            }

            // Publish only after decoding all fields, so a malformed packet leaves the previous rules in use.
            NeoClient.data = nextData;
            NeoClient.profile = nextProfile;
            NeoClient.token = nextToken;
            NeoClient.table = snapshot.getBoolean("Table");
            NeoClient.rules = snapshot.getString("Rules");
            PlayerSpellMastery.acceptClientExperience(nextData.spellbookMasteryExpTen);
            NeoClient.COSTS.clear();
            NeoClient.COSTS.putAll(nextCosts);
            NeoClient.TUNINGS.clear();
            NeoClient.TUNINGS.putAll(nextTunings);
            NeoClient.BOOK_EFFECTS.clear();
            NeoClient.BOOK_EFFECTS.putAll(nextBook);
            bookEquipped = snapshot.getBoolean("BookEquipped");
        } catch (RuntimeException malformed) {
            NeoMagic.LOG.warn("Ignoring invalid neomagic research snapshot", malformed);
        }
    }

    private static String unpackJson(NbtCompound snapshot, String key) {
        return new String(NeoPayload.unpack(snapshot.getByteArray(key)), StandardCharsets.UTF_8);
    }

    static void disconnect() {
        bookEquipped = false;
        NeoClient.token = null;
        NeoClient.data = new NeoState.PlayerData();
        PlayerSpellMastery.acceptClientExperience(0);
        NeoClient.COSTS.clear();
        NeoClient.TUNINGS.clear();
        NeoClient.BOOK_EFFECTS.clear();
    }
}
