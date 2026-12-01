package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.minecraft.entity.effect.StatusEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Iron's 1.20.1 applies vanilla poison at projectile impact and on subsequent cloud ticks.
@Pseudo
@Mixin(targets = {
        "io.redspace.ironsspellbooks.entity.spells.poison_breath.PoisonBreathProjectile",
        "io.redspace.ironsspellbooks.entity.spells.poison_cloud.PoisonCloud",
        "io.redspace.ironsspellbooks.entity.spells.poison_cloud.PoisonSplash"
})
abstract class IronsSpellEffectOriginMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "NEW", target = "net/minecraft/entity/effect/StatusEffectInstance"), require = 0)
    private static StatusEffectInstance ssca$markSpellDose(StatusEffectInstance dose) {
        return BoughEffectLayers.fromAbility(dose);
    }
}
