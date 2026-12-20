package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class OrcafisBabyLivingMixin {
    @Inject(method = "takeKnockback", at = @At("HEAD"), cancellable = true)
    private void ssca$steadyInSurf(double strength, double x, double z, CallbackInfo ci) {
        if ((Object)this instanceof PlayerEntity p && OrcafisBabySkills.armored(p)) ci.cancel();
    }
}
