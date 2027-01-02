package net.jackcooper.shapeShifterCurseAddon.util;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.integration.origins.origin.OriginLayers;
import net.onixary.shapeShifterCurseFabric.integration.origins.origin.OriginRegistry;

/** Registry lookups specific to SSC builds that embed Origins. */
public final class LegacyOriginMigration {
    private LegacyOriginMigration() { }

    private static String originId(String saved) {
        if (saved.equals("ssc_addon:form_bough_feral")) return "ssc_addon:form_bough";
        return NamespaceMigration.registeredId(saved, OriginRegistry::contains);
    }

    static String sourceId(String saved) {
        if (saved.equals("my_addon:snow_fox_talents") && !OriginRegistry.contains(new Identifier(saved))) {
            return "ssc_addon:snow_fox_talents";
        }
        return originId(saved);
    }

    public static NbtCompound origins(NbtCompound tag) {
        NbtCompound result = NamespaceMigration.powers(tag); // Older Origins versions stored power data here too.
        String old = tag.getString("Origin");
        String migrated = originId(old);
        if (!old.equals(migrated)) {
            if (result == tag) result = tag.copy();
            result.putString("Origin", migrated);
        }
        NbtList layers = tag.getList("OriginLayers", NbtElement.COMPOUND_TYPE);
        for (int i = layers.size() - 1; i >= 0; i--) {
            NbtCompound entry = layers.getCompound(i);
            String oldOrigin = entry.getString("Origin"), oldLayer = entry.getString("Layer");
            String origin = originId(oldOrigin);
            String layer = NamespaceMigration.registeredId(oldLayer, LegacyOriginMigration::hasLayer);
            boolean renamedLayer = !layer.equals(oldLayer);
            if (!renamedLayer && origin.equals(oldOrigin)) continue;
            if (result == tag) result = tag.copy();
            NbtList updated = result.getList("OriginLayers", NbtElement.COMPOUND_TYPE);
            // A selection saved under the new layer wins regardless of row order.
            if (renamedLayer && layers.stream().anyMatch(row -> layer.equals(((NbtCompound) row).getString("Layer")))) {
                updated.remove(i);
                continue;
            }
            if (renamedLayer) updated.getCompound(i).putString("Layer", layer);
            if (!origin.equals(oldOrigin)) updated.getCompound(i).putString("Origin", origin);
        }
        return result;
    }

    private static boolean hasLayer(Identifier id) {
        return OriginLayers.getLayers().stream().anyMatch(layer -> id.equals(layer.getIdentifier()));
    }
}
