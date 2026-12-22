package net.jackcooper.shapeShifterCurseAddon.forms;

import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.onixary.shapeShifterCurseFabric.player_form.NormalGroup;
import net.onixary.shapeShifterCurseFabric.player_form.PlayerFormBodyType;
import net.onixary.shapeShifterCurseFabric.player_form.RegPlayerForms;
import net.onixary.shapeShifterCurseFabric.player_form.forms.Form_SikaDeer3;

import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.InhibitorImmune;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.NoCursedMoonEffect;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.NoInstinct;
import static net.onixary.shapeShifterCurseFabric.player_form.utils.FormUtils.SpecialForm;

// Keep the 1.10.3 class reference behind the SSC form registry check.
final class DeerForms {
    private DeerForms() {}

    static void register(IForm base) {
        register(FormIdentifiers.MISTVEIL, base);
        register(FormIdentifiers.CROWNWOOD, base);
    }

    private static void register(Identifier id, IForm base) {
        var deer = new Form_SikaDeer3(id);
        deer.formFlag(NoInstinct, NoCursedMoonEffect, SpecialForm, InhibitorImmune);
        deer.bodyType(PlayerFormBodyType.FERAL);
        deer.applyScaleFunc(base::applyScale).OverwriteEyeScale(base.getEyeScale());
        RegPlayerForms.registerPlayerForm(deer);
        RegPlayerForms.registerPlayerFormGroup(new NormalGroup(new Identifier("ssc_addon", "group_" + id.getPath()))
                .registerForm(1, 5, deer));
    }
}
