package net.jackcooper.shapeShifterCurseAddon.mixin;

import net.jackcooper.shapeShifterCurseAddon.compat.LegacyPerkPowers;
import net.minecraft.entity.player.PlayerEntity;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.player_form.IForm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NormalPerk.class)
public abstract class AxolotlSpPerkMixin {
    @Inject(method = "onLoad", at = @At("HEAD"), cancellable = true, remap = false)
    private void ssca$mapFormPerk(PlayerEntity player, IForm form, CallbackInfo ci) {
        if (LegacyPerkPowers.load((NormalPerk) (Object) this, player, form)) ci.cancel();
    }
}
