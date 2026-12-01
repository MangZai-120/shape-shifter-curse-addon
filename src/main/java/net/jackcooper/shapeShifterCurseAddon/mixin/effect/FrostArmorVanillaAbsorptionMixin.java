package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostArmorAccess;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.AbsorptionStatusEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.jackcooper.shapeShifterCurseAddon.spell.FrostArmorState;

@Mixin(AbsorptionStatusEffect.class)
public abstract class FrostArmorVanillaAbsorptionMixin {
    @WrapOperation(method = "onRemoved", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;setAbsorptionAmount(F)V"))
    private void ssca$preserveFrostArmor(LivingEntity entity, float amount, Operation<Void> original) {
        FrostArmorState.removeOtherTo(
                entity, amount, value -> original.call(entity, value));
    }
}
