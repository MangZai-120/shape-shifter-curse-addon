package net.jackcooper.shapeShifterCurseAddon.forms;

import net.jackcooper.shapeShifterCurseAddon.compat.FormPerks;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.NormalGroup;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_SikaDeer3;

import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.FinalForm;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.SpecialForm;

// Keep the 1.10.3 class reference behind the SSC form registry check.
final class DeerForms {
    private DeerForms() {}

    static void register(IForm base) {
        register(FormIdentifiers.UPGRADE_SIKA_DEER, base);
        register(FormIdentifiers.MISTVEIL, base);
        register(FormIdentifiers.CROWNWOOD, base);
    }

    private static void register(Identifier id, IForm base) {
        var deer = new Form_SikaDeer3(id);
        if (FormIdentifiers.MISTVEIL.equals(id)) deer.perkTree(FormPerks.MISTVEIL);
        if (FormIdentifiers.CROWNWOOD.equals(id)) deer.perkTree(FormPerks.CROWNWOOD);
        // Keep the installed SSC deer render flags, including the 1.10.4 scale and first-person rules.
        deer.formFlag(base.getFormFlag().stream()
                .map(flag -> flag.equals(FinalForm.getFlag()) ? SpecialForm.getFlag() : flag)
                .toArray(String[]::new));
        deer.bodyType(PlayerFormBodyType.FERAL);
        deer.applyScaleFunc(base::applyScale).OverwriteEyeScale(base.getEyeScale());
        RegPlayerForms.registerPlayerForm(deer);
        RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_" + id.getPath()))
                .registerForm(1, 5, deer));
    }
}
