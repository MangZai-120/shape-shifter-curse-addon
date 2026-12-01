package net.jackcooper.shapeShifterCurseAddon.mixin.effect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughEffectLayers;
import net.jackcooper.shapeShifterCurseAddon.ability.BoughPotions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.onixary.shapeShifterCurseFabric.additional_power.ApplyEffectPower;
import net.onixary.shapeShifterCurseFabric.status_effects.EntangledEffectUtils;
import net.onixary.shapeShifterCurseFabric.status_effects.other_effects.EntangledEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({ApplyEffectPower.class, EntangledEffectUtils.class, EntangledEffect.class})
abstract class ApplyEffectPowerStorageMixin {
    // SSC removes its old skill dose before applying a new level, converting a cocoon or withdrawing a power.
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;removeStatusEffect(Lnet/minecraft/entity/effect/StatusEffect;)Z"))
    private static boolean ssca$keepLivePotion(LivingEntity entity, StatusEffect type, Operation<Boolean> remove) {
        if (!BoughPotions.canStore(entity, type)) return remove.call(entity, type);
        var current = entity.getActiveStatusEffects().get(type);
        if (!BoughEffectLayers.isAbility(current)) return false;
        var stored = BoughEffectLayers.firstStored(current);
        if (stored == null) return remove.call(entity, type);
        // SSC retains 'current' to restore it later. Its stored-potion tail must keep aging on the player.
        BoughEffectLayers.replaceStored(current, null);
        boolean removed = remove.call(entity, type);
        if (removed) entity.setStatusEffect(stored, null);
        else BoughEffectLayers.replaceStored(current, stored);
        return removed;
    }
}
