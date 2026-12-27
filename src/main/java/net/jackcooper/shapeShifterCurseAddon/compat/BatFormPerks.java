package net.jackcooper.shapeShifterCurseAddon.compat;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;

/** 同一棵蝙蝠天赋树，分开保留两种形态的按键、能力来源和基础回声。 */
public final class BatFormPerks {
    private static final Identifier DESMODUS_ECHO = new Identifier("ssc_addon", "perk_bat_desmodus_echolocation");
    private static final Identifier DESMODUS_WINGBEAT = new Identifier("ssc_addon", "perk_bat_desmodus_wingbeat");
    private static final Identifier FRUIT_ECHO = new Identifier("ssc_addon", "perk_bat_parasitic_fruit_echolocation");
    private static final Identifier FRUIT_WINGBEAT = new Identifier("ssc_addon", "perk_bat_parasitic_fruit_wingbeat");
    private static final Identifier BASE_ECHO = new Identifier("ssc_addon", "form_bat_desmodus_echolocation");
    private static final Identifier ORIGINAL_ECHO = original("bat_echolocation");
    private static final Identifier ORIGINAL_WINGBEAT = original("bat_wingbeat");

    private BatFormPerks() {}

    public static boolean loadMapped(NormalPerk perk, PlayerEntity player, IForm form) {
        if (form == null) return false;
        Identifier formId = form.getFormID();
        boolean desmodus = FormIdentifiers.BAT_DESMODUS.equals(formId);
        if (!desmodus && !FormIdentifiers.BAT_PARASITIC_FRUIT.equals(formId)) return false;
        if (!RegPerks.getPerkTree(RegPerks.T_Bat3PerkTree).getAllPerks().contains(perk.getID())) return false;

        var purchased = RegPlayerFormComponent.PLAYER_FORM.get(player).formPerkMap.get(RegPerks.T_Bat3PerkTree);
        // Reload order is not guaranteed: rank I must never undo an already purchased rank II.
        if (purchased != null && (RegPerks.P_BatPosture_1.equals(perk.getID()) && purchased.contains(RegPerks.P_BatPosture_2)
                || RegPerks.P_BatSunResistance_1.equals(perk.getID()) && purchased.contains(RegPerks.P_BatSunResistance_2))) return true;
        var source = form.getFormLayer().getRight();
        for (var removed : perk.powerRemove) FormUtils.removePower(player, removed, source);
        if (desmodus && RegPerks.P_BatEcholocation.equals(perk.getID())) {
            FormUtils.removePower(player, BASE_ECHO, source);
        }
        for (var added : perk.powerAdd) {
            Identifier mapped = added;
            if (ORIGINAL_ECHO.equals(added)) mapped = desmodus ? DESMODUS_ECHO : FRUIT_ECHO;
            else if (ORIGINAL_WINGBEAT.equals(added)) mapped = desmodus ? DESMODUS_WINGBEAT : FRUIT_WINGBEAT;
            FormUtils.applyPower(player, mapped, source);
        }
        return true;
    }

    private static Identifier original(String path) { return new Identifier("shape-shifter-curse", "perks/" + path); }
}
