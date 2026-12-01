package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.apace100.apoli.power.StackingStatusEffectPower;
import io.github.apace100.apoli.power.factory.action.EntityActions;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.onixary.shapeShifterCurseFabric.additional_power.ApplyEffectPower;
import net.onixary.shapeShifterCurseFabric.additional_power.EatEntityPower;
import net.onixary.shapeShifterCurseFabric.additional_power.VirtualTotemPower;
import net.onixary.shapeShifterCurseFabric.entity.projectile.WebBullet;
import net.onixary.shapeShifterCurseFabric.minion.mobs.AnubisWolfMinionEntity;
import net.onixary.shapeShifterCurseFabric.status_effects.EntangledEffectUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({EntityActions.class, StackingStatusEffectPower.class, ApplyEffectPower.class, EatEntityPower.class,
        VirtualTotemPower.class, WebBullet.class, AnubisWolfMinionEntity.class, EntangledEffectUtils.class})
abstract class PowerEffectApplicationMixin {
    // These powers construct each outgoing dose, including in synthetic lambdas and delayed projectile hits.
    // SSC ApplyEffectPower returns a previously saved instance verbatim when it removes its own effect.
    @ModifyExpressionValue(method = "*", at = @At(value = "NEW", target = "net/minecraft/entity/effect/StatusEffectInstance"))
    private static StatusEffectInstance ssca$markPowerDose(StatusEffectInstance dose) {
        return BoughEffectLayers.fromAbility(dose);
    }
}
