package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin to cancel Iron's Spellbooks casting animation for specific forms (SP/Red).
 * Uses Pseudo to avoid crash if mod is missing, and string target to avoid compile/load dependency errors if not present directly.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.player.ClientSpellCastHelper")
public class IronsSpellbooksAnimationMixin {

    @Inject(method = "animatePlayerStart", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void onAnimatePlayerStart(PlayerEntity player, Identifier resourceLocation, CallbackInfo ci) {
		IForm form = FormUtils.getCurrentForm(player);
		if (form == null) return;
		Identifier id = form.getFormID();
		if (id == null || !id.getNamespace().equals("ssc_addon")) return;
		// Keep the original animation exclusions when a form receives its new registry ID.
		String path = FormIdMigration.legacy(id).getPath();
		if ((path.contains("_sp") || path.contains("red")) && !path.contains("axolotl_sp")) {
			ci.cancel();
		}
	}
}
