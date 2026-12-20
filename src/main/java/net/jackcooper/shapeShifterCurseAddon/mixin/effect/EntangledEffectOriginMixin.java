package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.onixary.shapeShifterCurseFabric.status_effects.other_effects.EntangledEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntangledEffect.class)
abstract class EntangledEffectOriginMixin {
    @ModifyExpressionValue(method = "applyUpdateEffect", at = @At(value = "NEW", target = "net/minecraft/entity/effect/StatusEffectInstance"))
    private StatusEffectInstance ssca$keepSourceOnLevelChange(StatusEffectInstance result, @Local(name = "instance") StatusEffectInstance previous) {
        return BoughEffectLayers.isAbility(previous) ? BoughEffectLayers.fromAbility(result) : result;
    }
}
