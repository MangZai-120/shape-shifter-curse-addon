package net.jackcooper.shapeShifterCurseAddon.loot;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Central registration for SSCA loot function types. */
public final class RegAddonLootFunctions {
    private RegAddonLootFunctions() {}

    public static void register() {
        Registry.register(Registries.LOOT_FUNCTION_TYPE, new Identifier("ssc_addon", "random_rune_formation"),
                RandomRuneLootFunction.TYPE);
        Registry.register(Registries.LOOT_FUNCTION_TYPE, new Identifier("ssc_addon", "weighted_nbt"),
                WeightedNbtLootFunction.TYPE);
    }
}
