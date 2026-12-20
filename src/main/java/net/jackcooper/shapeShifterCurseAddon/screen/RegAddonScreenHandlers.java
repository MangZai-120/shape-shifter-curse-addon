package net.jackcooper.shapeShifterCurseAddon.screen;

import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.block.RegAddonBlockEntities;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkills;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Central registration for SSCA screen handler types. */
public final class RegAddonScreenHandlers {
    private RegAddonScreenHandlers() {}

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "energy_bottler"),
                RegAddonBlockEntities.ENERGY_BOTTLER_SH);
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "potion_storage_box"),
                RegAddonBlockEntities.POTION_STORAGE_BOX_SH);
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "infusion_altar"),
                RegAddonBlockEntities.INFUSION_ALTAR_SH);
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "spell_research_table"),
                RegAddonBlockEntities.SPELL_RESEARCH_TABLE_SH);
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "potion_bag"),
                SscAddon.POTION_BAG_SCREEN_HANDLER);
        Registry.register(Registries.SCREEN_HANDLER, new Identifier("ssc_addon", "spellbook"),
                SscAddon.SPELLBOOK_SCREEN_HANDLER);
        Registry.register(Registries.SCREEN_HANDLER, FormSkills.ID, FormSkills.SCREEN);
    }
}
