package net.jackcooper.shapeShifterCurseAddon.mixin.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class OrcafisBabyLivingMixin {
    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float ssca$waveGuard(float amount, DamageSource source) {
        if ((Object)this instanceof PlayerEntity p && OrcafisBabySkills.armored(p)
                && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.isIn(DamageTypeTags.BYPASSES_RESISTANCE)) return amount * .65f;
        return amount;
    }

    @Inject(method = "takeKnockback", at = @At("HEAD"), cancellable = true)
    private void ssca$steadyInSurf(double strength, double x, double z, CallbackInfo ci) {
        if ((Object)this instanceof PlayerEntity p && OrcafisBabySkills.armored(p)) ci.cancel();
    }
}
