package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.SoulFall;
import net.minecraft.entity.mob.SpellcastingIllagerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.entity.mob.SpellcastingIllagerEntity$CastSpellGoal")
public abstract class IllagerSpellGoalMixin {
    @Unique private SpellcastingIllagerEntity ssca$caster;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ssca$rememberCaster(SpellcastingIllagerEntity caster, CallbackInfo ci) {
        ssca$caster = caster;
    }

    @Inject(method = "canStart", at = @At("HEAD"), cancellable = true)
    private void ssca$checkSilence(CallbackInfoReturnable<Boolean> result) {
        if (SoulFall.silenced(ssca$caster)) result.setReturnValue(false);
    }
}
